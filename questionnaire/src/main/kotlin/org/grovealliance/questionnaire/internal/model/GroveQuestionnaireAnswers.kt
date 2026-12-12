//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

/**
 * The answers given to a questionnaire, by task id; never holds empty values.
 */
internal data class GroveQuestionnaireAnswers(val values: Map<String, GroveAnswerValue>) {

    /**
     * The answer to the task with [taskId], or `null` when it has none.
     */
    fun value(taskId: String): GroveAnswerValue? = values[taskId]

    /**
     * These answers with [value] for the task with [taskId]; an empty [value] removes its answer.
     */
    fun withAnswer(
        taskId: String,
        value: GroveAnswerValue,
    ): GroveQuestionnaireAnswers = if (value.isEmpty) withoutAnswer(taskId) else GroveQuestionnaireAnswers(values + (taskId to value))

    /**
     * These answers without one for the task with [taskId].
     */
    fun withoutAnswer(taskId: String): GroveQuestionnaireAnswers = GroveQuestionnaireAnswers(values - taskId)

    /**
     * Whether any answer differs from what [initial] seeded, so closing would lose something entered.
     */
    fun hasEnteredAnswers(
        initial: GroveQuestionnaireAnswers,
    ): Boolean = values.any { (taskId, value) -> initial.value(taskId) != value }

    companion object {
        val Empty = GroveQuestionnaireAnswers(values = emptyMap())

        /**
         * The answers [questionnaire] starts with: the initial value of every task that has one.
         */
        fun initial(
            questionnaire: GroveQuestionnaire,
        ): GroveQuestionnaireAnswers = questionnaire.tasks.fold(Empty) { answers, task ->
            task.initialValue?.let { answers.withAnswer(task.id, it) } ?: answers
        }
    }
}
