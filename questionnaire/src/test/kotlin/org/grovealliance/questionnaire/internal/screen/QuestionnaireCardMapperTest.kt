//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.screen

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.MutableStateFlow
import org.grovealliance.core.foundation.FakeLocaleProvider
import org.grovealliance.questionnaire.FakeQuestionKind
import org.grovealliance.questionnaire.internal.fhir.FhirMapperFixtures
import org.grovealliance.questionnaire.internal.model.GroveAnswerValidation
import org.grovealliance.questionnaire.internal.model.GroveAnswerValidationFixtures
import org.grovealliance.questionnaire.internal.model.GroveAnswerValue
import org.grovealliance.questionnaire.internal.model.GroveAnswerValueFixtures
import org.grovealliance.questionnaire.internal.model.GroveChoiceOptionFixtures
import org.grovealliance.questionnaire.internal.model.GroveLanguageResolverImpl
import org.grovealliance.questionnaire.internal.model.GroveLocalizedText
import org.grovealliance.questionnaire.internal.model.GroveLocalizedTextFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireAnswersFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireEvaluation
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireEvaluationFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireSectionFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireTask
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireTaskFixtures
import org.grovealliance.questionnaire.internal.model.GroveTaskKind
import org.grovealliance.questionnaire.internal.model.GroveTaskKindFixtures
import org.grovealliance.questionnaire.internal.model.GroveValidationIssue
import org.grovealliance.questionnaire.internal.model.GroveValidationIssueFixtures
import org.grovealliance.resources.Strings
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.questionnaire.InstructionRow
import org.grovealliance.ui.questionnaire.MenuRow
import org.grovealliance.ui.questionnaire.OptionInputRow
import org.grovealliance.ui.questionnaire.OptionListRow
import org.grovealliance.ui.questionnaire.OptionRow
import org.grovealliance.ui.questionnaire.OptionStripRow
import org.grovealliance.ui.questionnaire.QuestionCard
import org.grovealliance.ui.questionnaire.SearchFieldRow
import org.junit.Test
import java.util.Locale

class QuestionnaireCardMapperTest {
    private val localeProvider = FakeLocaleProvider()
    private val languages = GroveLanguageResolverImpl(localeProvider = localeProvider)
    private val formatter = QuestionnaireValueFormatterImpl(localeProvider = localeProvider)
    private val issues = QuestionnaireIssueMapperImpl(formatter = formatter, languages = languages)
    private val mapper = QuestionnaireCardMapperImpl(
        issues = issues,
        entries = QuestionnaireEntryRowMapperImpl(formatter = formatter, timeProvider = FhirMapperFixtures.createTimeProvider()),
        languages = languages,
    )
    private val answers = mutableListOf<GroveAnswerValue?>()
    private val entry = MutableStateFlow<QuestionnaireEntry?>(null)
    private val optionA = option(id = "a", title = "A")
    private val optionB = option(id = "b", title = "B", subtitle = "About B")
    private val none = GroveChoiceOptionFixtures.create(id = "none", title = text("None"), isExclusive = true)

    @Test
    fun `the header joins prefix and title, prefers the markdown title, and the card shows subtitle and footer`() {
        // given
        val task = GroveQuestionnaireTaskFixtures.create(
            title = text("Plain"),
            markdownText = text("**Bold**"),
            prefix = text("1."),
            subtitle = text("Think of last week"),
            footer = text("More information"),
        )

        // when
        val card = map(task)

        // then
        assertThat(card.header?.title).isEqualTo(StringResource("1. **Bold**"))
        assertThat(card.header?.subtitle).isEqualTo(StringResource("Think of last week"))
        assertThat(card.footer).isEqualTo(StringResource("More information"))
    }

    @Test
    fun `texts are shown in the language resolved for the current locale`() {
        // given
        localeProvider.setCurrentLocale(Locale.forLanguageTag("es-US"))
        val task = GroveQuestionnaireTaskFixtures.create(title = text("Question", "es-US" to "Pregunta"))

        // when
        val card = map(task)

        // then
        assertThat(card.header?.title).isEqualTo(StringResource("Pregunta"))
        assertThat((card.rows.first() as OptionRow).title).isEqualTo(StringResource(Strings.questionnaire_yes))
    }

    @Test
    fun `a text to read has no header and shows its text`() {
        // given
        val task = GroveQuestionnaireTaskFixtures.create(kind = GroveTaskKindFixtures.createInstructional(text = text("Welcome")))

        // when
        val card = map(task)

        // then
        assertThat(card.header).isNull()
        assertThat(card.rows).containsExactly(InstructionRow(text = StringResource("Welcome")))
        assertThat(card.footer).isNull()
    }

