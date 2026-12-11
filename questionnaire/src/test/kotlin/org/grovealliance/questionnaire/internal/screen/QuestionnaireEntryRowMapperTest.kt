//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.screen

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.text.input.KeyboardType
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.MutableStateFlow
import org.grovealliance.core.foundation.FakeLocaleProvider
import org.grovealliance.questionnaire.internal.fhir.FhirMapperFixtures
import org.grovealliance.questionnaire.internal.model.GroveAnswerValue
import org.grovealliance.questionnaire.internal.model.GroveAnswerValueFixtures
import org.grovealliance.questionnaire.internal.model.GroveLocalizedTextFixtures
import org.grovealliance.questionnaire.internal.model.GroveNumericInputModeFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireAnswersFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireEvaluation
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireEvaluationFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireSectionFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireTask
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireTaskFixtures
import org.grovealliance.questionnaire.internal.model.GroveTaskKind
import org.grovealliance.questionnaire.internal.model.GroveTaskKindFixtures
import org.grovealliance.questionnaire.internal.model.GroveTemporalValueFixtures
import org.grovealliance.questionnaire.internal.model.GroveUnitOptionFixtures
import org.grovealliance.questionnaire.internal.model.GroveValidationIssue
import org.grovealliance.questionnaire.internal.model.GroveValidationIssueFixtures
import org.grovealliance.resources.Strings
import org.grovealliance.ui.DatePickerDialog
import org.grovealliance.ui.DialogComposableContent
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.TimePickerDialog
import org.grovealliance.ui.questionnaire.InputFieldRow
import org.grovealliance.ui.questionnaire.PickerRow
import org.grovealliance.ui.questionnaire.SliderRow
import org.grovealliance.ui.questionnaire.TextAreaRow
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import java.util.Locale

class QuestionnaireEntryRowMapperTest {
    private val localeProvider = FakeLocaleProvider()
    private val mapper = QuestionnaireEntryRowMapperImpl(
        formatter = QuestionnaireValueFormatterImpl(localeProvider = localeProvider),
        timeProvider = FhirMapperFixtures.createTimeProvider(),
    )
    private val answers = mutableListOf<GroveAnswerValue?>()
    private val dialogs = mutableListOf<DialogComposableContent>()
    private val entry = MutableStateFlow<QuestionnaireEntry?>(null)
    private val kg = GroveUnitOptionFixtures.create(display = GroveLocalizedTextFixtures.create(base = "kilograms"), code = "kg")
    private val lb = GroveUnitOptionFixtures.create(display = GroveLocalizedTextFixtures.create(base = "pounds"), code = "[lb_av]")

    @Test
    fun `a free text keeps the text as typed, reports it and offers the keyboard it asks for`() {
        // given
        val kinds = listOf(
            GroveTaskKindFixtures.createFreeText(),
            GroveTaskKindFixtures.createFreeText(expectsUrl = true),
            GroveTaskKindFixtures.createFreeText(keyboard = GroveTaskKind.FreeText.Keyboard.Email),
            GroveTaskKindFixtures.createFreeText(keyboard = GroveTaskKind.FreeText.Keyboard.Phone),
        )
        val field = mapper.mapFreeText(input(), kinds.first()).single() as InputFieldRow

        // when
        field.onValueChange("Tea")
        field.onValueChange("")

        // then
        assertThat(field.placeholder).isEqualTo(StringResource(Strings.questionnaire_answer_placeholder))
        assertThat(field.value.value).isEmpty()
        assertThat(answers).containsExactly(GroveAnswerValueFixtures.createText(text = "Tea"), null).inOrder()
        assertThat(kinds.map { (mapper.mapFreeText(input(), it).single() as InputFieldRow).keyboardType })
            .containsExactly(KeyboardType.Text, KeyboardType.Uri, KeyboardType.Email, KeyboardType.Phone)
            .inOrder()
    }

