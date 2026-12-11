//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

import dev.ohs.fhir.model.r4.Coding
import dev.ohs.fhir.model.r4.QuestionnaireResponse.Item.Answer
import java.math.BigDecimal

/**
 * Compares answers to the values of [GroveEnableCondition.Comparison]s. A missing answer or a
 * value of another type never compares.
 */
internal class GroveAnswerComparator {

    /**
     * Whether [answer], the answer to [task], compares to the value of [comparison] by its operator.
     */
    fun holds(
        comparison: GroveEnableCondition.Comparison,
        task: GroveQuestionnaireTask,
        answer: GroveAnswerValue?,
    ): Boolean {
        answer ?: return false
        val operator = comparison.operator
        val value = comparison.value
        return when (val kind = task.kind) {
            is GroveTaskKind.Instructional, is GroveTaskKind.FileAttachment -> false
            is GroveTaskKind.YesNo, is GroveTaskKind.FreeText -> equalityHolds(operator, value, answer)
            is GroveTaskKind.Choice -> answer is GroveAnswerValue.Choice && choiceHolds(operator, value, kind, answer)
            is GroveTaskKind.DateTime -> answer is GroveAnswerValue.Temporal && value is GroveEnableCondition.Value.Temporal &&
                temporalHolds(operator, kind.style, answer.value, value.value)
            is GroveTaskKind.Numeric -> numericHolds(operator, value, kind, answer)
            is GroveTaskKind.Custom -> kind.fhirValues(answer)?.getOrNull().orEmpty().any { fhirValueHolds(operator, value, it) == true }
        }
    }

    private fun fhirValueHolds(
        operator: GroveEnableCondition.Operator,
        value: GroveEnableCondition.Value,
        answer: Answer.Value,
    ): Boolean? = when (answer) {
        is Answer.Value.Boolean -> answer.value.value?.let { equalityHolds(operator, value, GroveAnswerValue.YesNo(it)) }
        is Answer.Value.String -> answer.value.value?.let { equalityHolds(operator, value, GroveAnswerValue.Text(it)) }
        is Answer.Value.Coding -> codingHolds(operator, value, answer.value)
        else -> fhirNumber(answer)?.let { (number, unitCode) -> numberHolds(operator, value, number, unitCode) }
    }

    private fun fhirNumber(answer: Answer.Value): Pair<Double, String?>? = when (answer) {
        is Answer.Value.Integer -> answer.value.value?.let { it.toDouble() to null }
        is Answer.Value.Decimal -> answer.value.value?.let { BigDecimal(it.toString()).toDouble() to null }
        is Answer.Value.Quantity -> answer.value.value?.value?.let { BigDecimal(it.toString()).toDouble() to answer.value.code?.value }
        else -> null
    }

    private fun codingHolds(
        operator: GroveEnableCondition.Operator,
        value: GroveEnableCondition.Value,
        coding: Coding,
    ): Boolean? {
        val code = coding.code?.value ?: return null
        val option = value as? GroveEnableCondition.Value.Option ?: return null
        val optionId = coding.system?.value?.let { "$it|$code" } ?: code
        return operator.holdsByEquality(optionMatches(optionId = optionId, conditionId = option.id))
    }

    private fun numberHolds(
        operator: GroveEnableCondition.Operator,
        value: GroveEnableCondition.Value,
        number: Double,
        unitCode: String?,
    ): Boolean = when (value) {
        is GroveEnableCondition.Value.Quantity -> (value.unitCode == null || value.unitCode == unitCode) &&
            operator.holdsByOrder(number, value.value)
        is GroveEnableCondition.Value.Integer -> number % 1.0 == 0.0 && operator.holdsByOrder(number.toLong(), value.value)
        is GroveEnableCondition.Value.Decimal -> operator.holdsByOrder(number, value.value)
        else -> false
    }

    private fun equalityHolds(
        operator: GroveEnableCondition.Operator,
        value: GroveEnableCondition.Value,
        answer: GroveAnswerValue,
    ): Boolean = when {
        answer is GroveAnswerValue.YesNo && value is GroveEnableCondition.Value.YesNo ->
            operator.holdsByEquality(answer.value == value.value)
        answer is GroveAnswerValue.Text && value is GroveEnableCondition.Value.Text ->
            operator.holdsByEquality(answer.text == value.value)
        else -> false
    }