    @Test
    fun `an invalid answer is shown at once, an incomplete or missing one only after trying to move on`() {
        // given
        val required = GroveQuestionnaireTaskFixtures.create(id = "required", isOptional = false)
        val invalid = GroveQuestionnaireTaskFixtures.create(id = "invalid")
        val incomplete = GroveQuestionnaireTaskFixtures.create(id = "incomplete")
        val evaluation = MutableStateFlow(
            evaluation(
                tasks = listOf(required, invalid, incomplete),
                validations = mapOf(
                    "invalid" to GroveAnswerValidationFixtures.createInvalid(GroveValidationIssueFixtures.createTooShort(minimum = 3)),
                    "incomplete" to GroveAnswerValidationFixtures.createIncomplete(),
                ),
            ),
        )
        val tooShort = issues.map(GroveValidationIssueFixtures.createTooShort(minimum = 3), evaluation.value.questionnaire)
        val attempted = MutableStateFlow(false)
        val cards = listOf(required, invalid, incomplete).map { map(it, evaluation = evaluation, continueAttempted = attempted) }
        val before = cards.map { it.message.text.value }
        val blockingBefore = cards.map { it.isBlocking.value }

        // when
        attempted.value = true

        // then
        assertThat(before).containsExactly(null, tooShort, null).inOrder()
        assertThat(blockingBefore).containsExactly(false, false, false)
        assertThat(cards.map { it.message.text.value }).containsExactly(
            StringResource(Strings.questionnaire_answer_required),
            tooShort,
            StringResource(Strings.questionnaire_missing_other_text),
        ).inOrder()
        assertThat(cards.map { it.isBlocking.value }).containsExactly(true, true, true)
    }

    @Test
    fun `an issue with the typed text is shown at once, ahead of the answer's validation`() {
        // given
        val task = GroveQuestionnaireTaskFixtures.create(isOptional = false)
        val card = map(task, continueAttempted = MutableStateFlow(true))
        val required = card.message.text.value

        // when
        entry.value = QuestionnaireEntry.Empty.copy(
            issue = GroveValidationIssueFixtures.createUnexpectedFormat(format = GroveValidationIssue.Format.Number),
        )
        val typed = card.message.text.value
        entry.value = QuestionnaireEntry.Empty

        // then
        assertThat(typed).isEqualTo(StringResource(Strings.questionnaire_format_number))
        assertThat(required).isEqualTo(StringResource(Strings.questionnaire_answer_required))
        assertThat(card.message.text.value).isEqualTo(required)
    }

    @Test
    fun `the message and blocking mark follow the answers`() {
        // given
        val task = GroveQuestionnaireTaskFixtures.create(isOptional = false)
        val evaluation = MutableStateFlow(evaluation(tasks = listOf(task)))
        val card = map(task, evaluation = evaluation, continueAttempted = MutableStateFlow(true))

        // when
        evaluation.value = evaluation(tasks = listOf(task), answers = mapOf("task" to GroveAnswerValueFixtures.createYesNo()))

        // then
        assertThat(card.message.text.value).isNull()
        assertThat(card.isBlocking.value).isFalse()
    }

    @Test
    fun `a yes-or-no question picks Yes or No and takes the picked one back`() {
        // given
        val task = GroveQuestionnaireTaskFixtures.create()
        val yes = GroveAnswerValueFixtures.createYesNo(value = true)
        val card = map(task, evaluation = MutableStateFlow(evaluation(tasks = listOf(task), answers = mapOf("task" to yes))))
        val rows = card.rows.map { it as OptionRow }

        // when
        rows.forEach { it.onClick() }

        // then
        assertThat(rows.map { it.title }).containsExactly(
            StringResource(Strings.questionnaire_yes),
            StringResource(Strings.questionnaire_no),
        ).inOrder()
        assertThat(rows.map { it.mark }.toSet()).containsExactly(OptionRow.Mark.Single)
        assertThat(rows.map { it.isSelected.value }).containsExactly(true, false).inOrder()
        assertThat(answers).containsExactly(null, GroveAnswerValueFixtures.createYesNo(value = false)).inOrder()
    }

    @Test
    fun `a single choice lists its options, replaces the pick and takes the picked one back`() {
        // given
        val task = choiceTask(GroveTaskKindFixtures.createChoice(options = listOf(optionA, optionB)))
        val card = map(task, evaluation = MutableStateFlow(evaluation(tasks = listOf(task), answers = mapOf("task" to choice("a")))))
        val rows = card.rows.map { it as OptionRow }

        // when
        rows.forEach { it.onClick() }

        // then
        assertThat(rows.map { it.title }).containsExactly(StringResource("A"), StringResource("B")).inOrder()
        assertThat(rows.map { it.subtitle }).containsExactly(null, StringResource("About B")).inOrder()
        assertThat(rows.map { it.mark }.toSet()).containsExactly(OptionRow.Mark.Single)
        assertThat(rows.map { it.isSelected.value }).containsExactly(true, false).inOrder()
        assertThat(answers).containsExactly(null, choice("b")).inOrder()
    }