    @Test
    fun `a multiline free text is typed in a text area seeded with the answer`() {
        // when
        val rows = mapper.mapFreeText(
            input(answer = GroveAnswerValueFixtures.createText(text = "Notes")),
            GroveTaskKindFixtures.createFreeText(isMultiline = true),
        )

        // then
        assertThat((rows.single() as TextAreaRow).value.value).isEqualTo("Notes")
    }

    @Test
    fun `a typed number is read in the current locale, and text that is no number gives no answer`() {
        // given
        localeProvider.setCurrentLocale(Locale.GERMANY)
        val field = numberField(GroveTaskKindFixtures.createNumeric(), answer = GroveAnswerValueFixtures.createNumber(value = 2.5))

        // when
        field.onValueChange("1,5")
        field.onValueChange("1,")
        field.onValueChange("abc")

        // then
        assertThat(answers).containsExactly(
            GroveAnswerValueFixtures.createNumber(value = 1.5),
            GroveAnswerValueFixtures.createNumber(value = 1.0),
            null,
        ).inOrder()
        assertThat(field.value.value).isEqualTo("abc")
    }

    @Test
    fun `text that is no finite number gives no answer and an issue until it is cleared or a number`() {
        // given
        val field = numberField(GroveTaskKindFixtures.createNumeric())
        val issues = mutableListOf<GroveValidationIssue?>()

        // when
        listOf("NaN", "Infinity", "1e5", "0x10", "1.5f", "9".repeat(400), "1,5", "", "-2.5").forEach { text ->
            field.onValueChange(text)
            issues += entry.value?.issue
        }

        // then
        val number = GroveValidationIssueFixtures.createUnexpectedFormat(format = GroveValidationIssue.Format.Number)
        assertThat(issues).containsExactly(number, number, number, number, number, number, number, null, null).inOrder()
        assertThat(answers.dropLast(1)).containsExactly(null, null, null, null, null, null, null, null).inOrder()
        assertThat(answers.last()).isEqualTo(GroveAnswerValueFixtures.createNumber(value = -2.5))
    }

    @Test
    fun `a number field is seeded with the answer, offers the range and trails its fixed unit`() {
        // given
        val kind = GroveTaskKindFixtures.createNumeric(
            inputMode = GroveNumericInputModeFixtures.createNumberPad(integer = true),
            minimum = 1000.0,
            maximum = 2000.0,
            unit = GroveLocalizedTextFixtures.create(base = "minutes"),
        )

        // when
        val field = numberField(kind, answer = GroveAnswerValueFixtures.createNumber(value = 1500.0))

        // then
        assertThat(field.value.value).isEqualTo("1500")
        assertThat(field.placeholder).isEqualTo(StringResource(Strings.questionnaire_range_placeholder, "1,000", "2,000"))
        assertThat(field.suffix).isEqualTo(InputFieldRow.Suffix.Label(text = StringResource("minutes")))
        assertThat(field.keyboardType).isEqualTo(KeyboardType.Number)
    }

    @Test
    fun `a number without both bounds asks for a number, without a unit nothing trails it`() {
        // when
        val field = numberField(GroveTaskKindFixtures.createNumeric(minimum = 0.0))

        // then
        assertThat(field.placeholder).isEqualTo(StringResource(Strings.questionnaire_number_placeholder))
        assertThat(field.suffix).isNull()
        assertThat(field.keyboardType).isEqualTo(KeyboardType.Decimal)
    }

    @Test
    fun `with several units the number is a quantity in the unit picked from the menu`() {
        // given
        val kind = GroveTaskKindFixtures.createNumeric(valueKind = GroveTaskKind.Numeric.ValueKind.Quantity, unitOptions = listOf(kg, lb))
        val evaluation = MutableStateFlow(evaluation())
        val field = numberField(kind, evaluation = evaluation)
        val menu = field.suffix as InputFieldRow.Suffix.Menu

        // when
        field.onValueChange("70")
        evaluation.value = evaluation(answer = GroveAnswerValueFixtures.createQuantity(value = 70.0, unitCode = "kg"))
        menu.items.value.last().onClick()

        // then
        assertThat(answers).containsExactly(
            GroveAnswerValueFixtures.createQuantity(value = 70.0, unitCode = "kg"),
            GroveAnswerValueFixtures.createQuantity(value = 70.0, unitCode = "[lb_av]"),
        ).inOrder()
        assertThat(menu.value.value).isEqualTo(StringResource("pounds"))
        assertThat(menu.items.value.map { it.isSelected }).containsExactly(false, true).inOrder()
    }

