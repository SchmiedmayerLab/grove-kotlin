//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.fhir

import dev.ohs.fhir.model.r4.Coding
import dev.ohs.fhir.model.r4.Date
import dev.ohs.fhir.model.r4.DateTime
import dev.ohs.fhir.model.r4.Decimal
import dev.ohs.fhir.model.r4.Integer
import dev.ohs.fhir.model.r4.Quantity
import dev.ohs.fhir.model.r4.Questionnaire
import dev.ohs.fhir.model.r4.Time
import dev.ohs.fhir.model.r4.terminologies.EnableWhenBehavior
import dev.ohs.fhir.model.r4.terminologies.QuestionnaireItemOperator
import org.grovealliance.foundation.andThen
import org.grovealliance.foundation.mapAll
import org.grovealliance.foundation.orFailure
import org.grovealliance.foundation.zip
import org.grovealliance.questionnaire.internal.model.GroveEnableCondition
import dev.ohs.fhir.model.r4.Boolean as FhirBoolean
import dev.ohs.fhir.model.r4.String as FhirString

/**
 * Maps FHIR `enableWhen` and `enableWhenExpression` to [GroveEnableCondition]s.
 */
internal class FhirConditionMapper(
    private val extensions: FhirExtensionReader,
    private val values: FhirValueMapper,
) {

    /**
     * When [item] is shown on its own: its `enableWhenExpression`, or its `enableWhen` joined by its
     * `enableBehavior` ([GroveEnableCondition.Always] without either); a failure when it has both.
     */
    fun map(item: Questionnaire.Item): Result<GroveEnableCondition> =
        extensions.expression(item.extension, FhirUrls.ENABLE_WHEN_EXPRESSION).andThen { expression ->
            when {
                expression == null -> mapEnableWhen(item)
                item.enableWhen.isNotEmpty() ->
                    FhirMappingError.failure("Item '${item.linkId.value}' has both enableWhen and enableWhenExpression")
                else -> Result.success(GroveEnableCondition.Expression(expression))
            }
        }

    /**
     * The `enableWhen` of [item] joined by its `enableBehavior`, [GroveEnableCondition.Always] without
     * one.
     */
    fun mapEnableWhen(item: Questionnaire.Item): Result<GroveEnableCondition> {
        if (item.enableWhen.isEmpty()) return Result.success(GroveEnableCondition.Always)
        return item.enableWhen.mapAll(::mapCondition).map { conditions ->
            val parts = conditions.toSet()
            if (item.enableBehavior?.value == EnableWhenBehavior.Any) GroveEnableCondition.Any(parts) else GroveEnableCondition.All(parts)
        }
    }

    private fun mapCondition(enableWhen: Questionnaire.Item.EnableWhen): Result<GroveEnableCondition> =
        enableWhen.question.value.orFailure { FhirMappingError("enableWhen without 'question'") }.andThen { taskId ->
            if (enableWhen.`operator`.value == QuestionnaireItemOperator.Exists) {
                exists(taskId, enableWhen.answer.value)
            } else {
                zip(operator(taskId, enableWhen.`operator`.value), value(taskId, enableWhen.answer.value)) { operator, value ->
                    GroveEnableCondition.Comparison(taskId = taskId, operator = operator, value = value)
                }
            }
        }

    private fun exists(
        taskId: String,
        answer: Any?,
    ): Result<GroveEnableCondition> = (answer as? FhirBoolean)?.value
        .orFailure { FhirMappingError("enableWhen 'exists' on '$taskId' needs a boolean answer") }
        .map { exists -> if (exists) GroveEnableCondition.HasAnswer(taskId) else !GroveEnableCondition.HasAnswer(taskId) }

    private fun operator(
        taskId: String,
        operator: QuestionnaireItemOperator?,
    ): Result<GroveEnableCondition.Operator> = when (operator) {
        QuestionnaireItemOperator.EqualTo -> Result.success(GroveEnableCondition.Operator.Equal)
        QuestionnaireItemOperator.NotEqualTo -> Result.success(GroveEnableCondition.Operator.NotEqual)
        QuestionnaireItemOperator.GreaterThan -> Result.success(GroveEnableCondition.Operator.GreaterThan)
        QuestionnaireItemOperator.LessThan -> Result.success(GroveEnableCondition.Operator.LessThan)
        QuestionnaireItemOperator.GreaterThanOrEqualTo -> Result.success(GroveEnableCondition.Operator.GreaterThanOrEqual)
        QuestionnaireItemOperator.LessThanOrEqualTo -> Result.success(GroveEnableCondition.Operator.LessThanOrEqual)
        QuestionnaireItemOperator.Exists, null ->
            FhirMappingError.failure("enableWhen on '$taskId' without a comparison operator")
    }

    private fun value(
        taskId: String,
        answer: Any?,
    ): Result<GroveEnableCondition.Value> {
        val missing = { FhirMappingError("Unsupported or empty enableWhen answer '${answer?.let { it::class.simpleName }}' on '$taskId'") }
        return when (answer) {
            is Date, is DateTime, is Time -> values.mapTemporal(answer).andThen { temporal ->
                temporal?.let { GroveEnableCondition.Value.Temporal(it) }.orFailure(missing)
            }
            else -> (numericValue(answer) ?: otherValue(answer)).orFailure(missing)
        }
    }

    private fun numericValue(answer: Any?): GroveEnableCondition.Value? = when (answer) {
        is Integer -> answer.value?.let { GroveEnableCondition.Value.Integer(it.toLong()) }
        is Decimal -> extensions.decimalOf(answer)?.let { GroveEnableCondition.Value.Decimal(it.toDouble()) }
        is Quantity -> extensions.decimalOf(answer.value)?.let {
            GroveEnableCondition.Value.Quantity(value = it.toDouble(), unitCode = answer.code?.value ?: answer.unit?.value)
        }
        else -> null
    }

    private fun otherValue(answer: Any?): GroveEnableCondition.Value? = when (answer) {
        is FhirBoolean -> answer.value?.let { GroveEnableCondition.Value.YesNo(it) }
        is Coding -> answer.code?.value?.let { GroveEnableCondition.Value.Option(values.mapOptionId(answer.system?.value, it)) }
        is FhirString -> answer.value?.let { GroveEnableCondition.Value.Text(it) }
        else -> null
    }
}
