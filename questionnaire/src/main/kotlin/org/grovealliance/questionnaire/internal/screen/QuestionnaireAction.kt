//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//
package org.grovealliance.questionnaire.internal.screen

import org.grovealliance.questionnaire.internal.model.GroveAnswerValue
import org.grovealliance.ui.DialogComposableContent

/**
 * What the user or the screen asks the questionnaire screen to do.
 */
internal sealed interface QuestionnaireAction {

    /**
     * Loads the questionnaire again after loading it failed.
     */
    data object Retry : QuestionnaireAction

    /**
     * Answers the task with [taskId] with [value], or takes its answer back when `null`.
     */
    data class Answered(
        val taskId: String,
        val value: GroveAnswerValue?,
    ) : QuestionnaireAction

    /**
     * Replaces what was typed or picked on the card of the task with [taskId].
     */
    data class EntryChanged(
        val taskId: String,
        val entry: QuestionnaireEntry,
    ) : QuestionnaireAction

    /**
     * Finishes typing the answer to the task with [taskId] from the keyboard.
     */
    data class TypingFinished(val taskId: String) : QuestionnaireAction

    /**
     * Shows [dialog] over the screen.
     */
    data class ShowDialog(val dialog: DialogComposableContent) : QuestionnaireAction

    /**
     * Moves on from the current page, or submits on the last one.
     */
    data object Continue : QuestionnaireAction

    /**
     * Returns to the previous page.
     */
    data object Back : QuestionnaireAction

    /**
     * Leaves the questionnaire.
     */
    data object Close : QuestionnaireAction
}
