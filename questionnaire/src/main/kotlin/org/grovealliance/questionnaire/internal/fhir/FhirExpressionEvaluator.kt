//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.fhir

import org.grovealliance.core.foundation.TimeProvider
import org.grovealliance.fhir.path.FhirPathClock
import org.grovealliance.fhir.path.FhirPathDescendantsCache
import org.grovealliance.fhir.path.FhirPathEvaluationContext
import org.grovealliance.fhir.path.FhirPathExpression
import org.grovealliance.fhir.path.FhirPathNode
import org.grovealliance.fhir.path.FhirPathValue
import org.grovealliance.foundation.andThen
import org.grovealliance.foundation.mapAll
import org.grovealliance.questionnaire.internal.model.GroveAnswerValue
import org.grovealliance.questionnaire.internal.model.GroveExpressionEvaluator
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaire
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireAnswers
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireTask

/**
 * Evaluates the FHIRPath expressions of the questionnaire [resource] against the in-progress
 * response, with the SDC constants (`%resource`, `%questionnaire`, `%qitem`, `%context`) and
 * variables in scope. Results are kept until the answers change; calls are serialised.
 */
@Suppress("detekt:LongParameterList")
internal class FhirExpressionEvaluator(
    private val resource: FhirPathNode,
    private val questionnaire: GroveQuestionnaire,
    private val variables: List<Variable>,
    private val responses: FhirResponseMapper,
    private val nodes: FhirNodeMapper,
    private val results: FhirResultMapper,
    private val timeProvider: TimeProvider,
) : GroveExpressionEvaluator {

    /**
     * A `variable` seen by the items [covered]; declared on the questionnaire when [declaringLinkId] is
     * `null`.
     */
    data class Variable(
        val name: String,
        val expression: String,
        val declaringLinkId: String?,
        val covered: Set<String>,
    )

    /**
     * What one state of the answers gives: the response and what has been evaluated against it.
     */
    private inner class State(
        val answers: GroveQuestionnaireAnswers,
        val response: Result<FhirPathNode>,
    ) {
        val items: Map<String, List<FhirPathNode>> = response.getOrNull()?.let { responseItemsByLinkId(it.children(name = ITEM)) }.orEmpty()
        val descendants = FhirPathDescendantsCache(constants = setOf(RESOURCE, ROOT_RESOURCE), parent = questionnaireDescendants)
        val globals: Result<Map<String, List<FhirPathValue>>> by lazy { response.andThen { globals(it, descendants) } }
        val booleans = mutableMapOf<Pair<GroveExpressionEvaluator.Scope, String>, Result<GroveExpressionEvaluator.Outcome>>()
        val values = mutableMapOf<Pair<String, String>, Result<GroveAnswerValue?>>()
    }

    private val parsed = mutableMapOf<String, Result<FhirPathExpression>>()
    private val questionnaireItems = questionnaireItemsByLinkId(resource.children(name = ITEM))
    private val questionnaireDescendants = FhirPathDescendantsCache(constants = setOf(QUESTIONNAIRE))
    private var state: State? = null

    @Synchronized
    override fun evaluateBoolean(
        expression: String,
        scope: GroveExpressionEvaluator.Scope,
        answers: GroveQuestionnaireAnswers,
    ): Result<GroveExpressionEvaluator.Outcome> {
        val state = state(answers)
        return state.booleans.getOrPut(scope to expression) {
            state.response.andThen { response ->
                when (scope) {
                    GroveExpressionEvaluator.Scope.Questionnaire -> constants(state, taskId = null).andThen { constants ->
                        evaluate(expression, response, response, constants, state.descendants).andThen(::outcome)
                    }
                    is GroveExpressionEvaluator.Scope.Item -> constants(state, scope.taskId).andThen { constants ->
                        evaluate(expression, response, item(state, scope.taskId), constants, state.descendants).andThen(::outcome)
                    }
                    is GroveExpressionEvaluator.Scope.Answer -> constants(state, scope.taskId).andThen { constants ->
                        answerOutcome(expression, state, response, scope.taskId, constants)
                    }
                }
            }
        }
    }

    @Synchronized
    override fun evaluateValue(
        expression: String,
        task: GroveQuestionnaireTask,
        answers: GroveQuestionnaireAnswers,
    ): Result<GroveAnswerValue?> {
        val state = state(answers)
        return state.values.getOrPut(task.id to expression) {
            state.response.andThen { response ->
                constants(state, task.id)
                    .andThen { constants -> evaluate(expression, response, item(state, task.id), constants, state.descendants) }
                    .andThen { result -> results.map(task, result) }
            }
        }
    }

    @Synchronized
    override fun evaluateInitialValue(
        expression: String,
        task: GroveQuestionnaireTask,
    ): Result<GroveAnswerValue?> = globals(response = null, descendants = questionnaireDescendants)
        .andThen { globals -> itemConstants(state = null, taskId = task.id, constants = baseConstants() + globals) }
        .andThen { constants -> evaluate(expression, response = null, focus = null, constants, questionnaireDescendants) }
        .andThen { result -> results.map(task, result) }

    private fun state(answers: GroveQuestionnaireAnswers): State = state?.takeIf { it.answers == answers }
        ?: State(answers, nodes.mapResponse(responses.mapDraft(questionnaire, answers))).also { state = it }

    private fun constants(
        state: State,
        taskId: String?,
    ): Result<Map<String, List<FhirPathValue>>> = state.globals.andThen { globals ->
        val constants = baseConstants() + globals
        if (taskId == null) Result.success(constants) else itemConstants(state, taskId, constants)
    }

    private fun baseConstants(): Map<String, List<FhirPathValue>> =
        mapOf(QUESTIONNAIRE to listOf(FhirPathValue.ObjectValue(node = resource)))

    private fun globals(
        response: FhirPathNode?,
        descendants: FhirPathDescendantsCache,
    ): Result<Map<String, List<FhirPathValue>>> = variables
        .filter { it.declaringLinkId == null }
        .fold(Result.success(emptyMap<String, List<FhirPathValue>>())) { evaluated, variable ->
            evaluated.andThen { globals ->
                evaluate(variable.expression, response, response, baseConstants() + globals, descendants)
                    .map { globals + (variable.name to it) }
            }
        }

    private fun itemConstants(
        state: State?,
        taskId: String,
        constants: Map<String, List<FhirPathValue>>,
    ): Result<Map<String, List<FhirPathValue>>> = variables
        .filter { it.declaringLinkId != null && taskId in it.covered }
        .fold(Result.success(constants)) { evaluated, variable ->
            evaluated.andThen { current ->
                val declaring = requireNotNull(variable.declaringLinkId)
                val focus = state?.let { item(it, declaring) }
                val response = state?.response?.getOrNull()
                val descendants = state?.descendants ?: questionnaireDescendants
                evaluate(variable.expression, response, focus, current + qitem(declaring), descendants)
                    .map { current + (variable.name to it) }
            }
        }
        .map { it + qitem(taskId) }

    private fun qitem(linkId: String): Pair<String, List<FhirPathValue>> =
        QITEM to listOfNotNull(questionnaireItems[linkId]?.let { FhirPathValue.ObjectValue(node = it) })

    private fun answerOutcome(
        expression: String,
        state: State,
        response: FhirPathNode,
        taskId: String,
        constants: Map<String, List<FhirPathValue>>,
    ): Result<GroveExpressionEvaluator.Outcome> {
        val values = state.items[taskId].orEmpty().flatMap { item -> item.children(name = ANSWER).flatMap { it.children(name = VALUE) } }
        if (values.isEmpty()) return evaluate(expression, response, focus = null, constants, state.descendants).andThen(::outcome)
        return values.mapAll { value ->
            evaluate(expression, response, value, constants, state.descendants).andThen(::outcome)
        }.map { outcomes ->
            when {
                GroveExpressionEvaluator.Outcome.False in outcomes -> GroveExpressionEvaluator.Outcome.False
                GroveExpressionEvaluator.Outcome.True in outcomes -> GroveExpressionEvaluator.Outcome.True
                else -> GroveExpressionEvaluator.Outcome.Empty
            }
        }
    }

    private fun item(
        state: State,
        linkId: String,
    ): FhirPathNode = state.items[linkId]?.firstOrNull()
        ?: FhirPathNode.ObjectNode(members = mapOf(LINK_ID to FhirPathNode.StringNode(value = linkId)))

    private fun evaluate(
        expression: String,
        response: FhirPathNode?,
        focus: FhirPathNode?,
        constants: Map<String, List<FhirPathValue>>,
        descendants: FhirPathDescendantsCache,
    ): Result<List<FhirPathValue>> = parsed(expression).andThen { parsed ->
        val resources = response?.let { node ->
            val value = listOf(FhirPathValue.ObjectValue(node = node))
            mapOf(RESOURCE to value, ROOT_RESOURCE to value)
        }.orEmpty()
        val context = focus?.let { mapOf(CONTEXT to listOf(FhirPathValue.from(node = it))) }.orEmpty()
        parsed.evaluate(
            context = FhirPathEvaluationContext(
                focus = listOfNotNull(focus?.let(FhirPathValue::from)),
                constants = constants + resources + context,
                clock = FhirPathClock(instant = timeProvider.nowInstant(), zone = timeProvider.currentZone()),
                descendants = descendants,
            ),
        )
    }

    private fun parsed(expression: String): Result<FhirPathExpression> =
        parsed.getOrPut(expression) { FhirPathExpression.parse(source = expression) }

    private fun outcome(result: List<FhirPathValue>): Result<GroveExpressionEvaluator.Outcome> = when {
        result.isEmpty() -> Result.success(GroveExpressionEvaluator.Outcome.Empty)
        result.size > 1 -> FhirMappingError.failure("Expected a single boolean, got ${result.size} values")
        else -> when ((result.single() as? FhirPathValue.BooleanValue)?.value) {
            false -> Result.success(GroveExpressionEvaluator.Outcome.False)
            else -> Result.success(GroveExpressionEvaluator.Outcome.True)
        }
    }

    private companion object {
        const val ANSWER = "answer"
        const val CONTEXT = "context"
        const val ITEM = "item"
        const val LINK_ID = "linkId"
        const val QITEM = "qitem"
        const val QUESTIONNAIRE = "questionnaire"
        const val RESOURCE = "resource"
        const val ROOT_RESOURCE = "rootResource"
        const val VALUE = "value"

        fun questionnaireItemsByLinkId(items: List<FhirPathNode>): Map<String, FhirPathNode> = items.flatMap { item ->
            listOfNotNull(item.stringMember(name = LINK_ID)?.let { it to item }) +
                questionnaireItemsByLinkId(item.children(name = ITEM)).toList()
        }.toMap()

        /**
         * Every response item by linkId, at any depth, beneath answers too, in document order.
         */
        fun responseItemsByLinkId(items: List<FhirPathNode>): Map<String, List<FhirPathNode>> {
            val found = linkedMapOf<String, MutableList<FhirPathNode>>()
            fun visit(item: FhirPathNode) {
                item.stringMember(name = LINK_ID)?.let { found.getOrPut(it) { mutableListOf() } += item }
                item.children(name = ITEM).forEach(::visit)
                item.children(name = ANSWER).flatMap { it.children(name = ITEM) }.forEach(::visit)
            }
            items.forEach(::visit)
            return found
        }
    }
}
