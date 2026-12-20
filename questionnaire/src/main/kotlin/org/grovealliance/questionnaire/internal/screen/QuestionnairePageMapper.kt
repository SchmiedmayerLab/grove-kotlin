//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.screen

import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.grovealliance.questionnaire.internal.model.GroveLanguageResolver
import org.grovealliance.questionnaire.internal.model.GroveLocalizedText
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaire
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireEvaluation
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireTask
import org.grovealliance.resources.Plurals
import org.grovealliance.resources.Strings
import org.grovealliance.ui.AsyncTextButton
import org.grovealliance.ui.EventSink
import org.grovealliance.ui.EventSourceFlow
import org.grovealliance.ui.GroveAlertDialog
import org.grovealliance.ui.GroveAppBar
import org.grovealliance.ui.GroveIconButton
import org.grovealliance.ui.GroveSectionList
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.groveAppBar
import org.grovealliance.ui.groveSectionList
import org.grovealliance.ui.questionnaire.QuestionCard
import org.grovealliance.ui.questionnaire.QuestionnaireExitDialog
import org.grovealliance.ui.questionnaire.QuestionnairePageLayout
import org.grovealliance.ui.questionnaire.QuestionnaireProgressLine
import kotlin.time.Duration.Companion.milliseconds

/**
 * Maps a questionnaire section to the page showing it.
 */
internal interface QuestionnairePageMapper {

    /**
     * The page of the section of [input], following the answers as they change.
     */
    fun map(input: QuestionnairePageInput): QuestionnairePage

    /**
     * The dialog asking whether to leave [section] with entered answers; it offers to submit only when
     * nothing blocks on this or a later section.
     */
    fun mapExitDialog(
        evaluation: GroveQuestionnaireEvaluation,
        section: GroveQuestionnaire.Section,
        onSubmit: () -> Unit,
        onDiscard: () -> Unit,
    ): QuestionnaireExitDialog
}

/**
 * Default [QuestionnairePageMapper]. Each task's card is built once, so answering does not rebuild
 * the page.
 */