    @Test
    fun `a slider runs between the bounds and rounds to its step`() {
        // given
        val kind = GroveTaskKindFixtures.createNumeric(
            inputMode = GroveNumericInputModeFixtures.createSlider(step = 0.5),
            minimum = 1.0,
            maximum = 5.0,
        )
        val slider = mapper.mapNumeric(input(answer = GroveAnswerValueFixtures.createNumber(value = 2.0)), kind, language = null)
            .single() as SliderRow

        // when
        slider.onValueChange(3.3f)

        // then
        assertThat(slider.range).isEqualTo(1f..5f)
        assertThat(slider.step).isEqualTo(0.5f)
        assertThat(slider.value.value).isEqualTo(2f)
        assertThat(answers).containsExactly(GroveAnswerValueFixtures.createNumber(value = 3.5))
    }

    @Test
    fun `a slider without bounds runs from 0 to 100`() {
        // when
        val slider = mapper.mapNumeric(
            input(),
            GroveTaskKindFixtures.createNumeric(inputMode = GroveNumericInputModeFixtures.createSlider()),
            language = null,
        ).single() as SliderRow

        // then
        assertThat(slider.range).isEqualTo(0f..100f)
        assertThat(slider.value.value).isNull()
    }

    @Test
    fun `a date is picked in a dialog opening on today within the bounds, and answered when confirmed`() {
        // given
        val kind = GroveTaskKindFixtures.createDateTime(
            minValue = GroveTemporalValueFixtures.createDate(date = LocalDate.of(2026, 2, 1)),
            maxValue = GroveTemporalValueFixtures.createDate(date = LocalDate.of(2026, 3, 1)),
        )
        val row = mapper.mapDateTime(input(), kind, language = null).single() as PickerRow

        // when
        row.onClick()
        val dialog = dialogs.single() as DatePickerDialog
        dialog.onSelect(LocalDate.of(2026, 2, 14))

        // then
        assertThat(row.label).isEqualTo(StringResource(Strings.questionnaire_date))
        assertThat(row.placeholder).isEqualTo(StringResource(Strings.questionnaire_date_placeholder))
        assertThat(dialog.selection).isEqualTo(LocalDate.of(2026, 2, 1))
        assertThat(selectable(dialog, LocalDate.of(2026, 1, 31), LocalDate.of(2026, 2, 1), LocalDate.of(2026, 3, 2)))
            .containsExactly(false, true, false)
            .inOrder()
        assertThat(answers).containsExactly(
            GroveAnswerValueFixtures.createTemporal(GroveTemporalValueFixtures.createDate(LocalDate.of(2026, 2, 14))),
        )
    }

    @Test
    fun `a picked value is shown formatted, and closing the dialog leaves the answer`() {
        // given
        val answer = GroveAnswerValueFixtures.createTemporal(GroveTemporalValueFixtures.createTime(time = LocalTime.of(18, 30)))
        val kind = GroveTaskKindFixtures.createDateTime(style = GroveTaskKind.DateTime.Style.Time)
        val row = mapper.mapDateTime(input(answer = answer), kind, language = null).single() as PickerRow

        // when
        row.onClick()
        val dialog = dialogs.single() as TimePickerDialog
        dialog.onDismiss()

        // then
        assertThat(row.label).isEqualTo(StringResource(Strings.questionnaire_time))
        assertThat(row.value.value).isEqualTo(StringResource("6:30 PM"))
        assertThat(dialog.selection).isEqualTo(TimePickerDialog.Time(hour = 18, minute = 30))
        assertThat(answers).isEmpty()
    }

