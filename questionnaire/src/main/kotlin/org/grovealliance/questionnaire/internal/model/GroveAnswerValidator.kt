//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

import java.math.BigDecimal
import java.net.URI
import java.net.URISyntaxException
import java.text.BreakIterator

/**
 * Checks an answer against the settings of its task's kind. Rules written as expressions are
 * checked by [GroveQuestionnaireEvaluator].
 */
internal class GroveAnswerValidator {

    /**
     * Whether [answer], given to [task], is accepted by the settings of the task's kind.
     */
    fun validate(
        task: GroveQuestionnaireTask,
        answer: GroveAnswerValue,
    ): GroveAnswerValidation = when (val kind = task.kind) {
        is GroveTaskKind.Instructional, is GroveTaskKind.YesNo -> GroveAnswerValidation.Valid
        is GroveTaskKind.Choice -> choice(kind, answer as? GroveAnswerValue.Choice ?: GroveAnswerValue.Choice.Empty)
        is GroveTaskKind.FreeText -> (answer as? GroveAnswerValue.Text)?.let { freeText(kind, it.text) }
        is GroveTaskKind.DateTime -> (answer as? GroveAnswerValue.Temporal)?.let { dateTime(kind, it.value) }
        is GroveTaskKind.Numeric -> number(answer)?.let { numeric(kind, it) }
        is GroveTaskKind.FileAttachment -> (answer as? GroveAnswerValue.Attachments)?.let { attachments(kind, it) }
        is GroveTaskKind.Custom -> kind.issue(answer)?.let(::invalid)
    } ?: GroveAnswerValidation.Valid

    private fun choice(
        kind: GroveTaskKind.Choice,
        answer: GroveAnswerValue.Choice,
    ): GroveAnswerValidation {
        val count = answer.selected.size
        return when {
            kind.minSelections?.let { count < it } == true -> invalid(GroveValidationIssue.TooFewSelections(minimum = kind.minSelections))
            kind.maxSelections?.let { count > it } == true -> invalid(GroveValidationIssue.TooManySelections(maximum = kind.maxSelections))
            kind.hasOtherOption && answer.other?.isEmpty() == true ->
                GroveAnswerValidation.Incomplete(GroveValidationIssue.MissingOtherText)
            else -> GroveAnswerValidation.Valid
        }
    }

    private fun freeText(
        kind: GroveTaskKind.FreeText,
        text: String,
    ): GroveAnswerValidation {
        val lengthIssue = lengthIssue(kind.minLength, kind.maxLength, characterCount(text))
        val matchesPattern = kind.regex?.let { pattern -> runCatching { Regex(pattern).matches(text) }.getOrDefault(true) } ?: true
        return when {
            lengthIssue != null -> invalid(lengthIssue)
            !matchesPattern || (kind.expectsUrl && !isWebAddress(text)) -> invalid(GroveValidationIssue.UnexpectedFormat(format(kind)))
            else -> GroveAnswerValidation.Valid
        }
    }

    private fun lengthIssue(
        minimum: Int?,
        maximum: Int?,
        length: Int,
    ): GroveValidationIssue? = when {
        minimum != null && maximum != null -> if (maximum >= minimum && length !in minimum..maximum) {
            GroveValidationIssue.LengthOutOfRange(minimum = minimum, maximum = maximum)
        } else {
            null
        }
        minimum != null && length < minimum -> GroveValidationIssue.TooShort(minimum = minimum)
        maximum != null && length > maximum -> GroveValidationIssue.TooLong(maximum = maximum)
        else -> null
    }

    private fun characterCount(text: String): Int {
        val characters = BreakIterator.getCharacterInstance().apply { setText(text) }
        return generateSequence { characters.next() }.takeWhile { it != BreakIterator.DONE }.count()
    }

    private fun isWebAddress(text: String): Boolean = try {
        URI(text).scheme != null
    } catch (_: URISyntaxException) {
        false
    }

    private fun format(kind: GroveTaskKind.FreeText): GroveValidationIssue.Format = when {
        kind.expectsUrl || kind.keyboard == GroveTaskKind.FreeText.Keyboard.Url -> GroveValidationIssue.Format.WebAddress
        kind.keyboard == GroveTaskKind.FreeText.Keyboard.Email -> GroveValidationIssue.Format.Email
        kind.keyboard == GroveTaskKind.FreeText.Keyboard.Phone -> GroveValidationIssue.Format.Phone
        kind.keyboard == GroveTaskKind.FreeText.Keyboard.Number -> GroveValidationIssue.Format.Number
        else -> GroveValidationIssue.Format.Other
    }

    private fun dateTime(
        kind: GroveTaskKind.DateTime,
        value: GroveTemporalValue,
    ): GroveAnswerValidation {
        val tooEarly = kind.minValue?.let { compare(kind.style, value, it) < 0 } == true
        val tooLate = kind.maxValue?.let { compare(kind.style, value, it) > 0 } == true
        return when {
            tooEarly && kind.minValue != null -> invalid(GroveValidationIssue.TooEarly(minimum = kind.minValue))
            tooLate && kind.maxValue != null -> invalid(GroveValidationIssue.TooLate(maximum = kind.maxValue))
            else -> GroveAnswerValidation.Valid
        }
    }

    private fun compare(
        style: GroveTaskKind.DateTime.Style,
        value: GroveTemporalValue,
        bound: GroveTemporalValue,
    ): Int = when (style) {
        GroveTaskKind.DateTime.Style.Time -> value.asTime().compareTo(bound.asTime())
        GroveTaskKind.DateTime.Style.Date, GroveTaskKind.DateTime.Style.DateAndTime -> value.asDateTime().compareTo(bound.asDateTime())
    }

    private fun number(answer: GroveAnswerValue): Double? = when (answer) {
        is GroveAnswerValue.Number -> answer.value
        is GroveAnswerValue.Quantity -> answer.value
        else -> null
    }

    private fun numeric(
        kind: GroveTaskKind.Numeric,
        value: Double,
    ): GroveAnswerValidation = when {
        kind.minimum != null && value < kind.minimum -> invalid(GroveValidationIssue.BelowMinimum(minimum = kind.minimum))
        kind.maximum != null && value > kind.maximum -> invalid(GroveValidationIssue.AboveMaximum(maximum = kind.maximum))
        kind.maxDecimalPlaces != null && decimalPlaces(value) > kind.maxDecimalPlaces ->
            invalid(GroveValidationIssue.TooManyDecimalPlaces(maximum = kind.maxDecimalPlaces))
        else -> GroveAnswerValidation.Valid
    }

    private fun decimalPlaces(value: Double): Int = BigDecimal.valueOf(value).stripTrailingZeros().scale().coerceAtLeast(0)

    private fun attachments(
        kind: GroveTaskKind.FileAttachment,
        answer: GroveAnswerValue.Attachments,
    ): GroveAnswerValidation {
        val maxSize = kind.maxSize ?: return GroveAnswerValidation.Valid
        val oversized = answer.files.firstOrNull { it.size > maxSize } ?: return GroveAnswerValidation.Valid
        return invalid(GroveValidationIssue.FileTooLarge(fileName = oversized.fileName, maximumBytes = maxSize))
    }

    private fun invalid(issue: GroveValidationIssue): GroveAnswerValidation = GroveAnswerValidation.Invalid(issue)
}
