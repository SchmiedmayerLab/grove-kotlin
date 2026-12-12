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
import kotlinx.coroutines.test.runTest
import org.grovealliance.core.foundation.FakeLocaleProvider
import org.grovealliance.questionnaire.internal.fhir.FhirMapperFixtures
import org.grovealliance.questionnaire.internal.model.GroveAnswerValue
import org.grovealliance.questionnaire.internal.model.GroveAnswerValueFixtures
import org.grovealliance.questionnaire.internal.model.GroveLanguageResolverImpl
import org.grovealliance.questionnaire.internal.model.GroveLocalizedText
import org.grovealliance.questionnaire.internal.model.GroveLocalizedTextFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaire
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireAnswersFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireEvaluation
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireEvaluationFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireMetadataFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireSectionFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireTask
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireTaskFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireTaskGroupFixtures
import org.grovealliance.questionnaire.internal.model.GroveTaskKindFixtures
import org.grovealliance.resources.Plurals
import org.grovealliance.resources.Strings
import org.grovealliance.ui.ActionSource
import org.grovealliance.ui.DatePickerDialog
import org.grovealliance.ui.GroveAlertDialog
import org.grovealliance.ui.GroveSection
import org.grovealliance.ui.GroveSectionList
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.consumeAll
import org.grovealliance.ui.groveAppBar
import org.grovealliance.ui.questionnaire.InputFieldRow
import org.grovealliance.ui.questionnaire.OptionRow
import org.grovealliance.ui.questionnaire.PickerRow
import org.grovealliance.ui.questionnaire.QuestionCard
import org.grovealliance.ui.questionnaire.QuestionnaireExitDialog
import org.grovealliance.ui.questionnaire.QuestionnairePageLayout
import org.junit.Test

class QuestionnairePageMapperTest {
    private val localeProvider = FakeLocaleProvider()
    private val languages = GroveLanguageResolverImpl(localeProvider = localeProvider)
    private val formatter = QuestionnaireValueFormatterImpl(localeProvider = localeProvider)
    private val mapper = QuestionnairePageMapperImpl(
        cards = QuestionnaireCardMapperImpl(
            issues = QuestionnaireIssueMapperImpl(formatter = formatter, languages = languages),
            entries = QuestionnaireEntryRowMapperImpl(formatter = formatter, timeProvider = FhirMapperFixtures.createTimeProvider()),
            languages = languages,
        ),
        languages = languages,
    )
    private val actions = mutableListOf<QuestionnaireAction>()
    private val calls = mutableListOf<String>()
    private val yes = GroveAnswerValueFixtures.createYesNo(value = true)
    private val first = task(id = "first")
    private val second = task(id = "second")

    @Test
    fun `shows one card per task shown now, and changes the list only when a task appears or disappears`() {
        // given
        val hidden = GroveQuestionnaireTaskFixtures.create(id = "hidden", isHidden = true)
        val section = section(first, second, hidden)
        val evaluation = MutableStateFlow(evaluation(listOf(section), enabled = setOf("first", "hidden")))
        val layout = map(section, evaluation).layout.page
        val before = layout.sections.value
        val firstCard = layout.cardOf("first")

        // when
        evaluation.value = evaluation(listOf(section), answers = mapOf("first" to yes), enabled = setOf("first", "hidden"))
        val afterAnswer = layout.sections.value
        evaluation.value = evaluation(listOf(section), answers = mapOf("first" to yes), enabled = setOf("first", "second", "hidden"))

        // then
        assertThat(before.sections.map { it.key }).containsExactly("first")
        assertThat(afterAnswer).isSameInstanceAs(before)
        assertThat(layout.sections.value.sections.map { it.key }).containsExactly("first", "second").inOrder()
        assertThat(layout.cardOf("first")).isSameInstanceAs(firstCard)
    }

    @Test
    fun `the section title captions the page and a nested group captions its first card`() {
        // given
        val group = GroveQuestionnaireTaskGroupFixtures.create(id = "habits", title = text("Habits"))
        val section = GroveQuestionnaireSectionFixtures.create(
            title = text("Sleep"),
            tasks = listOf(task(id = "a", group = group), task(id = "b", group = group), task(id = "c")),
        )

        // when
        val sections = map(section).layout.page.sections.value.sections

        // then
        assertThat(sections.map { it.title }).containsExactly(StringResource("Sleep"), null, null).inOrder()
        assertThat(sections.map { it.subtitle }).containsExactly(StringResource("Habits"), null, null).inOrder()
    }

