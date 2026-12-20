//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

/**
 * The state of [questionnaire] for one set of answers.
 *
 * @param answers the answers given, calculated values included
 * @param settledTaskIds the tasks whose enablement no further answer can change
 * @param validations the answers of asked tasks that are not accepted, by task id
 */
@Suppress("detekt:TooManyFunctions")
internal data class GroveQuestionnaireEvaluation(
    val questionnaire: GroveQuestionnaire,
    val answers: GroveQuestionnaireAnswers,
    val enabledTaskIds: Set<String>,
    val settledTaskIds: Set<String>,
    val validations: Map<String, GroveAnswerValidation>,
    val expressionFailures: List<ExpressionFailure>,
) {

    /**
     * Whether [task] is asked: its conditions and those of its groups hold.
     */
    fun isEnabled(task: GroveQuestionnaireTask): Boolean = task.id in enabledTaskIds

    /**
     * Whether no answer still to come can change whether [task] is asked.
     */
    fun isSettled(task: GroveQuestionnaireTask): Boolean = task.id in settledTaskIds

    /**
     * Whether the answer to [task] is accepted; [GroveAnswerValidation.Valid] when unasked or unanswered.
     */
    fun validation(
        task: GroveQuestionnaireTask,
    ): GroveAnswerValidation = validations[task.id] ?: GroveAnswerValidation.Valid

    /**
     * Whether [task] has an answer; instructional tasks never need one and always count as answered.
     */
    fun hasAnswer(
        task: GroveQuestionnaireTask,
    ): Boolean = task.kind is GroveTaskKind.Instructional || answers.value(task.id) != null

    /**
     * Whether [task] is shown, required and still unanswered.
     */
    fun isMissingAnswer(
        task: GroveQuestionnaireTask,
    ): Boolean = !task.isOptional && !task.isHidden && isEnabled(task) && !hasAnswer(task)

    /**
     * Whether [task] puts anything on screen.
     */
    fun renders(task: GroveQuestionnaireTask): Boolean {
        if (task.isHidden || !isEnabled(task)) return false
        val kind = task.kind as? GroveTaskKind.Instructional ?: return true
        return listOf(kind.text, task.title, task.subtitle, task.footer).any { !it.isEmpty } || task.media != null
    }

    /**
     * Whether [section] puts anything on screen.
     */
    fun rendersContent(section: GroveQuestionnaire.Section): Boolean = section.tasks.any(::renders)

    /**
     * Whether [task] is shown with a missing or unaccepted answer.
     */
    fun isBlocking(task: GroveQuestionnaireTask): Boolean =
        isMissingAnswer(task) || (!task.isHidden && isEnabled(task) && validation(task) != GroveAnswerValidation.Valid)

    /**
     * The tasks of [section] that keep it from being complete, in order.
     */
    fun blockingTasks(
        section: GroveQuestionnaire.Section,
    ): List<GroveQuestionnaireTask> = section.tasks.filter(::isBlocking)

    /**
     * The first question of [section] after the task with [taskId] that is shown and still waits for
     * the participant's answer, or `null` when none does.
     */
    fun nextUnansweredTask(
        section: GroveQuestionnaire.Section,
        taskId: String,
    ): GroveQuestionnaireTask? = section.tasks
        .dropWhile { it.id != taskId }
        .drop(1)
        .firstOrNull { renders(it) && !hasAnswer(it) && !it.isReadOnly && it.calculatedExpression == null }

    /**
     * Whether nothing in [section] keeps the participant from moving on.
     */
    fun isComplete(section: GroveQuestionnaire.Section): Boolean = blockingTasks(section).isEmpty()

    /**
     * The first section that puts anything on screen, or `null` when none does.
     */
    fun firstRenderedSection(): GroveQuestionnaire.Section? = questionnaire.sections.firstOrNull(::rendersContent)

    /**
     * The next section after [section] that puts anything on screen, or `null` when none does.
     */
    fun nextRenderedSection(section: GroveQuestionnaire.Section): GroveQuestionnaire.Section? = questionnaire.sections
        .dropWhile { it.id != section.id }
        .drop(1)
        .firstOrNull(::rendersContent)

    /**
     * Whether nothing blocks on [section] or any section still to be shown after it.
     */
    fun isCompleteFromHere(section: GroveQuestionnaire.Section): Boolean =
        generateSequence(section, ::nextRenderedSection).all(::isComplete)

    /**
     * How many of the questions asked now are answered, and how many there are.
     */
    fun answeredQuestions(): QuestionCount {
        val questions = questionnaire.tasks.filter(::isQuestion)
        return QuestionCount(answered = questions.count(::hasAnswer), total = questions.size)
    }

    /**
     * Where each question asked now sits among all of them, counted over the whole questionnaire.
     */
    fun questionPositions(): Map<String, Position> {
        val questions = questionnaire.tasks.filter(::isQuestion)
        return questions.withIndex().associate { (index, task) -> task.id to Position(number = index + 1, total = questions.size) }
    }

    /**
     * How far through the questionnaire the participant is on [section], counting questions and page
     * turns as steps.
     */
    fun progress(section: GroveQuestionnaire.Section): Progress {
        val index = questionnaire.sections.indexOfFirst { it.id == section.id }
        if (index < 0) return Progress(completed = 0, remaining = 1)
        val passed = questionnaire.sections.take(index)
        val ahead = questionnaire.sections.drop(index + 1)
        val asked = questionnaire.sections.drop(index).flatMap { it.tasks }.filter(::mayBeAsked)
        val answered = asked.count { isQuestion(it) && hasAnswer(it) && validation(it) == GroveAnswerValidation.Valid }
        return Progress(
            completed = passed.sumOf { page -> (if (rendersContent(page)) 1 else 0) + page.tasks.count(::isQuestion) } + answered,
            remaining = ahead.count(::mayRenderContent) + asked.size - answered,
        )
    }

    /**
     * The answers of the tasks asked now, without instructional tasks.
     */
    fun submittedAnswers(): GroveQuestionnaireAnswers = GroveQuestionnaireAnswers(
        values = questionnaire.tasks
            .filter { isEnabled(it) && it.kind !is GroveTaskKind.Instructional }
            .mapNotNull { task -> answers.value(task.id)?.let { task.id to it } }
            .toMap(),
    )

    private fun isQuestion(task: GroveQuestionnaireTask): Boolean = !task.isHidden && isEnabled(task) && task.asks

    private fun mayBeAsked(task: GroveQuestionnaireTask): Boolean = !task.isHidden && task.asks && (isEnabled(task) || !isSettled(task))

    private fun mayRenderContent(section: GroveQuestionnaire.Section): Boolean =
        section.tasks.any { !it.isHidden && (renders(it) || !isSettled(it)) }

    private val GroveQuestionnaireTask.asks: Boolean
        get() = kind !is GroveTaskKind.Instructional

    /**
     * An expression on the task with [taskId], or on the questionnaire when `null`, that failed.
     */
    data class ExpressionFailure(
        val taskId: String?,
        val expression: String,
        val reason: String,
    )

    /**
     * How many questions are [answered] of the [total] asked.
     */
    data class QuestionCount(
        val answered: Int,
        val total: Int,
    )

    /**
     * A question's [number] among the [total] asked.
     */
    data class Position(
        val number: Int,
        val total: Int,
    )

    /**
     * The steps [completed] and the steps [remaining].
     */
    data class Progress(
        val completed: Int,
        val remaining: Int,
    ) {

        /**
         * The share of steps completed; 1 when there are none.
         */
        val fraction: Double
            get() = if (completed + remaining == 0) 1.0 else completed.toDouble() / (completed + remaining)
    }
}
