//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.grovealliance.core.viewmodel.groveViewModel
import org.grovealliance.questionnaire.internal.screen.QuestionnaireEvent
import org.grovealliance.questionnaire.internal.screen.QuestionnaireViewModel
import org.grovealliance.ui.ConsumeEvents

/**
 * Shows the questionnaire named [questionnaireId] page by page, with the configuration the
 * [QuestionnaireConfigSource] supplies for it, and hands its completed response to the
 * configuration's submit handler. [onDismiss] is called once the questionnaire is left.
 */
@Composable
fun QuestionnaireScreen(
    questionnaireId: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = groveViewModel<QuestionnaireViewModel>(key = "questionnaire:$questionnaireId") {
        putString(QuestionnaireViewModel.KEY_QUESTIONNAIRE_ID, questionnaireId)
    }

    ConsumeEvents(eventFlow = viewModel.events) { event ->
        when (event) {
            QuestionnaireEvent.Dismissed -> onDismiss()
        }
    }

    viewModel.screen.Content(modifier = modifier)
}
