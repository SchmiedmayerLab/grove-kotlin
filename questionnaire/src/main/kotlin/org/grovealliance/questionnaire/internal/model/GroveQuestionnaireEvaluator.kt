//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

import org.grovealliance.foundation.mapAll

/**
 * Derives the state of a questionnaire from its answers.
 */
internal interface GroveQuestionnaireEvaluator {

    /**
     * The state of [questionnaire] for [answers], with its expressions evaluated by [expressions].
     */
    fun evaluate(
        questionnaire: GroveQuestionnaire,
        expressions: GroveExpressionEvaluator,
        answers: GroveQuestionnaireAnswers,
    ): GroveQuestionnaireEvaluation

    /**
     * The answers [questionnaire] starts with, initial value expressions taking precedence; a failure
     * when one of them fails.
     */
    fun initialAnswers(
        questionnaire: GroveQuestionnaire,
        expressions: GroveExpressionEvaluator,
    ): Result<GroveQuestionnaireAnswers>
}

/**
 * Default [GroveQuestionnaireEvaluator], following the FHIR rules for enable conditions,
 * calculated values and constraints. A failing expression is recorded and does not stop the
 * evaluation.
 */
internal class GroveQuestionnaireEvaluatorImpl(
    private val comparator: GroveAnswerComparator,
    private val validator: GroveAnswerValidator,
) : GroveQuestionnaireEvaluator {

    override fun evaluate(
        questionnaire: GroveQuestionnaire,
        expressions: GroveExpressionEvaluator,
        answers: GroveQuestionnaireAnswers,
    ): GroveQuestionnaireEvaluation = Evaluation(
        questionnaire = questionnaire,
        expressions = expressions,
        comparator = comparator,
        validator = validator,
        given = answers,
    ).result()

    override fun initialAnswers(
        questionnaire: GroveQuestionnaire,
        expressions: GroveExpressionEvaluator,
    ): Result<GroveQuestionnaireAnswers> = questionnaire.tasks
        .mapNotNull { task -> task.initialExpression?.let { task to it } }
        .mapAll { (task, expression) -> expressions.evaluateInitialValue(expression, task).map { task.id to it } }
        .map { results ->
            results.fold(GroveQuestionnaireAnswers.initial(questionnaire)) { answers, (taskId, value) ->
                if (value == null) answers.withoutAnswer(taskId) else answers.withAnswer(taskId, value)
            }
        }

    /**
     * One evaluation of [questionnaire] for the [given] answers, remembering what it has worked out.
     */
    private class Evaluation(
        private val questionnaire: GroveQuestionnaire,
        private val expressions: GroveExpressionEvaluator,
        private val comparator: GroveAnswerComparator,
        private val validator: GroveAnswerValidator,
        given: GroveQuestionnaireAnswers,
    ) {
        private val tasksById = questionnaire.tasks.associateBy { it.id }
        private val failures = linkedMapOf<Pair<String?, String>, GroveQuestionnaireEvaluation.ExpressionFailure>()
        private val outcomes = mutableMapOf<Pair<String, String>, GroveExpressionEvaluator.Outcome?>()
        private val enablement = mutableMapOf<String, Boolean>()
        private val answers = calculated(given)

        fun result(): GroveQuestionnaireEvaluation {
            val enabled = questionnaire.tasks.filter { isEnabled(it, visited = emptySet()) }
            return GroveQuestionnaireEvaluation(
                questionnaire = questionnaire,
                answers = answers,
                enabledTaskIds = enabled.map { it.id }.toSet(),
                settledTaskIds = questionnaire.tasks.filter { isSettled(it, visited = emptySet()) }.map { it.id }.toSet(),
                validations = enabled
                    .mapNotNull { task -> answers.value(task.id)?.let { task.id to validation(task, it) } }
                    .filter { (_, validation) -> validation != GroveAnswerValidation.Valid }
                    .toMap(),
                expressionFailures = failures.values.toList(),
            )
        }

        private fun validation(
            task: GroveQuestionnaireTask,
            answer: GroveAnswerValue,
        ): GroveAnswerValidation {
            val broken = task.constraints
                .filter { it.severity == GroveQuestionnaireTask.Constraint.Severity.Error }
                .firstOrNull { constraint ->
                    expressions.evaluateBoolean(constraint.expression, GroveExpressionEvaluator.Scope.Answer(task.id), answers)
                        .onFailure { record(task.id, constraint.expression, it) }
                        .getOrNull() == GroveExpressionEvaluator.Outcome.False
                }
            return broken?.let { GroveAnswerValidation.Invalid(GroveValidationIssue.Constraint(it.message)) }
                ?: validator.validate(task, answer)
        }

        private fun calculated(given: GroveQuestionnaireAnswers): GroveQuestionnaireAnswers {
            val calculations = questionnaire.tasks.mapNotNull { task -> task.calculatedExpression?.let { task to it } }
            var current = given
            repeat(calculations.size) {
                val next = calculations.fold(current) { updated, (task, expression) ->
                    expressions.evaluateValue(expression, task, current).fold(
                        onSuccess = { value -> if (value == null) updated.withoutAnswer(task.id) else updated.withAnswer(task.id, value) },
                        onFailure = { error ->
                            record(task.id, expression, error)
                            updated
                        },
                    )
                }
                if (next == current) return current
                current = next
            }
            return current
        }

        private fun isEnabled(
            task: GroveQuestionnaireTask,
            visited: Set<String>,
        ): Boolean {
            if (visited.isEmpty()) enablement[task.id]?.let { return it }
            if (task.id in visited) return false
            val path = visited + task.id
            val enabled = task.groupPath.all { holds(it.condition, task, path) } && holds(task.enabledCondition, task, path)
            if (visited.isEmpty()) enablement[task.id] = enabled
            return enabled
        }

        private fun holds(
            condition: GroveEnableCondition,
            task: GroveQuestionnaireTask,
            visited: Set<String>,
        ): Boolean = when (condition) {
            is GroveEnableCondition.Not -> !holds(condition.condition, task, visited)
            is GroveEnableCondition.Any -> condition.conditions.any { holds(it, task, visited) }
            is GroveEnableCondition.All -> condition.conditions.all { holds(it, task, visited) }
            is GroveEnableCondition.Expression -> outcome(condition.expression, task) == GroveExpressionEvaluator.Outcome.True
            is GroveEnableCondition.HasAnswer -> resolved(condition.taskId, task, visited)?.let(::hasAnswer) ?: false
            is GroveEnableCondition.MissingAnswer -> resolved(condition.taskId, task, visited)?.let { !hasAnswer(it) } ?: false
            is GroveEnableCondition.Comparison -> resolved(condition.taskId, task, visited)
                ?.let { comparator.holds(condition, it, answers.value(it.id)) }
                ?: false
        }

        private fun isSettled(
            task: GroveQuestionnaireTask,
            visited: Set<String>,
        ): Boolean {
            if (task.id in visited) return true
            val path = visited + task.id
            return task.groupPath.all { settled(it.condition, task, path) } && settled(task.enabledCondition, task, path)
        }

        private fun settled(
            condition: GroveEnableCondition,
            task: GroveQuestionnaireTask,
            visited: Set<String>,
        ): Boolean = when (condition) {
            is GroveEnableCondition.Not -> settled(condition.condition, task, visited)
            is GroveEnableCondition.All -> condition.conditions.any { settled(it, task, visited) && !holds(it, task, visited) } ||
                condition.conditions.all { settled(it, task, visited) }
            is GroveEnableCondition.Any -> condition.conditions.any { settled(it, task, visited) && holds(it, task, visited) } ||
                condition.conditions.all { settled(it, task, visited) }
            is GroveEnableCondition.Expression -> outcome(condition.expression, task) != GroveExpressionEvaluator.Outcome.Empty
            is GroveEnableCondition.HasAnswer -> referenceSettled(condition.taskId, task, visited)
            is GroveEnableCondition.MissingAnswer -> referenceSettled(condition.taskId, task, visited)
            is GroveEnableCondition.Comparison -> referenceSettled(condition.taskId, task, visited)
        }

        private fun referenceSettled(
            taskId: String,
            task: GroveQuestionnaireTask,
            visited: Set<String>,
        ): Boolean {
            val target = tasksById[taskId]?.takeIf { it.id != task.id } ?: return true
            return hasAnswer(target) || (!isEnabled(target, visited) && isSettled(target, visited))
        }

        private fun resolved(
            taskId: String,
            task: GroveQuestionnaireTask,
            visited: Set<String>,
        ): GroveQuestionnaireTask? = tasksById[taskId]?.takeIf { it.id != task.id && isEnabled(it, visited) }

        private fun hasAnswer(task: GroveQuestionnaireTask): Boolean =
            task.kind is GroveTaskKind.Instructional || answers.value(task.id) != null

        private fun outcome(
            expression: String,
            task: GroveQuestionnaireTask,
        ): GroveExpressionEvaluator.Outcome? {
            val key = task.id to expression
            if (key !in outcomes) {
                outcomes[key] = expressions.evaluateBoolean(expression, GroveExpressionEvaluator.Scope.Item(task.id), answers)
                    .onFailure { record(task.id, expression, it) }
                    .getOrNull()
            }
            return outcomes[key]
        }

        private fun record(
            taskId: String?,
            expression: String,
            error: Throwable,
        ) {
            failures.getOrPut(taskId to expression) {
                GroveQuestionnaireEvaluation.ExpressionFailure(
                    taskId = taskId,
                    expression = expression,
                    reason = error.message ?: error.toString(),
                )
            }
        }
    }
}
