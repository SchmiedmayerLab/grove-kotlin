//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.screen

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.ui.text.input.KeyboardType
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.grovealliance.core.foundation.TimeProvider
import org.grovealliance.questionnaire.internal.model.GroveAnswerValue
import org.grovealliance.questionnaire.internal.model.GroveTaskKind
import org.grovealliance.questionnaire.internal.model.GroveTemporalValue
import org.grovealliance.questionnaire.internal.model.GroveValidationIssue
import org.grovealliance.resources.Strings
import org.grovealliance.ui.DatePickerDialog
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.TimePickerDialog
import org.grovealliance.ui.questionnaire.InputFieldRow
import org.grovealliance.ui.questionnaire.MenuRow
import org.grovealliance.ui.questionnaire.PickerRow
import org.grovealliance.ui.questionnaire.QuestionRow
import org.grovealliance.ui.questionnaire.SliderRow
import org.grovealliance.ui.questionnaire.TextAreaRow
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

/**
 * Maps typed and picked answers to the rows entering them.
 */
internal interface QuestionnaireEntryRowMapper {

    /**
     * The field a free text of [kind] is typed in.
     */
    fun mapFreeText(
        input: QuestionnaireCardInput,
        kind: GroveTaskKind.FreeText,
    ): List<QuestionRow>

    /**
     * The field or slider a number of [kind] is entered with, its unit names in [language].
     */
    fun mapNumeric(
        input: QuestionnaireCardInput,
        kind: GroveTaskKind.Numeric,
        language: String?,
    ): List<QuestionRow>

    /**
     * The row opening the pickers for a date, time or both of [kind]; the time picker is headed by
     * the task's short title in [language], if it has one.
     */
    fun mapDateTime(
        input: QuestionnaireCardInput,
        kind: GroveTaskKind.DateTime,
        language: String?,
    ): List<QuestionRow>
}

/**
 * Default [QuestionnaireEntryRowMapper]. Text that is no number gives no answer and an entry issue;
 * pickers answer only when confirmed.
 */
