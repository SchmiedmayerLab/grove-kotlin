//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.screen

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.SavedStateHandle
import com.google.common.truth.Truth.assertThat
import dev.ohs.fhir.model.r4.Questionnaire
import dev.ohs.fhir.model.r4.QuestionnaireResponse
import dev.ohs.fhir.model.r4.terminologies.PublicationStatus
import dev.ohs.fhir.model.r4.terminologies.QuestionnaireItemOperator
import dev.ohs.fhir.model.r4.terminologies.QuestionnaireItemType
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.grovealliance.core.foundation.FakeLocaleProvider
import org.grovealliance.questionnaire.FakeQuestionnaireConfigSource
import org.grovealliance.questionnaire.QuestionnaireConfigFixtures
import org.grovealliance.questionnaire.fixtures.ExtensionFixtures
import org.grovealliance.questionnaire.fixtures.FhirBooleanFixtures
import org.grovealliance.questionnaire.fixtures.QuestionnaireFixtures
import org.grovealliance.questionnaire.fixtures.QuestionnaireItemEnableWhenFixtures
import org.grovealliance.questionnaire.fixtures.QuestionnaireItemFixtures
import org.grovealliance.questionnaire.internal.fhir.FhirMapperFixtures
import org.grovealliance.questionnaire.internal.fhir.FhirNodeMapper
import org.grovealliance.questionnaire.internal.fhir.FhirResponseAnswerMapper
import org.grovealliance.questionnaire.internal.fhir.FhirUrls
import org.grovealliance.questionnaire.internal.model.GroveAnswerComparator
import org.grovealliance.questionnaire.internal.model.GroveAnswerValidator
import org.grovealliance.questionnaire.internal.model.GroveLanguageResolverImpl
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireEvaluatorImpl
import org.grovealliance.questionnaire.internal.model.GroveValidationIssue
import org.grovealliance.questionnaire.internal.model.GroveValidationIssueFixtures
import org.grovealliance.questionnaire.internal.validation.QuestionnaireValidatorImpl
import org.grovealliance.resources.Plurals
import org.grovealliance.resources.Strings
import org.grovealliance.testing.concurrency.MainDispatcherRule
import org.grovealliance.ui.DialogComposableContent
import org.grovealliance.ui.GroveSection
import org.grovealliance.ui.GroveSectionList
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.consumeAll
import org.grovealliance.ui.getDialog
import org.grovealliance.ui.questionnaire.InputFieldRow
import org.grovealliance.ui.questionnaire.OptionRow
import org.grovealliance.ui.questionnaire.QuestionCard
import org.grovealliance.ui.questionnaire.QuestionnaireExitDialog
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class QuestionnaireViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher = dispatcher)

    private val submitted = mutableListOf<QuestionnaireResponse>()
    private val questionnaire = twoPageQuestionnaire()
    private val configSource = FakeQuestionnaireConfigSource()
    private val viewModel by lazy { viewModel() }

    @Test
    fun `shows the first page with content once the questionnaire is prepared`() = runTest(dispatcher) {
        // when
        configure()

        // then
        assertThat(shownTaskIds()).containsExactly("smokes", "sleeps").inOrder()
        assertThat(answering().pageIndex).isEqualTo(0)
    }

    @Test
    fun `a questionnaire that can't be prepared offers to leave`() = runTest(dispatcher) {
        // given
        configure(questionnaire = QuestionnaireFixtures.create(status = PublicationStatus.Retired))
        val error = viewModel.screen.state.value as QuestionnaireScreenState.Error

        // when
        error.layout.primaryButton.action()

        // then
        assertThat(error.layout.title).isEqualTo(StringResource(Strings.questionnaire_unavailable_title))
        assertThat(viewModel.events.consumeAll()).containsExactly(QuestionnaireEvent.Dismissed)
    }

    @Test
    fun `a questionnaire without a page with content says it is empty`() = runTest(dispatcher) {
        // given
        val hidden = QuestionnaireItemFixtures.create(
            linkId = "calculated",
            extensions = listOf(ExtensionFixtures.create(url = FhirUrls.HIDDEN, value = FhirBooleanFixtures.create())),
        )

        // when
        configure(questionnaire = QuestionnaireFixtures.create(items = listOf(hidden)))

        // then
        val error = viewModel.screen.state.value as QuestionnaireScreenState.Error
        assertThat(error.layout.title).isEqualTo(StringResource(Strings.questionnaire_empty))
    }

    @Test
    fun `an answer is evaluated at once`() = runTest(dispatcher) {
        // given
        configure()

        // when
        pick(taskId = "smokes", yes = true)

        // then
        assertThat(shownTaskIds()).containsExactly("smokes", "daily", "sleeps").inOrder()
        assertThat(isPicked(taskId = "smokes", yes = true)).isTrue()
    }

    @Test
    fun `a first pick reveals the follow-up question it brings up`() = runTest(dispatcher) {
        // given
        configure()

        // when
        pick(taskId = "smokes", yes = true)

        // then
        assertThat(scrollEvents()).containsExactly(reveal(taskId = "daily"))
    }

    @Test
    fun `a first pick passes over answered questions and texts to read`() = runTest(dispatcher) {
        // given
        configure(
            questionnaire = pageOf(
                question(linkId = "first"),
                QuestionnaireItemFixtures.create(linkId = "note", type = QuestionnaireItemType.Display, text = "note"),
                question(linkId = "second"),
                question(linkId = "third"),
            ),
        )
        pick(taskId = "second", yes = true)
        scrollEvents()

        // when
        pick(taskId = "first", yes = true)

        // then
        assertThat(scrollEvents()).containsExactly(reveal(taskId = "third"))
    }

    @Test
    fun `answering the last open question below does not scroll`() = runTest(dispatcher) {
        // given
        configure()

        // when
        pick(taskId = "sleeps", yes = true)

        // then
        assertThat(scrollEvents()).isEmpty()
    }

    @Test
    fun `changing or taking back an answer does not scroll`() = runTest(dispatcher) {
        // given
        configure()
        pick(taskId = "smokes", yes = true)
        scrollEvents()

        // when
        pick(taskId = "smokes", yes = false)
        pick(taskId = "smokes", yes = false)

        // then
        assertThat(isPicked(taskId = "smokes", yes = false)).isFalse()
        assertThat(scrollEvents()).isEmpty()
    }

    @Test
    fun `a typed answer reveals the next question only once typing is finished`() = runTest(dispatcher) {
        // given
        configure(questionnaire = pageOf(typed(linkId = "weight"), question(linkId = "happy")))
        val field = card(taskId = "weight").rows.single() as InputFieldRow

        // when
        field.onValueChange("7")
        field.onValueChange("70")
        val whileTyping = scrollEvents()
        field.onDone()
        val finished = scrollEvents()
        field.onValueChange("71")
        field.onDone()

        // then
        assertThat(whileTyping).isEmpty()
        assertThat(finished).containsExactly(reveal(taskId = "happy"))
        assertThat(scrollEvents()).isEmpty()
    }

    @Test
    fun `finishing typing without an accepted answer does not scroll`() = runTest(dispatcher) {
        // given
        configure(questionnaire = pageOf(typed(linkId = "weight"), question(linkId = "happy")))
        val field = card(taskId = "weight").rows.single() as InputFieldRow

        // when
        field.onValueChange("-")
        field.onDone()

        // then
        assertThat(scrollEvents()).isEmpty()
    }

    @Test
    fun `a field offers the next one while a typed question follows`() = runTest(dispatcher) {
        // when
        configure(
            questionnaire = pageOf(
                typed(linkId = "systolic"),
                question(linkId = "smokes"),
                typed(linkId = "diastolic"),
                question(linkId = "happy"),
            ),
        )

        // then
        val fields = listOf("systolic", "diastolic").map { card(taskId = it).rows.single() as InputFieldRow }
        assertThat(fields.map { it.hasNextField.value }).containsExactly(true, false).inOrder()
    }

    @Test
    fun `continuing past an unanswered required question stays, announces it and scrolls to it`() = runTest(dispatcher) {
        // given
        configure()

        // when
        tapPrimaryAction()
        advanceTimeBy(BLOCKING_SCROLL_DELAY_MILLIS + 1)

        // then
        assertThat(answering().pageIndex).isEqualTo(0)
        assertThat(answering().announcements.consumeAll()).containsExactly(
            StringResource.quantity(Plurals.questionnaire_questions_need_answer, 1, 1),
        )
        assertThat(scrollEvents()).containsExactly(GroveSectionList.Event.ScrollTo(key = "smokes-smokes"))
    }

    @Test
    fun `every failed attempt to continue is announced, also when nothing changed`() = runTest(dispatcher) {
        // given
        configure()
        tapPrimaryAction()
        val first = answering().announcements.consumeAll()

        // when
        tapPrimaryAction()

        // then
        assertThat(answering().announcements.consumeAll()).isEqualTo(first)
        assertThat(first).hasSize(1)
    }

    @Test
    fun `continuing moves on to the next page, and back returns with the answers kept`() = runTest(dispatcher) {
        // given
        configure()
        pick(taskId = "smokes", yes = false)

        // when
        tapPrimaryAction()
        val next = shownTaskIds()
        val nextIndex = answering().pageIndex
        answering().onBack()

        // then
        assertThat(next).containsExactly("happy")
        assertThat(nextIndex).isEqualTo(1)
        assertThat(answering().pageIndex).isEqualTo(0)
        assertThat(shownTaskIds()).containsExactly("smokes", "sleeps").inOrder()
        assertThat(isPicked(taskId = "smokes", yes = false)).isTrue()
        assertThat(viewModel.events.consumeAll()).isEmpty()
    }

    @Test
    fun `what was typed on a card is kept for the page and cleared on another one`() = runTest(dispatcher) {
        // given
        configure()
        pick(taskId = "smokes", yes = false)
        val issue = GroveValidationIssueFixtures.createUnexpectedFormat(format = GroveValidationIssue.Format.Number)

        // when
        viewModel.screen.actionSink.push(
            QuestionnaireAction.EntryChanged(
                taskId = "sleeps",
                entry = QuestionnaireEntry.Empty.copy(issue = issue),
            ),
        )
        val typed = card(taskId = "sleeps").message.text.value
        tapPrimaryAction()
        answering().onBack()

        // then
        assertThat(typed).isEqualTo(StringResource(Strings.questionnaire_format_number))
        assertThat(card(taskId = "sleeps").message.text.value).isNull()
    }

    @Test
    fun `a dialog a card asks for shows over the screen`() = runTest(dispatcher) {
        // given
        configure()

        // when
        viewModel.screen.actionSink.push(QuestionnaireAction.ShowDialog(dialog = EmptyDialog))

        // then
        assertThat(viewModel.screen.scaffoldState.getDialog()).isSameInstanceAs(EmptyDialog)
    }

    @Test
    fun `leaving without entered answers dismisses at once`() = runTest(dispatcher) {
        // given
        configure()

        // when
        answering().onBack()

        // then
        assertThat(viewModel.screen.scaffoldState.getDialog()).isNull()
        assertThat(viewModel.events.consumeAll()).containsExactly(QuestionnaireEvent.Dismissed)
    }

    @Test
    fun `leaving with entered answers asks first, and discarding them dismisses`() = runTest(dispatcher) {
        // given
        configure()
        pick(taskId = "sleeps", yes = true)

        // when
        answering().onBack()
        val dialog = exitDialog()
        val beforeDiscard = viewModel.events.consumeAll()
        dialog.secondaryButton.action()

        // then
        assertThat(dialog.title).isEqualTo(StringResource(Strings.questionnaire_exit_unsaved_title))
        assertThat(dialog.primaryButton).isNull()
        assertThat(dialog.secondaryButton.title).isEqualTo(StringResource(Strings.questionnaire_exit_discard))
        assertThat(beforeDiscard).isEmpty()
        assertThat(viewModel.events.consumeAll()).containsExactly(QuestionnaireEvent.Dismissed)
        assertThat(submitted).isEmpty()
    }

    @Test
    fun `leaving once nothing blocks offers to submit the answers`() = runTest(dispatcher) {
        // given
        configure()
        pick(taskId = "smokes", yes = false)

        // when
        answering().onBack()
        val dialog = exitDialog()
        dialog.primaryButton?.action()

        // then
        assertThat(dialog.title).isEqualTo(StringResource(Strings.questionnaire_exit_answered_all))
        assertThat(dialog.primaryButton?.title).isEqualTo(StringResource(Strings.questionnaire_exit_submit))
        assertThat(submitted).hasSize(1)
        assertThat(viewModel.events.consumeAll()).containsExactly(QuestionnaireEvent.Dismissed)
    }

    @Test
    fun `continuing on the last page submits the response and leaves`() = runTest(dispatcher) {
        // given
        configure()
        pick(taskId = "smokes", yes = true)
        pick(taskId = "daily", yes = true)
        tapPrimaryAction()
        pick(taskId = "happy", yes = true)

        // when
        tapPrimaryAction()

        // then
        val response = submitted.single()
        assertThat(response.questionnaire?.value).isEqualTo("https://example.org/questionnaire|1.0.0")
        assertThat(response.item.flatMap(::answeredLinkIds)).containsExactly("smokes", "daily", "happy").inOrder()
        assertThat(viewModel.events.consumeAll()).containsExactly(QuestionnaireEvent.Dismissed)
    }

    @Test
    fun `while submitting the questionnaire is locked`() = runTest(dispatcher) {
        // given
        val handover = CompletableDeferred<Result<Unit>>()
        configure(onSubmit = { handover.await() })
        pick(taskId = "smokes", yes = false)
        tapPrimaryAction()

        // when
        tapPrimaryAction()
        pick(taskId = "happy", yes = true)
        answering().onBack()
        val button = primaryButton()
        val locked = listOf(answering().pageIndex, isPicked(taskId = "happy", yes = true), viewModel.events.consumeAll())
        handover.complete(Result.success(Unit))
        runCurrent()

        // then
        assertThat(button.title).isEqualTo(StringResource(Strings.questionnaire_submitting))
        assertThat(button.enabled).isFalse()
        assertThat(locked).containsExactly(1, false, emptyList<QuestionnaireEvent>()).inOrder()
        assertThat(viewModel.screen.scaffoldState.getDialog()).isNull()
        assertThat(viewModel.events.consumeAll()).containsExactly(QuestionnaireEvent.Dismissed)
    }

    @Test
    fun `a failed submission keeps the answers and shows a toast`() = runTest(dispatcher) {
        // given
        configure(onSubmit = { Result.failure(IllegalStateException("offline")) })
        pick(taskId = "smokes", yes = false)
        tapPrimaryAction()
        pick(taskId = "happy", yes = true)

        // when
        tapPrimaryAction()

        // then
        assertThat(viewModel.screen.scaffoldState.widgets.value.toast?.message)
            .isEqualTo(StringResource(Strings.questionnaire_submit_failed))
        assertThat(isPicked(taskId = "happy", yes = true)).isTrue()
        assertThat(primaryButton().title).isEqualTo(StringResource(Strings.questionnaire_submit))
        assertThat(primaryButton().enabled).isTrue()
        assertThat(viewModel.events.consumeAll()).isEmpty()
    }

    @Test
    fun `loads the questionnaire named in the saved state`() = runTest(dispatcher) {
        // when
        configure()

        // then
        assertThat(configSource.requestedIds).containsExactly(QUESTIONNAIRE_ID)
    }

    @Test
    fun `a questionnaire that can't be loaded offers to try again or leave`() = runTest(dispatcher) {
        // given
        configSource.setResult(result = Result.failure(IllegalStateException("missing")))
        val error = viewModel.screen.state.value as QuestionnaireScreenState.Error

        // when
        error.layout.secondaryButton?.action?.invoke()

        // then
        assertThat(error.layout.message).isEqualTo(StringResource(Strings.questionnaire_load_failed_message))
        assertThat(viewModel.events.consumeAll()).containsExactly(QuestionnaireEvent.Dismissed)
    }

    @Test
    fun `trying again loads the questionnaire once more`() = runTest(dispatcher) {
        // given
        configSource.setResult(result = Result.failure(IllegalStateException("missing")))
        val error = viewModel.screen.state.value as QuestionnaireScreenState.Error
        configSource.setResult(
            result = Result.success(QuestionnaireConfigFixtures.create(questionnaire = questionnaire)),
        )

        // when
        error.layout.primaryButton.action()

        // then
        assertThat(configSource.requestedIds).containsExactly(QUESTIONNAIRE_ID, QUESTIONNAIRE_ID)
        assertThat(shownTaskIds()).containsExactly("smokes", "sleeps").inOrder()
    }

    private fun viewModel(): QuestionnaireViewModel {
        val localeProvider = FakeLocaleProvider()
        val languages = GroveLanguageResolverImpl(localeProvider = localeProvider)
        val formatter = QuestionnaireValueFormatterImpl(localeProvider = localeProvider)
        val mapper = FhirMapperFixtures.createQuestionnaireMapper()
        val evaluator = GroveQuestionnaireEvaluatorImpl(comparator = GroveAnswerComparator(), validator = GroveAnswerValidator())
        return QuestionnaireViewModel(
            savedStateHandle = SavedStateHandle(mapOf(QuestionnaireViewModel.KEY_QUESTIONNAIRE_ID to QUESTIONNAIRE_ID)),
            sessions = QuestionnaireSessionFactoryImpl(
                configSource = configSource,
                mapper = mapper,
                expressionEvaluators = FhirMapperFixtures.createExpressionEvaluatorFactory(),
                evaluator = evaluator,
                defaultDispatcher = dispatcher,
            ),
            evaluator = evaluator,
            pageMapper = QuestionnairePageMapperImpl(
                cards = QuestionnaireCardMapperImpl(
                    issues = QuestionnaireIssueMapperImpl(formatter = formatter, languages = languages),
                    entries = QuestionnaireEntryRowMapperImpl(
                        formatter = formatter,
                        timeProvider = FhirMapperFixtures.createTimeProvider(),
                    ),
                    languages = languages,
                ),
                languages = languages,
            ),
            submitter = QuestionnaireResponseSubmitterImpl(
                mapper = mapper,
                validator = QuestionnaireValidatorImpl(
                    mapper = mapper,
                    expressionEvaluators = FhirMapperFixtures.createExpressionEvaluatorFactory(),
                    evaluator = evaluator,
                    answers = FhirResponseAnswerMapper(nodes = FhirNodeMapper(), results = FhirMapperFixtures.createResultMapper()),
                ),
                writerContext = null,
            ),
            ioDispatcher = dispatcher,
        )
    }

    /**
     * Two pages: "habits" asks whether the participant smokes (required), daily only when they do, and
     * whether they sleep well; "mood" asks whether they are happy.
     */
    private fun twoPageQuestionnaire(): Questionnaire = QuestionnaireFixtures.create(
        items = listOf(
            group(
                linkId = "habits",
                items = listOf(
                    question(linkId = "smokes", required = true),
                    QuestionnaireItemFixtures.create(
                        linkId = "daily",
                        text = "daily",
                        enableWhen = listOf(
                            QuestionnaireItemEnableWhenFixtures.create(
                                question = "smokes",
                                operator = QuestionnaireItemOperator.EqualTo,
                                answer = FhirBooleanFixtures.create(value = true),
                            ),
                        ),
                    ),
                    question(linkId = "sleeps"),
                ),
            ),
            group(linkId = "mood", items = listOf(question(linkId = "happy"))),
        ),
    )

    private fun group(
        linkId: String,
        items: List<Questionnaire.Item>,
    ) = QuestionnaireItemFixtures.create(linkId = linkId, type = QuestionnaireItemType.Group, items = items)

    private fun question(
        linkId: String,
        required: Boolean = false,
    ) = QuestionnaireItemFixtures.create(linkId = linkId, text = linkId, required = required)

    private fun typed(linkId: String) = QuestionnaireItemFixtures.create(
        linkId = linkId,
        type = QuestionnaireItemType.Decimal,
        text = linkId,
    )

    private fun pageOf(vararg items: Questionnaire.Item): Questionnaire =
        QuestionnaireFixtures.create(items = listOf(group(linkId = "page", items = items.toList())))

    private fun reveal(taskId: String) = GroveSectionList.Event.RevealSection(
        key = taskId,
        delay = 300.milliseconds,
    )

    private fun configure(
        questionnaire: Questionnaire = this.questionnaire,
        onSubmit: suspend (QuestionnaireResponse) -> Result<Unit> = { submitted += it; Result.success(Unit) },
    ) {
        configSource.setResult(
            result = Result.success(QuestionnaireConfigFixtures.create(questionnaire = questionnaire, onSubmit = onSubmit)),
        )
        viewModel.screen
    }

    private fun answering(): QuestionnaireAnsweringLayout = (viewModel.screen.state.value as QuestionnaireScreenState.Content).layout

    private fun shownTaskIds(): List<String> = answering().page.sections.value.sections.map { it.key }

    private fun card(taskId: String): QuestionCard {
        val section = answering().page.sections.value.sections.single { it.key == taskId }
        return (section.elements.single() as GroveSection.Element.Content).content as QuestionCard
    }

    private fun option(
        taskId: String,
        yes: Boolean,
    ): OptionRow = card(taskId = taskId).rows[if (yes) 0 else 1] as OptionRow

    private fun pick(
        taskId: String,
        yes: Boolean,
    ) = option(taskId = taskId, yes = yes).onClick()

    private fun isPicked(
        taskId: String,
        yes: Boolean,
    ): Boolean = option(taskId = taskId, yes = yes).isSelected.value

    private fun primaryButton() = (answering().page.primaryAction as QuestionnairePrimaryAction).button.value

    private suspend fun tapPrimaryAction() = primaryButton().action()

    private fun TestScope.scrollEvents(): List<GroveSectionList.Event> {
        runCurrent()
        return answering().page.sections.value.events?.consumeAll().orEmpty()
    }

    private fun exitDialog(): QuestionnaireExitDialog = viewModel.screen.scaffoldState.getDialog() as QuestionnaireExitDialog

    private fun answeredLinkIds(item: QuestionnaireResponse.Item): List<String> =
        listOfNotNull(item.linkId.value.takeIf { item.answer.isNotEmpty() }) +
            item.item.flatMap(::answeredLinkIds) +
            item.answer.flatMap { answer -> answer.item.flatMap(::answeredLinkIds) }

    private companion object {
        const val QUESTIONNAIRE_ID = "habits"
        const val BLOCKING_SCROLL_DELAY_MILLIS = 350L
    }

    private object EmptyDialog : DialogComposableContent {
        @Composable
        override fun Content(modifier: Modifier) = Unit
    }
}