    @Test
    fun `a multiple choice adds picks and an exclusive option clears the others`() {
        // given
        val task = choiceTask(GroveTaskKindFixtures.createChoice(options = listOf(optionA, optionB, none), allowsMultipleSelection = true))
        val card = map(task, evaluation = MutableStateFlow(evaluation(tasks = listOf(task), answers = mapOf("task" to choice("a")))))
        val rows = card.rows.map { it as OptionRow }

        // when
        rows.forEach { it.onClick() }

        // then
        assertThat(rows.map { it.mark }.toSet()).containsExactly(OptionRow.Mark.Multiple)
        assertThat(answers).containsExactly(null, choice("a", "b"), choice("none")).inOrder()
    }

    @Test
    fun `an open choice ends with Other and its text field`() {
        // given
        val task = choiceTask(GroveTaskKindFixtures.createChoice(options = listOf(optionA), hasOtherOption = true))
        val evaluation = MutableStateFlow(evaluation(tasks = listOf(task)))
        val card = map(task, evaluation = evaluation)
        val other = card.rows.last() as OptionInputRow

        // when
        other.onClick()
        evaluation.value = evaluation(tasks = listOf(task), answers = mapOf("task" to choice(other = "")))
        other.onTextChange("Tea")
        evaluation.value = evaluation(tasks = listOf(task), answers = mapOf("task" to choice(other = "Tea")))

        // then
        assertThat(card.rows.map { it::class }).containsExactly(OptionRow::class, OptionInputRow::class).inOrder()
        assertThat(other.title).isEqualTo(StringResource(Strings.questionnaire_other))
        assertThat(other.placeholder).isEqualTo(StringResource(Strings.questionnaire_answer_placeholder))
        assertThat(answers).containsExactly(choice(other = ""), choice(other = "Tea")).inOrder()
        assertThat(other.isSelected.value).isTrue()
        assertThat(other.text.value).isEqualTo("Tea")
    }

    @Test
    fun `Other carries the label the questionnaire gives it`() {
        // given
        val task = choiceTask(
            GroveTaskKindFixtures.createChoice(options = listOf(optionA), hasOtherOption = true, otherOptionLabel = text("Something else")),
        )

        // when
        val other = map(task).rows.last() as OptionInputRow

        // then
        assertThat(other.title).isEqualTo(StringResource("Something else"))
    }

    @Test
    fun `a horizontal choice shows its options side by side`() {
        // given
        val task = choiceTask(
            GroveTaskKindFixtures.createChoice(
                options = listOf(optionA, optionB),
                orientation = GroveTaskKind.Choice.Orientation.Horizontal,
            ),
        )

        // when
        val rows = map(task).rows

        // then
        assertThat((rows.single() as OptionStripRow).options.map { it.title })
            .containsExactly(StringResource("A"), StringResource("B"))
            .inOrder()
    }

    @Test
    fun `a drop-down shows the picked options and picks from its menu`() {
        // given
        val task = choiceTask(
            GroveTaskKindFixtures.createChoice(
                options = listOf(optionA, optionB),
                allowsMultipleSelection = true,
                presentation = GroveTaskKind.Choice.Presentation.DropDown,
            ),
        )
        val card = map(task, evaluation = MutableStateFlow(evaluation(tasks = listOf(task), answers = mapOf("task" to choice("a", "b")))))
        val menu = card.rows.single() as MenuRow

        // when
        menu.items.value.first().onClick()

        // then
        assertThat(menu.value.value).isEqualTo(StringResource("A, B"))
        assertThat(menu.placeholder).isEqualTo(StringResource(Strings.questionnaire_select_placeholder))
        assertThat(menu.items.value.map { it.isSelected }).containsExactly(true, true)
        assertThat(answers).containsExactly(choice("b"))
    }

    @Test
    fun `an autocomplete narrows its options to those matching the search`() {
        // given
        val task = choiceTask(
            GroveTaskKindFixtures.createChoice(
                options = listOf(option(id = "apple", title = "Apple"), option(id = "pear", title = "Pear")),
                presentation = GroveTaskKind.Choice.Presentation.Autocomplete,
            ),
        )
        val rows = map(task).rows
        val search = rows.first() as SearchFieldRow
        val options = rows.last() as OptionListRow

        // when
        search.onQueryChange(" ap")

        // then
        assertThat(search.query.value).isEqualTo(" ap")
        assertThat(options.options.value.map { it.title }).containsExactly(StringResource("Apple"))
    }