    @Test
    fun `a group starting a later card captions it as title`() {
        // given
        val group = GroveQuestionnaireTaskGroupFixtures.create(id = "habits", title = text("Habits"))
        val section = section(task(id = "a"), task(id = "b", group = group))

        // when
        val sections = map(section).layout.page.sections.value.sections

        // then
        assertThat(sections.map { it.title }).containsExactly(null, StringResource("Habits")).inOrder()
    }

    @Test
    fun `the app bar is titled by the sole group's, else the section's short title, else the questionnaire's title`() {
        // given
        val group = GroveQuestionnaireTaskGroupFixtures.create(id = "g", shortTitle = text("Group"))
        val other = GroveQuestionnaireTaskGroupFixtures.create(id = "other", shortTitle = text("Other"))
        val sections = listOf(
            GroveQuestionnaireSectionFixtures.create(shortTitle = text("Section"), tasks = listOf(task(id = "a", group = group))),
            GroveQuestionnaireSectionFixtures.create(
                shortTitle = text("Section"),
                tasks = listOf(task(id = "a", group = group), task(id = "b", group = other)),
            ),
            GroveQuestionnaireSectionFixtures.create(tasks = listOf(task(id = "a"))),
        )

        // when
        val titles = sections.map { map(it).appBar.value.title }

        // then
        assertThat(titles).containsExactly(
            groveAppBar { title("Group") }.title,
            groveAppBar { title("Section") }.title,
            groveAppBar { title("Survey") }.title,
        ).inOrder()
    }

    @Test
    fun `every page has a close action and only later pages go back`() {
        // when
        val firstPage = map(section(first)).appBar.value
        val laterPage = map(section(first), pageIndex = 1).appBar.value

        // then
        assertThat(firstPage.navigation).isNull()
        assertThat(firstPage.actions.orEmpty()).hasSize(1)
        assertThat(laterPage.navigation).isNotNull()
        assertThat(laterPage.actions.orEmpty()).hasSize(1)
        assertThat(map(section(first), pageIndex = 1).layout.pageIndex).isEqualTo(1)
    }

    @Test
    fun `while submitting the app bar offers neither close nor back`() {
        // given
        val submitting = MutableStateFlow(false)
        val appBar = map(section(first), pageIndex = 1, isSubmitting = submitting).appBar

        // when
        submitting.value = true

        // then
        assertThat(appBar.value.navigation).isNull()
        assertThat(appBar.value.actions.orEmpty()).isEmpty()
    }

    @Test
    fun `the primary action continues while a later page shows something, else submits, and waits while submitting`() {
        // given
        val later = section(task(id = "later"), id = "later")
        val current = section(first)
        val evaluation = MutableStateFlow(evaluation(listOf(current, later)))
        val submitting = MutableStateFlow(false)
        val button = (map(current, evaluation, isSubmitting = submitting).layout.page.primaryAction as QuestionnairePrimaryAction).button
        val titles = mutableListOf(button.value.title)

        // when
        evaluation.value = evaluation(listOf(current, later), enabled = setOf("first"))
        titles += button.value.title
        submitting.value = true

        // then
        assertThat(titles).containsExactly(StringResource(Strings.questionnaire_continue), StringResource(Strings.questionnaire_submit))
            .inOrder()
        assertThat(button.value.title).isEqualTo(StringResource(Strings.questionnaire_submitting))
        assertThat(button.value.enabled).isFalse()
    }

    @Test
    fun `cards report answers and dialogs, the primary action continues and system back goes back`() {
        // given
        val date = GroveQuestionnaireTaskFixtures.create(id = "date", title = text("When?"), kind = GroveTaskKindFixtures.createDateTime())
        val section = section(first, date)
        val page = map(section)
        val layout = page.layout.page

        // when
        (layout.cardOf("first").rows.first() as OptionRow).onClick()
        (layout.cardOf("date").rows.single() as PickerRow).onClick()
        runTest { (layout.primaryAction as QuestionnairePrimaryAction).button.value.action() }
        page.layout.onBack()

        // then
        assertThat(actions.filterNot { it is QuestionnaireAction.ShowDialog }).containsExactly(
            QuestionnaireAction.Answered(taskId = "first", value = yes),
            QuestionnaireAction.Continue,
            QuestionnaireAction.Back,
        ).inOrder()
        assertThat(actions.filterIsInstance<QuestionnaireAction.ShowDialog>().single().dialog)
            .isInstanceOf(DatePickerDialog::class.java)
    }