internal class QuestionnairePageMapperImpl(
    private val cards: QuestionnaireCardMapper,
    private val languages: GroveLanguageResolver,
) : QuestionnairePageMapper {

    override fun map(input: QuestionnairePageInput): QuestionnairePage {
        val language = languages.renderingLanguage(input.evaluation.value.questionnaire)
        val listEvents = EventSink<GroveSectionList.Event>()
        val built = mutableMapOf<String, QuestionCard>()
        fun card(task: GroveQuestionnaireTask): QuestionCard = built.getOrPut(task.id) {
            cards.map(
                QuestionnaireCardInput(
                    task = task,
                    evaluation = input.evaluation,
                    continueAttempted = input.continueAttempted,
                    entry = input.entries
                        .map { it[task.id] }
                        .stateIn(input.scope, SharingStarted.Eagerly, input.entries.value[task.id]),
                    hasNextField = input.follow { hasNextField(input, it, task) },
                    scope = input.scope,
                    onAnswer = { input.actionSink.push(QuestionnaireAction.Answered(taskId = task.id, value = it)) },
                    onEntry = { input.actionSink.push(QuestionnaireAction.EntryChanged(taskId = task.id, entry = it)) },
                    onTypingFinished = { input.actionSink.push(QuestionnaireAction.TypingFinished(taskId = task.id)) },
                    showDialog = { input.actionSink.push(QuestionnaireAction.ShowDialog(dialog = it)) },
                ),
            )
        }
        fun sectionsOf(tasks: List<GroveQuestionnaireTask>): GroveSectionList =
            sectionList(
                input = input,
                tasks = tasks,
                language = language,
                card = ::card,
                events = listEvents.source(),
            )
        val sections = input.evaluation
            .map { shownTasks(input, it) }
            .distinctUntilChanged()
            .map(::sectionsOf)
            .stateIn(input.scope, SharingStarted.Eagerly, sectionsOf(shownTasks(input, input.evaluation.value)))

        return QuestionnairePage(
            layout = QuestionnaireAnsweringLayout(
                progress = QuestionnaireProgressLine(
                    fraction = input.follow { it.progress(input.section).fraction.toFloat() },
                ),
                page = QuestionnairePageLayout(
                    sections = sections,
                    primaryAction = QuestionnairePrimaryAction(button = primaryButton(input)),
                ),
                pageIndex = input.pageIndex,
                announcements = input.announcements,
                onBack = { input.actionSink.push(QuestionnaireAction.Back) },
            ),
            appBar = combine(
                input.evaluation.map { pageTitle(input, it, language) }.distinctUntilChanged(),
                input.isSubmitting,
            ) { title, submitting -> appBar(input, title, submitting) }.stateIn(
                input.scope,
                SharingStarted.Eagerly,
                appBar(input, pageTitle(input, input.evaluation.value, language), input.isSubmitting.value),
            ),
            scrollTo = { taskId -> scrollKey(sections.value, taskId)?.let { listEvents.push(GroveSectionList.Event.ScrollTo(key = it)) } },
            reveal = { taskId -> listEvents.push(GroveSectionList.Event.RevealSection(key = taskId, delay = REVEAL_DELAY)) },
        )
    }

    override fun mapExitDialog(
        evaluation: GroveQuestionnaireEvaluation,
        section: GroveQuestionnaire.Section,
        onSubmit: () -> Unit,
        onDiscard: () -> Unit,
    ): QuestionnaireExitDialog {
        val count = evaluation.answeredQuestions()
        val discard = GroveAlertDialog.Button(
            title = StringResource(Strings.questionnaire_exit_discard),
            style = GroveAlertDialog.Button.Style.Destructive,
            action = onDiscard,
        )
        return if (evaluation.isCompleteFromHere(section)) {
            QuestionnaireExitDialog(
                title = StringResource(Strings.questionnaire_exit_answered_all),
                message = StringResource(Strings.questionnaire_exit_submit_prompt),
                description = StringResource(Strings.questionnaire_exit_keep_answering),
                primaryButton = GroveAlertDialog.Button(title = StringResource(Strings.questionnaire_exit_submit), action = onSubmit),
                secondaryButton = discard,
            )
        } else {
            QuestionnaireExitDialog(
                title = StringResource(Strings.questionnaire_exit_unsaved_title),
                message = StringResource.quantity(Plurals.questionnaire_exit_answered_some, count.total, count.answered, count.total),
                description = StringResource(Strings.questionnaire_exit_keep_answering),
                primaryButton = null,
                secondaryButton = discard,
            )
        }
    }

    private fun scrollKey(
        sections: GroveSectionList,
        taskId: String,
    ): String? = sections.sections.firstOrNull { it.key == taskId }?.let { section ->
        if (section.title != null || section.subtitle != null) "$taskId-title" else "$taskId-$taskId"
    }

    private fun shownTasks(
        input: QuestionnairePageInput,
        evaluation: GroveQuestionnaireEvaluation,
    ): List<GroveQuestionnaireTask> = input.section.tasks.filter(evaluation::renders)

    private fun hasNextField(
        input: QuestionnairePageInput,
        evaluation: GroveQuestionnaireEvaluation,
        task: GroveQuestionnaireTask,
    ): Boolean = shownTasks(input, evaluation)
        .dropWhile { it.id != task.id }
        .drop(1)
        .any { it.kind.isTyped }

    private fun sectionList(
        input: QuestionnairePageInput,
        tasks: List<GroveQuestionnaireTask>,
        language: String?,
        card: (GroveQuestionnaireTask) -> QuestionCard,
        events: EventSourceFlow<GroveSectionList.Event>,
    ): GroveSectionList = groveSectionList {
        events(events)
        val pageCaption = text(input.section.title, language)
        tasks.forEachIndexed { index, task ->
            val group = task.groupPath.lastOrNull()
            val groupCaption = group
                ?.takeIf { it.id != tasks.getOrNull(index - 1)?.groupPath?.lastOrNull()?.id }
                ?.let { text(it.title, language) }
            val captions = listOfNotNull(pageCaption.takeIf { index == 0 }, groupCaption)
            section(key = task.id) {
                captions.getOrNull(0)?.let { title(it) }
                captions.getOrNull(1)?.let { subtitle(it) }
                content(key = task.id, content = card(task))
            }
        }
    }

    private fun pageTitle(
        input: QuestionnairePageInput,
        evaluation: GroveQuestionnaireEvaluation,
        language: String?,
    ): String {
        val groups = shownTasks(input, evaluation).map { it.groupPath.firstOrNull() }.distinct()
        val soleGroup = groups.singleOrNull()
        return listOfNotNull(soleGroup?.shortTitle, input.section.shortTitle, evaluation.questionnaire.metadata.title)
            .map { it.resolved(language) }
            .firstOrNull { it.isNotEmpty() }
            .orEmpty()
    }

    private fun appBar(
        input: QuestionnairePageInput,
        title: String,
        submitting: Boolean,
    ): GroveAppBar = groveAppBar {
        title(title)
        if (submitting) return@groveAppBar
        if (input.pageIndex > 0) back { input.actionSink.push(QuestionnaireAction.Back) }
        action(GroveIconButton.close { input.actionSink.push(QuestionnaireAction.Close) })
    }

    private fun primaryButton(input: QuestionnairePageInput) = combine(input.evaluation, input.isSubmitting) { evaluation, submitting ->
        button(input, evaluation, submitting)
    }.stateIn(input.scope, SharingStarted.Eagerly, button(input, input.evaluation.value, input.isSubmitting.value))

    private fun button(
        input: QuestionnairePageInput,
        evaluation: GroveQuestionnaireEvaluation,
        submitting: Boolean,
    ) = AsyncTextButton(
        title = StringResource(
            when {
                submitting -> Strings.questionnaire_submitting
                evaluation.nextRenderedSection(input.section) != null -> Strings.questionnaire_continue
                else -> Strings.questionnaire_submit
            },
        ),
        enabled = !submitting,
        action = { input.actionSink.push(QuestionnaireAction.Continue) },
    )

    private fun text(
        text: GroveLocalizedText,
        language: String?,
    ): StringResource? = text.resolved(language).takeIf { it.isNotEmpty() }?.let { StringResource(it) }

    private fun <T> QuestionnairePageInput.follow(transform: (GroveQuestionnaireEvaluation) -> T): StateFlow<T> = evaluation
        .map(transform)
        .stateIn(scope, SharingStarted.Eagerly, transform(evaluation.value))

    private companion object {
        /**
         * Leaves the answer just given on screen long enough to be seen.
         */
        val REVEAL_DELAY = 300.milliseconds
    }
}
