//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//
package org.grovealliance.questionnaire.internal.screen

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.grovealliance.core.logging.groveLogger
import org.grovealliance.questionnaire.QuestionnaireConfig
import org.grovealliance.questionnaire.internal.model.GroveAnswerValue
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaire
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireEvaluator
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireTask
import org.grovealliance.resources.Plurals
import org.grovealliance.resources.Strings
import org.grovealliance.ui.ActionSource
import org.grovealliance.ui.AsyncTextButton
import org.grovealliance.ui.EventSink
import org.grovealliance.ui.EventSourceFlow
import org.grovealliance.ui.GroveErrorLayout
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.mutableScaffoldState

/**
 * Backs the questionnaire screen: prepares the questionnaire named in [savedStateHandle], holds
 * its answering state, moves between its pages and submits it, reporting leaving as [events].
 */
internal class QuestionnaireViewModel(
    savedStateHandle: SavedStateHandle,
    private val sessions: QuestionnaireSessionFactory,
    private val evaluator: GroveQuestionnaireEvaluator,
    private val pageMapper: QuestionnairePageMapper,
    private val submitter: QuestionnaireResponseSubmitter,
    private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val logger by groveLogger()
    private val actionSink = ActionSource(::onAction).sink<QuestionnaireAction>()
    private val eventSink = EventSink<QuestionnaireEvent>()
    private val scaffoldState = mutableScaffoldState()
    private val state = MutableStateFlow<QuestionnaireScreenState>(QuestionnaireScreenState.Loading)
    private val announcementSink = EventSink<StringResource>()
    private val history = mutableListOf<GroveQuestionnaire.Section>()
    private var session: QuestionnaireSession? = null
    private var page: QuestionnairePage? = null
    private var pageScope: CoroutineScope? = null
    private var firstTypedTaskId: String? = null
    private var config: QuestionnaireConfig? = null
    private val questionnaireId: String = requireNotNull(savedStateHandle[KEY_QUESTIONNAIRE_ID]) {
        "The questionnaire screen needs the id of its questionnaire."
    }

    /**
     * Reports leaving the questionnaire.
     */
    val events: EventSourceFlow<QuestionnaireEvent> = eventSink.source()

    /**
     * The screen's content.
     */
    val screen = QuestionnaireScreenContent(
        scaffoldState = scaffoldState.asScaffoldState(),
        state = state.asStateFlow(),
        actionSink = actionSink,
    )

    init {
        load()
    }

    private fun onAction(action: QuestionnaireAction) {
        when (action) {
            QuestionnaireAction.Retry -> load()
            is QuestionnaireAction.Answered -> answer(taskId = action.taskId, value = action.value)
            is QuestionnaireAction.EntryChanged -> activeSession()?.entries?.update { it + (action.taskId to action.entry) }
            is QuestionnaireAction.TypingFinished -> finishTyping(taskId = action.taskId)
            is QuestionnaireAction.ShowDialog -> if (activeSession() != null) scaffoldState.showDialog(dialog = action.dialog)
            QuestionnaireAction.Continue -> moveOn()
            QuestionnaireAction.Back -> goBack()
            QuestionnaireAction.Close -> close()
        }
    }

    private fun load() {
        state.value = QuestionnaireScreenState.Loading
        viewModelScope.launch(ioDispatcher) {
            state.value = when (val preparation = sessions.prepare(questionnaireId = questionnaireId)) {
                is QuestionnairePreparation.Ready -> {
                    config = preparation.config
                    history += preparation.session.section
                    show(session = preparation.session)
                }
                QuestionnairePreparation.Empty -> emptyState()
                QuestionnairePreparation.Unavailable -> unavailableState()
                QuestionnairePreparation.LoadFailed -> errorState(
                    title = StringResource(Strings.questionnaire_unavailable_title),
                    message = StringResource(Strings.questionnaire_load_failed_message),
                    onRetry = { actionSink.push(QuestionnaireAction.Retry) },
                )
            }
        }
    }

    private fun show(session: QuestionnaireSession): QuestionnaireScreenState.Content {
        this.session = session
        pageScope?.cancel()
        val scope = CoroutineScope(viewModelScope.coroutineContext + SupervisorJob(viewModelScope.coroutineContext[Job]))
        pageScope = scope
        val page = pageMapper.map(
            QuestionnairePageInput(
                section = session.section,
                pageIndex = history.lastIndex,
                evaluation = session.evaluation,
                continueAttempted = session.continueAttempted,
                isSubmitting = session.isSubmitting,
                entries = session.entries,
                announcements = announcementSink.source(),
                scope = scope,
                actionSink = actionSink,
            ),
        )
        this.page = page
        scope.launch { page.appBar.collect { scaffoldState.setAppBar(appBar = it) } }
        return QuestionnaireScreenState.Content(layout = page.layout)
    }

    private fun moveOn() {
        val session = activeSession() ?: return
        session.continueAttempted.value = true
        val evaluation = session.evaluation.value
        val blocking = evaluation.blockingTasks(session.section)
        if (blocking.isNotEmpty()) {
            announcementSink.push(
                StringResource.quantity(Plurals.questionnaire_questions_need_answer, blocking.size, blocking.size),
            )
            val page = page
            pageScope?.launch {
                delay(BLOCKING_SCROLL_DELAY_MILLIS)
                page?.scrollTo?.invoke(blocking.first().id)
            }
            return
        }
        val next = evaluation.nextRenderedSection(session.section) ?: return submit(session)
        history += next
        state.value = show(session = session.showing(section = next))
    }

    private fun goBack() {
        val session = activeSession() ?: return
        if (history.size <= 1) {
            close()
            return
        }
        history.removeAt(history.lastIndex)
        state.value = show(session = session.showing(section = history.last()))
    }

    private fun close() {
        val session = session ?: return eventSink.push(QuestionnaireEvent.Dismissed)
        if (session.isSubmitting.value) return
        val evaluation = session.evaluation.value
        if (!evaluation.answers.hasEnteredAnswers(session.initialAnswers)) return eventSink.push(QuestionnaireEvent.Dismissed)
        scaffoldState.showDialog(
            pageMapper.mapExitDialog(
                evaluation = evaluation,
                section = session.section,
                onSubmit = { submit(session) },
                onDiscard = { eventSink.push(QuestionnaireEvent.Dismissed) },
            ),
        )
    }

    private fun submit(session: QuestionnaireSession) {
        val config = config ?: return
        if (session.isSubmitting.value) return
        session.isSubmitting.value = true
        viewModelScope.launch(ioDispatcher) {
            submitter.submit(evaluation = session.evaluation.value, config = config)
                .onSuccess { eventSink.push(QuestionnaireEvent.Dismissed) }
                .onFailure {
                    logger.e(it) { "Submitting the questionnaire response failed." }
                    session.isSubmitting.value = false
                    scaffoldState.showToast(message = StringResource(Strings.questionnaire_submit_failed))
                }
        }
    }

    private fun activeSession(): QuestionnaireSession? = session?.takeUnless { it.isSubmitting.value }

    private fun answer(
        taskId: String,
        value: GroveAnswerValue?,
    ) {
        val session = activeSession() ?: return
        val current = session.evaluation.value
        val answers = value?.let { current.answers.withAnswer(taskId, it) } ?: current.answers.withoutAnswer(taskId)
        val evaluation = evaluator.evaluate(current.questionnaire, session.expressions, answers)
        session.evaluation.value = evaluation
        val task = current.questionnaire.task(taskId) ?: return
        val isFirstAnswer = !current.hasAnswer(task) && evaluation.hasAnswer(task)
        if (task.kind.isTyped) {
            if (isFirstAnswer) firstTypedTaskId = taskId
            return
        }
        firstTypedTaskId = null
        if (isFirstAnswer && value != null && task.kind.isCompletedBy(value)) revealNext(session = session, task = task)
    }

    private fun finishTyping(taskId: String) {
        val session = activeSession() ?: return
        val task = session.section.tasks.firstOrNull { it.id == taskId } ?: return
        if (firstTypedTaskId != taskId) return
        firstTypedTaskId = null
        revealNext(session = session, task = task)
    }

    private fun revealNext(
        session: QuestionnaireSession,
        task: GroveQuestionnaireTask,
    ) {
        val evaluation = session.evaluation.value
        if (evaluation.isBlocking(task)) return
        evaluation.nextUnansweredTask(section = session.section, taskId = task.id)?.let { page?.reveal?.invoke(it.id) }
    }

    private fun emptyState() = errorState(
        title = StringResource(Strings.questionnaire_empty),
        message = StringResource(Strings.questionnaire_empty_message),
    )

    private fun unavailableState() = errorState(
        title = StringResource(Strings.questionnaire_unavailable_title),
        message = StringResource(Strings.questionnaire_unavailable_message),
    )

    private fun errorState(
        title: StringResource,
        message: StringResource,
        onRetry: (() -> Unit)? = null,
    ): QuestionnaireScreenState.Error {
        val close = AsyncTextButton(
            title = StringResource(Strings.questionnaire_close),
            action = { actionSink.push(QuestionnaireAction.Close) },
        )
        return QuestionnaireScreenState.Error(
            layout = GroveErrorLayout(
                title = title,
                message = message,
                primaryButton = onRetry
                    ?.let { AsyncTextButton(title = StringResource(Strings.questionnaire_retry), action = it) }
                    ?: close,
                secondaryButton = close.takeIf { onRetry != null },
            ),
        )
    }

    companion object {
        /**
         * The saved-state key of the id of the questionnaire shown.
         */
        const val KEY_QUESTIONNAIRE_ID = "questionnaireId"

        private const val BLOCKING_SCROLL_DELAY_MILLIS = 350L
    }
}