    @Test
    fun `an autocomplete shows every option before a search`() {
        // given
        val task = choiceTask(
            GroveTaskKindFixtures.createChoice(
                options = listOf(option(id = "apple", title = "Apple"), option(id = "pear", title = "Pear")),
                presentation = GroveTaskKind.Choice.Presentation.Autocomplete,
            ),
        )

        // when
        val options = map(task).rows.last() as OptionListRow

        // then
        assertThat(options.options.value.map { it.title })
            .containsExactly(StringResource("Apple"), StringResource("Pear"))
            .inOrder()
    }

    @Test
    fun `an autocomplete says so when no option matches the search`() {
        // given
        val task = choiceTask(
            GroveTaskKindFixtures.createChoice(
                options = listOf(option(id = "apple", title = "Apple")),
                presentation = GroveTaskKind.Choice.Presentation.Autocomplete,
            ),
        )
        val rows = map(task).rows
        val options = rows.last() as OptionListRow

        // when
        (rows.first() as SearchFieldRow).onQueryChange(" kiwi ")

        // then
        assertThat(options.options.value).isEmpty()
        assertThat(options.emptyText.value).isEqualTo(StringResource(Strings.questionnaire_search_no_results, "kiwi"))
    }

    @Test
    fun `picking a matching autocomplete option answers with it`() {
        // given
        val task = choiceTask(
            GroveTaskKindFixtures.createChoice(
                options = listOf(option(id = "apple", title = "Apple"), option(id = "pear", title = "Pear")),
                presentation = GroveTaskKind.Choice.Presentation.Autocomplete,
            ),
        )
        val rows = map(task).rows
        (rows.first() as SearchFieldRow).onQueryChange("pe")

        // when
        (rows.last() as OptionListRow).options.value.single().onClick()

        // then
        assertThat(answers).containsExactly(choice("pear"))
    }

    @Test
    fun `an app-defined kind draws the rows of its question, which answers through the card`() {
        // given
        val questionKind = FakeQuestionKind()
        val task = GroveQuestionnaireTaskFixtures.create(
            id = "height",
            title = text("Height"),
            kind = GroveTaskKindFixtures.createCustom(kind = questionKind, config = "height"),
        )
        val answered = evaluation(tasks = listOf(task), answers = mapOf("height" to GroveAnswerValueFixtures.createCustom(value = 64)))

        // when
        val card = map(task, evaluation = MutableStateFlow(answered))
        val question = questionKind.questions.single()
        question.onAnswer(70)
        question.onAnswer(null)

        // then
        assertThat(card.rows).isEmpty()
        assertThat(question.id).isEqualTo("height")
        assertThat(question.title).isEqualTo(StringResource("Height"))
        assertThat(question.config).isEqualTo("height")
        assertThat(question.answer.value).isEqualTo(64)
        assertThat(answers).containsExactly(GroveAnswerValueFixtures.createCustom(value = 70), null).inOrder()
    }

    private fun map(
        task: GroveQuestionnaireTask,
        evaluation: MutableStateFlow<GroveQuestionnaireEvaluation> = MutableStateFlow(evaluation(tasks = listOf(task))),
        continueAttempted: MutableStateFlow<Boolean> = MutableStateFlow(false),
    ): QuestionCard = mapper.map(
        QuestionnaireCardInputFixtures.create(
            task = task,
            evaluation = evaluation,
            continueAttempted = continueAttempted,
            entry = entry,
            onAnswer = { answers += it },
            onEntry = { entry.value = it },
        ),
    )

    private fun evaluation(
        tasks: List<GroveQuestionnaireTask>,
        answers: Map<String, GroveAnswerValue> = emptyMap(),
        validations: Map<String, GroveAnswerValidation> = emptyMap(),
    ): GroveQuestionnaireEvaluation = GroveQuestionnaireEvaluationFixtures.create(
        questionnaire = GroveQuestionnaireFixtures.create(sections = listOf(GroveQuestionnaireSectionFixtures.create(tasks = tasks))),
        answers = GroveQuestionnaireAnswersFixtures.create(values = answers),
        validations = validations,
    )

    private fun choiceTask(kind: GroveTaskKind.Choice) = GroveQuestionnaireTaskFixtures.create(title = text("Pick"), kind = kind)

    private fun choice(
        vararg selected: String,
        other: String? = null,
    ) = GroveAnswerValueFixtures.createChoice(selected = selected.toSet(), other = other)

    private fun option(
        id: String,
        title: String,
        subtitle: String = "",
    ) = GroveChoiceOptionFixtures.create(id = id, title = text(title), subtitle = text(subtitle))

    private fun text(
        base: String,
        vararg translations: Pair<String, String>,
    ): GroveLocalizedText = GroveLocalizedTextFixtures.create(base = base, translations = translations.toMap())
}