    @Test
    fun `a card shows what was typed on it and reports what is typed`() {
        // given
        val name = GroveQuestionnaireTaskFixtures.create(id = "name", title = text("Name?"), kind = GroveTaskKindFixtures.createFreeText())
        val section = section(name)
        val entries = MutableStateFlow(mapOf("name" to QuestionnaireEntry.Empty.copy(text = "Ad")))
        val field = map(section, entries = entries).layout.page.cardOf("name").rows.single() as InputFieldRow

        // when
        val shown = field.value.value
        field.onValueChange("Ada")
        entries.value = mapOf("name" to QuestionnaireEntry.Empty.copy(text = "Ada"))

        // then
        assertThat(shown).isEqualTo("Ad")
        assertThat(actions.first()).isEqualTo(
            QuestionnaireAction.EntryChanged(
                taskId = "name",
                entry = QuestionnaireEntry.Empty.copy(text = "Ada"),
            ),
        )
        assertThat(field.value.value).isEqualTo("Ada")
    }

    @Test
    fun `scrolling brings a card to the top, with its caption when it has one`() {
        // given
        val section = GroveQuestionnaireSectionFixtures.create(title = text("Sleep"), tasks = listOf(first, second))
        val page = map(section)
        val events = page.layout.page.sections.value.events

        // when
        val scrolled = listOf("first", "second", "unknown").map { taskId ->
            page.scrollTo(taskId)
            events?.consumeAll()
        }

        // then
        assertThat(scrolled).containsExactly(
            listOf(GroveSectionList.Event.ScrollTo(key = "first-title")),
            listOf(GroveSectionList.Event.ScrollTo(key = "second-second")),
            emptyList<GroveSectionList.Event>(),
        ).inOrder()
    }

    @Test
    fun `the progress line follows the answers`() {
        // given
        val section = section(first, second)
        val evaluation = MutableStateFlow(evaluation(listOf(section)))
        val progress = map(section, evaluation).layout.progress.fraction

        // when
        val before = progress.value
        evaluation.value = evaluation(listOf(section), answers = mapOf("first" to yes))

        // then
        assertThat(before).isEqualTo(0f)
        assertThat(progress.value).isEqualTo(0.5f)
    }

    @Test
    fun `with every question answered the dialog offers to submit, discard or keep answering`() {
        // given
        val dialog = mapExitDialog(answered = setOf("first", "second"))

        // when
        listOfNotNull(dialog.primaryButton, dialog.secondaryButton).forEach { it.action() }

        // then
        assertThat(dialog.title).isEqualTo(StringResource(Strings.questionnaire_exit_answered_all))
        assertThat(dialog.message).isEqualTo(StringResource(Strings.questionnaire_exit_submit_prompt))
        assertThat(dialog.primaryButton?.title).isEqualTo(StringResource(Strings.questionnaire_exit_submit))
        assertThat(dialog.secondaryButton.title).isEqualTo(StringResource(Strings.questionnaire_exit_discard))
        assertThat(dialog.secondaryButton.style).isEqualTo(GroveAlertDialog.Button.Style.Destructive)
        assertThat(dialog.description).isEqualTo(StringResource(Strings.questionnaire_exit_keep_answering))
        assertThat(calls).containsExactly("submit", "discard").inOrder()
    }

    @Test
    fun `with optional questions skipped and nothing blocking from here on the dialog offers to submit`() {
        // given
        val dialog = mapExitDialog(answered = setOf("first"), required = emptySet())

        // when
        listOfNotNull(dialog.primaryButton, dialog.secondaryButton).forEach { it.action() }

        // then
        assertThat(dialog.title).isEqualTo(StringResource(Strings.questionnaire_exit_answered_all))
        assertThat(dialog.primaryButton?.title).isEqualTo(StringResource(Strings.questionnaire_exit_submit))
        assertThat(dialog.secondaryButton.title).isEqualTo(StringResource(Strings.questionnaire_exit_discard))
        assertThat(calls).containsExactly("submit", "discard").inOrder()
    }

    @Test
    fun `a required question left on an earlier page does not hold back submitting from a later one`() {
        // when
        val dialog = mapExitDialog(answered = setOf("second"), required = setOf("first", "second"), from = "later")

        // then
        assertThat(dialog.primaryButton?.title).isEqualTo(StringResource(Strings.questionnaire_exit_submit))
    }

