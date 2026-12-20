//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.screen

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.grovealliance.questionnaire.internal.model.GroveAnswerValue
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireEvaluation
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireTask
import org.grovealliance.ui.DialogComposableContent

/**
 * What a question card is made from.
 *
 * @param entry what was typed or picked on the card, `null` before anything was
 * @param hasNextField whether a typed question follows on the page
 * @param onAnswer called with the new answer, `null` when it is taken back
 * @param onEntry called with what is now typed or picked on the card
 * @param onTypingFinished called when typing is finished from the keyboard
 * @param showDialog shows a dialog over the screen
 */
internal data class QuestionnaireCardInput(
    val task: GroveQuestionnaireTask,
    val evaluation: StateFlow<GroveQuestionnaireEvaluation>,
    val continueAttempted: StateFlow<Boolean>,
    val entry: StateFlow<QuestionnaireEntry?>,
    val hasNextField: StateFlow<Boolean>,
    val scope: CoroutineScope,
    val onAnswer: (GroveAnswerValue?) -> Unit,
    val onEntry: (QuestionnaireEntry) -> Unit,
    val onTypingFinished: () -> Unit,
    val showDialog: (DialogComposableContent) -> Unit,
) {

    /**
     * The current answer to [task], or `null` while it has none.
     */
    fun answer(): GroveAnswerValue? = evaluation.value.answers.value(task.id)

    /**
     * [transform] of the answer to [task], following it as it changes.
     */
    fun <T> answered(transform: (GroveAnswerValue?) -> T): StateFlow<T> = evaluation
        .map { transform(it.answers.value(task.id)) }
        .stateIn(scope, SharingStarted.Eagerly, transform(answer()))

    /**
     * [transform] of what is typed or picked on the card, [initial] before anything was, following it
     * as it changes.
     */
    fun <T> entered(
        initial: QuestionnaireEntry,
        transform: (QuestionnaireEntry) -> T,
    ): StateFlow<T> = entry
        .map { transform(it ?: initial) }
        .stateIn(scope, SharingStarted.Eagerly, transform(entry.value ?: initial))
}