    private fun choiceHolds(
        operator: GroveEnableCondition.Operator,
        value: GroveEnableCondition.Value,
        kind: GroveTaskKind.Choice,
        answer: GroveAnswerValue.Choice,
    ): Boolean {
        val picked = kind.options.filter { it.id in answer.selected }
        val matches: List<Boolean> = when (value) {
            is GroveEnableCondition.Value.Option -> answer.selected.map { optionMatches(optionId = it, conditionId = value.id) }
            is GroveEnableCondition.Value.Text -> (
                picked.mapNotNull { (it.answerValue as? GroveTaskKind.Choice.Option.AnswerValue.Text)?.value } + listOfNotNull(answer.other)
                ).map { it == value.value }
            is GroveEnableCondition.Value.Integer -> picked
                .mapNotNull { (it.answerValue as? GroveTaskKind.Choice.Option.AnswerValue.Integer)?.value }
                .map { it.toLong() == value.value }
            else -> emptyList()
        }
        return when (operator) {
            GroveEnableCondition.Operator.Equal -> matches.any { it }
            GroveEnableCondition.Operator.NotEqual -> matches.any { !it }
            else -> false
        }
    }

    private fun optionMatches(
        optionId: String,
        conditionId: String,
    ): Boolean = optionId == conditionId || ('|' !in conditionId && optionId.endsWith("|$conditionId"))

    private fun temporalHolds(
        operator: GroveEnableCondition.Operator,
        style: GroveTaskKind.DateTime.Style,
        answer: GroveTemporalValue,
        expected: GroveTemporalValue,
    ): Boolean = when (style) {
        GroveTaskKind.DateTime.Style.Time -> operator.holdsByOrder(answer.asTime(), expected.asTime())
        GroveTaskKind.DateTime.Style.Date -> operator.holdsByOrder(answer.asDate(), expected.asDate())
        GroveTaskKind.DateTime.Style.DateAndTime -> operator.holdsByOrder(answer.asDateTime(), expected.asDateTime())
    }

    private fun numericHolds(
        operator: GroveEnableCondition.Operator,
        value: GroveEnableCondition.Value,
        kind: GroveTaskKind.Numeric,
        answer: GroveAnswerValue,
    ): Boolean {
        val number = when (answer) {
            is GroveAnswerValue.Number -> answer.value
            is GroveAnswerValue.Quantity -> answer.value
            else -> return false
        }
        return when (value) {
            is GroveEnableCondition.Value.Quantity -> {
                val unit = (answer as? GroveAnswerValue.Quantity)?.unitCode ?: kind.unitCode ?: kind.unit.base.ifEmpty { null }
                (value.unitCode == null || value.unitCode == unit) && operator.holdsByOrder(number, value.value)
            }
            is GroveEnableCondition.Value.Integer -> number % 1.0 == 0.0 && operator.holdsByOrder(number.toLong(), value.value)
            is GroveEnableCondition.Value.Decimal -> operator.holdsByOrder(number, value.value)
            else -> false
        }
    }

    private fun GroveEnableCondition.Operator.holdsByEquality(equal: Boolean): Boolean = when (this) {
        GroveEnableCondition.Operator.Equal -> equal
        GroveEnableCondition.Operator.NotEqual -> !equal
        else -> false
    }

    private fun <T : Comparable<T>> GroveEnableCondition.Operator.holdsByOrder(
        answer: T,
        expected: T,
    ): Boolean {
        val order = answer.compareTo(expected)
        return when (this) {
            GroveEnableCondition.Operator.Equal -> order == 0
            GroveEnableCondition.Operator.NotEqual -> order != 0
            GroveEnableCondition.Operator.LessThan -> order < 0
            GroveEnableCondition.Operator.GreaterThan -> order > 0
            GroveEnableCondition.Operator.LessThanOrEqual -> order <= 0
            GroveEnableCondition.Operator.GreaterThanOrEqual -> order >= 0
        }
    }
}