    @Test
    fun `with questions left the dialog states how many are answered and offers to discard or keep answering`() {
        // given
        val dialog = mapExitDialog(answered = setOf("first"))

        // when
        listOfNotNull(dialog.primaryButton, dialog.secondaryButton).forEach { it.action() }

        // then
        assertThat(dialog.title).isEqualTo(StringResource(Strings.questionnaire_exit_unsaved_title))
        assertThat(dialog.message).isEqualTo(StringResource.quantity(Plurals.questionnaire_exit_answered_some, 2, 1, 2))
        assertThat(dialog.primaryButton).isNull()
        assertThat(dialog.secondaryButton.title).isEqualTo(StringResource(Strings.questionnaire_exit_discard))
        assertThat(calls).containsExactly("discard")
    }

    private fun map(
        section: GroveQuestionnaire.Section,
        evaluation: MutableStateFlow<GroveQuestionnaireEvaluation> = MutableStateFlow(evaluation(listOf(section))),
        pageIndex: Int = 0,
        isSubmitting: MutableStateFlow<Boolean> = MutableStateFlow(false),
        entries: MutableStateFlow<Map<String, QuestionnaireEntry>> = MutableStateFlow(emptyMap()),
    ): QuestionnairePage = mapper.map(
        QuestionnairePageInputFixtures.create(
            section = section,
            pageIndex = pageIndex,
            evaluation = evaluation,
            isSubmitting = isSubmitting,
            entries = entries,
            actionSink = ActionSource<QuestionnaireAction> { actions += it }.sink(),
        ),
    )

    private fun evaluation(
        sections: List<GroveQuestionnaire.Section>,
        answers: Map<String, GroveAnswerValue> = emptyMap(),
        enabled: Set<String>? = null,
    ): GroveQuestionnaireEvaluation {
        val questionnaire = GroveQuestionnaireFixtures.create(
            metadata = GroveQuestionnaireMetadataFixtures.create(title = text("Survey")),
            sections = sections,
        )
        return GroveQuestionnaireEvaluationFixtures.create(
            questionnaire = questionnaire,
            answers = GroveQuestionnaireAnswersFixtures.create(values = answers),
            enabledTaskIds = enabled ?: questionnaire.tasks.map { it.id }.toSet(),
        )
    }

    private fun section(
        vararg tasks: GroveQuestionnaireTask,
        id: String = "section",
    ) = GroveQuestionnaireSectionFixtures.create(id = id, tasks = tasks.toList())

    private fun task(
        id: String,
        group: GroveQuestionnaireTask.Group? = null,
    ) = GroveQuestionnaireTaskFixtures.create(id = id, title = text(id), groupPath = listOfNotNull(group))

    private fun text(base: String): GroveLocalizedText = GroveLocalizedTextFixtures.create(base = base)

    private fun QuestionnairePageLayout.cardOf(taskId: String): QuestionCard =
        (sections.value.sections.single { it.key == taskId }.elements.single() as GroveSection.Element.Content).content as QuestionCard

    private fun mapExitDialog(
        answered: Set<String>,
        required: Set<String> = setOf("first", "second"),
        from: String = "earlier",
    ): QuestionnaireExitDialog {
        val evaluation = exitEvaluation(answered, required)
        return mapper.mapExitDialog(
            evaluation = evaluation,
            section = evaluation.questionnaire.sections.single { it.id == from },
            onSubmit = { calls += "submit" },
            onDiscard = { calls += "discard" },
        )
    }

    private fun exitEvaluation(
        answered: Set<String>,
        required: Set<String>,
    ): GroveQuestionnaireEvaluation = GroveQuestionnaireEvaluationFixtures.create(
        questionnaire = GroveQuestionnaireFixtures.create(
            sections = listOf(
                GroveQuestionnaireSectionFixtures.create(
                    id = "earlier",
                    tasks = listOf(GroveQuestionnaireTaskFixtures.create(id = "first", isOptional = "first" !in required)),
                ),
                GroveQuestionnaireSectionFixtures.create(
                    id = "later",
                    tasks = listOf(GroveQuestionnaireTaskFixtures.create(id = "second", isOptional = "second" !in required)),
                ),
            ),
        ),
        answers = GroveQuestionnaireAnswersFixtures.create(values = answered.associateWith { yes }),
    )
}
