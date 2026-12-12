//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.fhir

import org.grovealliance.fhir.path.FhirPathNode
import org.grovealliance.fhir.path.FhirPathValue
import org.grovealliance.questionnaire.internal.model.GroveAnswerValue
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireTask
import org.grovealliance.questionnaire.internal.model.GroveTaskKind
import org.grovealliance.questionnaire.internal.model.GroveTemporalValue
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeParseException

/**
 * Reads the result of a FHIRPath expression, or the values of a response's answers, as the answer
 * to a task.
 */
internal class FhirResultMapper(
    private val values: FhirValueMapper,
) {

    /**
     * The answer [result] gives [task], `null` for an empty result; a failure when it can't answer
     * the task.
     */
    fun map(
        task: GroveQuestionnaireTask,
        result: List<FhirPathValue>,
    ): Result<GroveAnswerValue?> {
        val first = result.firstOrNull() ?: return Result.success(null)
        val value = when (val kind = task.kind) {
            is GroveTaskKind.YesNo -> (first as? FhirPathValue.BooleanValue)?.value?.let { GroveAnswerValue.YesNo(it) }
            is GroveTaskKind.Numeric -> resultNumber(first)?.let { GroveAnswerValue.Number(it) }
            is GroveTaskKind.FreeText -> resultText(first)?.let { GroveAnswerValue.Text(it) }
            is GroveTaskKind.DateTime -> resultTemporal(first)?.let { GroveAnswerValue.Temporal(it) }
            is GroveTaskKind.Choice -> resultChoice(kind, result)
            is GroveTaskKind.Instructional, is GroveTaskKind.FileAttachment, is GroveTaskKind.Custom -> null
        }
        return value?.let { Result.success(it) }
            ?: FhirMappingError.failure("Cannot answer '${task.id}' with the result '${typeName(first)}'")
    }

    /**
     * The number and unit code of a `Quantity` [value], or `null` for another value.
     */
    fun mapQuantity(value: FhirPathValue): Pair<Double, String>? = when (value) {
        is FhirPathValue.Quantity -> value.value.toDouble() to value.unit
        is FhirPathValue.ObjectValue -> value.node.stringMember(name = "code")?.let { code ->
            quantityNumber(value.node)?.let { it to code }
        }
        else -> null
    }

    private fun resultNumber(value: FhirPathValue): Double? = when (value) {
        is FhirPathValue.IntegerValue -> value.value.toDouble()
        is FhirPathValue.DecimalValue -> value.value.toDouble()
        is FhirPathValue.Quantity -> value.value.toDouble()
        is FhirPathValue.ObjectValue -> quantityNumber(value.node)
        else -> null
    }

    private fun quantityNumber(node: FhirPathNode): Double? =
        (node.children(name = "value").firstOrNull() as? FhirPathNode.NumberNode)?.value?.toDouble()

    private fun resultText(value: FhirPathValue): String? = when (value) {
        is FhirPathValue.StringValue -> value.value
        is FhirPathValue.IntegerValue -> value.value.toString()
        is FhirPathValue.DecimalValue -> value.value.toPlainString()
        else -> null
    }

    private fun resultTemporal(value: FhirPathValue): GroveTemporalValue? = when (value) {
        is FhirPathValue.DateValue -> GroveTemporalValue.Date(LocalDate.of(value.year, value.month ?: 1, value.day ?: 1))
        is FhirPathValue.DateTimeValue -> GroveTemporalValue.DateTime(localDateTime(value))
        is FhirPathValue.TimeValue -> GroveTemporalValue.Time(LocalTime.of(value.hour, value.minute ?: 0, value.second ?: 0))
        is FhirPathValue.StringValue -> parsedTemporal(value.value)
        else -> null
    }

    private fun localDateTime(value: FhirPathValue.DateTimeValue): LocalDateTime =
        LocalDateTime.of(value.year, value.month ?: 1, value.day ?: 1, value.hour ?: 0, value.minute ?: 0, value.second ?: 0)

    private fun parsedTemporal(text: String): GroveTemporalValue? = try {
        when {
            TIME.matches(text) -> GroveTemporalValue.Time(LocalTime.parse(text))
            text.contains('T') -> GroveTemporalValue.DateTime(LocalDateTime.parse(text.take(LOCAL_DATE_TIME_LENGTH)))
            else -> GroveTemporalValue.Date(LocalDate.parse(text))
        }
    } catch (_: DateTimeParseException) {
        null
    }

    private fun resultChoice(
        kind: GroveTaskKind.Choice,
        result: List<FhirPathValue>,
    ): GroveAnswerValue? {
        val selected = result.mapNotNull { value ->
            when (value) {
                is FhirPathValue.ObjectValue -> value.node.stringMember(name = "code")?.let { code ->
                    optionFor(kind, value.node.stringMember(name = "system"), code)
                }
                is FhirPathValue.StringValue -> optionFor(kind, system = null, code = value.value)
                else -> null
            }
        }.map { it.id }.toSet()
        return selected.takeIf { it.isNotEmpty() }?.let { GroveAnswerValue.Choice(selected = it, other = null) }
    }

    private fun optionFor(
        kind: GroveTaskKind.Choice,
        system: String?,
        code: String,
    ): GroveTaskKind.Choice.Option? = if (system != null) {
        kind.options.firstOrNull { it.id == values.mapOptionId(system, code) }
    } else {
        kind.options.firstOrNull { option ->
            option.id == code || option.coding?.code == code ||
                (option.answerValue as? GroveTaskKind.Choice.Option.AnswerValue.Text)?.value == code
        }
    }

    private fun typeName(value: FhirPathValue): String = when (value) {
        is FhirPathValue.BooleanValue -> "boolean"
        is FhirPathValue.IntegerValue -> "integer"
        is FhirPathValue.DecimalValue -> "decimal"
        is FhirPathValue.StringValue -> "string"
        is FhirPathValue.Quantity -> "Quantity"
        is FhirPathValue.DateValue -> "date"
        is FhirPathValue.DateTimeValue -> "dateTime"
        is FhirPathValue.TimeValue -> "time"
        is FhirPathValue.ObjectValue -> "object"
    }

    private companion object {
        const val LOCAL_DATE_TIME_LENGTH = 19
        val TIME = Regex("\\d{2}:\\d{2}(:\\d{2}(\\.\\d+)?)?")
    }
}
