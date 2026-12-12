//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.fhir

import dev.ohs.fhir.model.r4.QuestionnaireResponse
import org.grovealliance.fhir.path.FhirPathNode
import org.grovealliance.fhir.path.FhirPathValue
import org.grovealliance.foundation.andThen
import org.grovealliance.foundation.mapAll
import org.grovealliance.foundation.orFailure
import org.grovealliance.questionnaire.internal.model.GroveAnswerValue
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaire
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireAnswers
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireTask
import org.grovealliance.questionnaire.internal.model.GroveTaskKind

/**
 * Reads the answers of a FHIR questionnaire response as the answers to a questionnaire's tasks,
 * matching items by `linkId` at any depth. An item naming no task, or a value that can't answer
 * its task, fails the reading.
 */
internal class FhirResponseAnswerMapper(
    private val nodes: FhirNodeMapper,
    private val results: FhirResultMapper,
) {

    /**
     * The answers [response] gives to the tasks of [questionnaire].
     */
    fun map(
        questionnaire: GroveQuestionnaire,
        response: QuestionnaireResponse,
    ): Result<GroveQuestionnaireAnswers> = nodes.mapResponse(response).andThen { node ->
        val fhirAnswers = fhirAnswers(response.item)
        flattened(node.children(name = "item"))
            .filter { it.children(name = "answer").isNotEmpty() }
            .mapAll { item ->
                val linkId = item.stringMember(name = "linkId")
                questionnaire.task(linkId.orEmpty())
                    .orFailure { FhirMappingError("The response answers '$linkId', which the questionnaire doesn't ask") }
                    .andThen { task -> answer(task, item, fhirAnswers[task.id].orEmpty()).map { task.id to it } }
            }
            .map { answers -> GroveQuestionnaireAnswers(values = answers.toMap()) }
    }

    private fun flattened(items: List<FhirPathNode>): List<FhirPathNode> = items.flatMap { item ->
        listOf(item) + flattened(item.children(name = "item")) +
            flattened(item.children(name = "answer").flatMap { it.children(name = "item") })
    }

    private fun fhirAnswers(items: List<QuestionnaireResponse.Item>): Map<String, List<QuestionnaireResponse.Item.Answer.Value>> =
        items.flatMap { item ->
            listOfNotNull(item.linkId.value?.let { it to item.answer.mapNotNull(QuestionnaireResponse.Item.Answer::value) }) +
                fhirAnswers(item.item).toList() +
                fhirAnswers(item.answer.flatMap { it.item }).toList()
        }.toMap()

    private fun answer(
        task: GroveQuestionnaireTask,
        item: FhirPathNode,
        fhirAnswers: List<QuestionnaireResponse.Item.Answer.Value>,
    ): Result<GroveAnswerValue> {
        val kind = task.kind
        if (kind is GroveTaskKind.Custom) return kind.answer(fhirAnswers)
        val values = item.children(name = "answer").flatMap { it.children(name = "value") }.map(FhirPathValue::from)
        val quantity = values.firstOrNull()?.let(results::mapQuantity)
        return when {
            kind is GroveTaskKind.Numeric && kind.unitOptions.size > 1 && quantity != null ->
                Result.success(GroveAnswerValue.Quantity(value = quantity.first, unitCode = quantity.second))
            kind is GroveTaskKind.Choice && kind.hasOtherOption -> choiceWithOther(task, values)
            else -> results.map(task, values).andThen { answer -> answer.orFailure { unanswerable(task) } }
        }
    }

    private fun choiceWithOther(
        task: GroveQuestionnaireTask,
        values: List<FhirPathValue>,
    ): Result<GroveAnswerValue> {
        val picked = values.map { value -> value to results.map(task, listOf(value)).getOrNull() as? GroveAnswerValue.Choice }
        val other = picked.firstOrNull { (value, choice) -> choice == null && value is FhirPathValue.StringValue }?.let { (value, _) ->
            (value as FhirPathValue.StringValue).value
        }
        if (picked.any { (value, choice) -> choice == null && value !is FhirPathValue.StringValue }) {
            return Result.failure(unanswerable(task))
        }
        return Result.success(
            GroveAnswerValue.Choice(
                selected = picked.flatMap { (_, choice) -> choice?.selected.orEmpty() }.toSet(),
                other = other,
            ),
        )
    }

    private fun unanswerable(task: GroveQuestionnaireTask): FhirMappingError =
        FhirMappingError("The response's answer can't answer '${task.id}'")
}