    @Test
    fun `a date and time asks for the date, then the time opening on now`() {
        // given
        val kind = GroveTaskKindFixtures.createDateTime(style = GroveTaskKind.DateTime.Style.DateAndTime)
        val row = mapper.mapDateTime(input(), kind, language = null).single() as PickerRow

        // when
        row.onClick()
        (dialogs.last() as DatePickerDialog).onSelect(LocalDate.of(2026, 1, 2))
        val time = dialogs.last() as TimePickerDialog
        time.onSelect(TimePickerDialog.Time(hour = 7, minute = 15))

        // then
        assertThat(time.selection).isEqualTo(TimePickerDialog.Time(hour = 13, minute = 0))
        assertThat(answers).containsExactly(
            GroveAnswerValueFixtures.createTemporal(GroveTemporalValueFixtures.createDateTime(LocalDateTime.of(2026, 1, 2, 7, 15))),
        )
    }

    @Test
    fun `the time picker is headed by the task's short title in the language`() {
        // given
        val kind = GroveTaskKindFixtures.createDateTime(style = GroveTaskKind.DateTime.Style.Time)
        val task = GroveQuestionnaireTaskFixtures.create(
            title = GroveLocalizedTextFixtures.create(base = "What time do you go to bed on workdays?"),
            shortTitle = GroveLocalizedTextFixtures.create(
                base = "Bedtime",
                translations = mapOf("es" to "Hora de dormir"),
            ),
        )

        // when
        (mapper.mapDateTime(input(task = task), kind, language = "es").single() as PickerRow).onClick()

        // then
        assertThat((dialogs.single() as TimePickerDialog).header).isEqualTo(StringResource("Hora de dormir"))
    }

    @Test
    fun `the time picker has no header when the task has no short title`() {
        // given
        val kind = GroveTaskKindFixtures.createDateTime(style = GroveTaskKind.DateTime.Style.Time)
        val task = GroveQuestionnaireTaskFixtures.create(
            title = GroveLocalizedTextFixtures.create(base = "What time do you go to bed on workdays?"),
        )

        // when
        (mapper.mapDateTime(input(task = task), kind, language = null).single() as PickerRow).onClick()

        // then
        assertThat((dialogs.single() as TimePickerDialog).header).isNull()
    }

    private fun numberField(
        kind: GroveTaskKind.Numeric,
        answer: GroveAnswerValue? = null,
        evaluation: MutableStateFlow<GroveQuestionnaireEvaluation> = MutableStateFlow(evaluation(answer)),
    ) = mapper.mapNumeric(input(evaluation = evaluation), kind, language = null).single() as InputFieldRow

    private fun input(
        answer: GroveAnswerValue? = null,
        evaluation: MutableStateFlow<GroveQuestionnaireEvaluation> = MutableStateFlow(evaluation(answer)),
        task: GroveQuestionnaireTask = GroveQuestionnaireTaskFixtures.create(),
    ) = QuestionnaireCardInputFixtures.create(
        task = task,
        evaluation = evaluation,
        entry = entry,
        onEntry = { entry.value = it },
        onAnswer = { answers += it },
        showDialog = { dialogs += it },
    )

    private fun evaluation(answer: GroveAnswerValue? = null): GroveQuestionnaireEvaluation = GroveQuestionnaireEvaluationFixtures.create(
        questionnaire = GroveQuestionnaireFixtures.create(sections = listOf(GroveQuestionnaireSectionFixtures.create())),
        answers = GroveQuestionnaireAnswersFixtures.create(values = listOfNotNull(answer).associateBy { "task" }),
    )

    @OptIn(ExperimentalMaterial3Api::class)
    private fun selectable(
        dialog: DatePickerDialog,
        vararg dates: LocalDate,
    ): List<Boolean> = dates.map { dialog.selectableDates.isSelectableDate(it.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()) }
}
