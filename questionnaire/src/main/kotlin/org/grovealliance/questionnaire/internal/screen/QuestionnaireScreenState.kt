//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//
package org.grovealliance.questionnaire.internal.screen

import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.GroveErrorLayout
import org.grovealliance.ui.LoadingLayout

/**
 * The preparing, failed or answering state of the questionnaire screen.
 */
internal sealed interface QuestionnaireScreenState {

    /**
     * The content shown for this state.
     */
    val layout: ComposableContent

    /**
     * The questionnaire is being prepared.
     */
    data object Loading : QuestionnaireScreenState {
        override val layout = LoadingLayout()
    }

    /**
     * The questionnaire can't be shown or has nothing to answer; [layout] offers to leave it.
     */
    data class Error(override val layout: GroveErrorLayout) : QuestionnaireScreenState

    /**
     * The questionnaire is being answered; [layout] shows the current page.
     */
    data class Content(override val layout: QuestionnaireAnsweringLayout) : QuestionnaireScreenState
}