internal class QuestionnaireEntryRowMapperImpl(
    private val formatter: QuestionnaireValueFormatter,
    private val timeProvider: TimeProvider,
) : QuestionnaireEntryRowMapper {

    override fun mapFreeText(
        input: QuestionnaireCardInput,
        kind: GroveTaskKind.FreeText,
    ): List<QuestionRow> {
        val initial = QuestionnaireEntry.Empty.copy(text = (input.answer() as? GroveAnswerValue.Text)?.text.orEmpty())
        val text = input.entered(initial) { it.text }
        val onValueChange = { value: String ->
            input.onEntry((input.entry.value ?: initial).copy(text = value))
            input.onAnswer(GroveAnswerValue.Text(text = value).takeUnless { it.isEmpty })
        }
        val placeholder = StringResource(Strings.questionnaire_answer_placeholder)
        return listOf(
            if (kind.isMultiline) {
                TextAreaRow(value = text, placeholder = placeholder, onValueChange = onValueChange)
            } else {
                InputFieldRow(
                    value = text,
                    placeholder = placeholder,
                    suffix = null,
                    keyboardType = keyboardType(kind),
                    hasNextField = input.hasNextField,
                    onValueChange = onValueChange,
                    onDone = input.onTypingFinished,
                )
            },
        )
    }

    override fun mapNumeric(
        input: QuestionnaireCardInput,
        kind: GroveTaskKind.Numeric,
        language: String?,
    ): List<QuestionRow> = when (val mode = kind.inputMode) {
        is GroveTaskKind.Numeric.InputMode.Slider -> listOf(sliderRow(input, kind, mode))
        is GroveTaskKind.Numeric.InputMode.NumberPad -> listOf(numberRow(input, kind, mode, language))
    }

    override fun mapDateTime(
        input: QuestionnaireCardInput,
        kind: GroveTaskKind.DateTime,
        language: String?,
    ): List<QuestionRow> {
        val (label, placeholder) = when (kind.style) {
            GroveTaskKind.DateTime.Style.Date -> Strings.questionnaire_date to Strings.questionnaire_date_placeholder
            GroveTaskKind.DateTime.Style.Time -> Strings.questionnaire_time to Strings.questionnaire_time_placeholder
            GroveTaskKind.DateTime.Style.DateAndTime -> Strings.questionnaire_date_time to Strings.questionnaire_date_time_placeholder
        }
        return listOf(
            PickerRow(
                label = StringResource(label),
                value = input.answered { answer -> temporalOf(answer)?.let { StringResource(formatter.temporal(it)) } },
                placeholder = StringResource(placeholder),
                onClick = { openPicker(input, kind, language) },
            ),
        )
    }

    private fun numberRow(
        input: QuestionnaireCardInput,
        kind: GroveTaskKind.Numeric,
        mode: GroveTaskKind.Numeric.InputMode.NumberPad,
        language: String?,
    ): InputFieldRow {
        val answer = input.answer()
        val initial = QuestionnaireEntry.Empty.copy(
            text = numberOf(answer)?.let(formatter::editableNumber).orEmpty(),
            unitCode = (answer as? GroveAnswerValue.Quantity)?.unitCode ?: kind.unitOptions.firstOrNull()?.code,
        )
        fun current(): QuestionnaireEntry = input.entry.value ?: initial
        val unit = input.entered(initial) { it.unitCode }
        val onPickUnit = { picked: String ->
            input.onEntry(current().copy(unitCode = picked))
            input.onAnswer(numberAnswer(kind, numberOf(input.answer()), picked))
        }
        val minimum = kind.minimum
        val maximum = kind.maximum
        return InputFieldRow(
            value = input.entered(initial) { it.text },
            placeholder = if (minimum != null && maximum != null) {
                StringResource(Strings.questionnaire_range_placeholder, formatter.number(minimum), formatter.number(maximum))
            } else {
                StringResource(Strings.questionnaire_number_placeholder)
            },
            suffix = when {
                kind.unitOptions.size > 1 -> InputFieldRow.Suffix.Menu(
                    value = unit.map { code -> StringResource(unitTitle(kind, code, language)) }
                        .stateIn(input.scope, SharingStarted.Eagerly, StringResource(unitTitle(kind, unit.value, language))),
                    items = unit.map { code -> unitItems(kind, code, language, onPickUnit) }
                        .stateIn(input.scope, SharingStarted.Eagerly, unitItems(kind, unit.value, language, onPickUnit)),
                )
                kind.unit.isEmpty -> null
                else -> InputFieldRow.Suffix.Label(text = StringResource(kind.unit.resolved(language)))
            },
            keyboardType = if (mode.integer) KeyboardType.Number else KeyboardType.Decimal,
            hasNextField = input.hasNextField,
            onValueChange = { value ->
                val number = formatter.parseNumber(value)
                val entry = current()
                input.onEntry(
                    entry.copy(
                        text = value,
                        issue = GroveValidationIssue.UnexpectedFormat(format = GroveValidationIssue.Format.Number)
                            .takeIf { number == null && value.isNotBlank() },
                    ),
                )
                input.onAnswer(numberAnswer(kind, number, entry.unitCode))
            },
            onDone = input.onTypingFinished,
        )
    }

    private fun numberAnswer(
        kind: GroveTaskKind.Numeric,
        value: Double?,
        unitCode: String?,
    ): GroveAnswerValue? = when {
        value == null -> null
        kind.unitOptions.size > 1 -> unitCode?.let { GroveAnswerValue.Quantity(value = value, unitCode = it) }
        else -> GroveAnswerValue.Number(value = value)
    }

    private fun unitTitle(
        kind: GroveTaskKind.Numeric,
        code: String?,
        language: String?,
    ): String = kind.unitOptions.firstOrNull { it.code == code }?.display?.resolved(language).orEmpty()

    private fun unitItems(
        kind: GroveTaskKind.Numeric,
        selected: String?,
        language: String?,
        onPick: (String) -> Unit,
    ): List<MenuRow.Item> = kind.unitOptions.map { option ->
        MenuRow.Item(
            title = StringResource(option.display.resolved(language)),
            icon = null,
            isSelected = option.code == selected,
            onClick = { onPick(option.code) },
        )
    }

    private fun sliderRow(
        input: QuestionnaireCardInput,
        kind: GroveTaskKind.Numeric,
        mode: GroveTaskKind.Numeric.InputMode.Slider,
    ): SliderRow {
        val minimum = kind.minimum ?: DEFAULT_MINIMUM
        val maximum = kind.maximum ?: DEFAULT_MAXIMUM
        val scale = BigDecimal.valueOf(mode.step).stripTrailingZeros().scale().coerceAtLeast(0)
        return SliderRow(
            value = input.answered { answer -> numberOf(answer)?.toFloat() },
            range = minimum.toFloat()..maximum.toFloat(),
            step = mode.step.toFloat(),
            onValueChange = { value ->
                val steps = Math.round((value - minimum) / mode.step)
                val rounded = BigDecimal.valueOf(minimum + steps * mode.step).setScale(scale, RoundingMode.HALF_UP).toDouble()
                input.onAnswer(GroveAnswerValue.Number(value = rounded))
            },
        )
    }

    private fun openPicker(
        input: QuestionnaireCardInput,
        kind: GroveTaskKind.DateTime,
        language: String?,
    ) {
        val current = temporalOf(input.answer())
        val answer = { value: GroveTemporalValue -> input.onAnswer(GroveAnswerValue.Temporal(value = value)) }
        when (kind.style) {
            GroveTaskKind.DateTime.Style.Date -> showDatePicker(input, kind, current) { date ->
                answer(GroveTemporalValue.Date(date = date))
            }
            GroveTaskKind.DateTime.Style.Time -> showTimePicker(input, current, language) { time ->
                answer(GroveTemporalValue.Time(time = time))
            }
            GroveTaskKind.DateTime.Style.DateAndTime -> showDatePicker(input, kind, current) { date ->
                showTimePicker(input, current, language) { time -> answer(GroveTemporalValue.DateTime(dateTime = date.atTime(time))) }
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    private fun showDatePicker(
        input: QuestionnaireCardInput,
        kind: GroveTaskKind.DateTime,
        current: GroveTemporalValue?,
        onSelect: (LocalDate) -> Unit,
    ) {
        val earliest = kind.minValue?.asDate()
        val latest = kind.maxValue?.asDate()
        val today = timeProvider.nowLocalDate()
        val selection = current?.asDate() ?: listOfNotNull(earliest, today).max().let { date -> latest?.let { minOf(date, it) } ?: date }
        input.showDialog(
            DatePickerDialog(
                selection = selection,
                displayedMonth = selection,
                selectableDates = object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                        val date = Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate()
                        return (earliest == null || date >= earliest) && (latest == null || date <= latest)
                    }

                    override fun isSelectableYear(year: Int): Boolean =
                        (earliest == null || year >= earliest.year) && (latest == null || year <= latest.year)
                },
                confirmTitle = StringResource(Strings.questionnaire_ok),
                dismissTitle = StringResource(Strings.questionnaire_cancel),
                onSelect = onSelect,
            ),
        )
    }

    private fun showTimePicker(
        input: QuestionnaireCardInput,
        current: GroveTemporalValue?,
        language: String?,
        onSelect: (LocalTime) -> Unit,
    ) {
        val time = current?.takeUnless { it is GroveTemporalValue.Date }?.asTime() ?: timeProvider.nowLocalTime()
        val header = input.task.shortTitle?.resolved(language)?.trim().orEmpty()
        input.showDialog(
            TimePickerDialog(
                header = header.takeIf { it.isNotEmpty() }?.let { StringResource(it) },
                selection = TimePickerDialog.Time(hour = time.hour, minute = time.minute),
                onSelect = { onSelect(LocalTime.of(it.hour, it.minute)) },
            ),
        )
    }

    private fun keyboardType(kind: GroveTaskKind.FreeText): KeyboardType = when {
        kind.expectsUrl -> KeyboardType.Uri
        else -> when (kind.keyboard) {
            GroveTaskKind.FreeText.Keyboard.Phone -> KeyboardType.Phone
            GroveTaskKind.FreeText.Keyboard.Email -> KeyboardType.Email
            GroveTaskKind.FreeText.Keyboard.Number -> KeyboardType.Decimal
            GroveTaskKind.FreeText.Keyboard.Url -> KeyboardType.Uri
            null -> KeyboardType.Text
        }
    }

    private fun numberOf(answer: GroveAnswerValue?): Double? = when (answer) {
        is GroveAnswerValue.Number -> answer.value
        is GroveAnswerValue.Quantity -> answer.value
        else -> null
    }

    private fun temporalOf(answer: GroveAnswerValue?): GroveTemporalValue? = (answer as? GroveAnswerValue.Temporal)?.value

    private companion object {
        const val DEFAULT_MINIMUM = 0.0
        const val DEFAULT_MAXIMUM = 100.0
    }
}
