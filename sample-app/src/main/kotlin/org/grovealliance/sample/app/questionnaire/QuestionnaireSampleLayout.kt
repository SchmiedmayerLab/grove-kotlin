//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.sample.app.questionnaire

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.grovealliance.questionnaire.QuestionnaireScreen
import org.grovealliance.ui.ComposableContent

data class QuestionnaireSampleLayout(
    val questionnaireId: String,
    val onDismiss: () -> Unit,
) : ComposableContent {

    @Composable
    override fun Content(modifier: Modifier) {
        QuestionnaireScreen(
            questionnaireId = questionnaireId,
            onDismiss = onDismiss,
            modifier = modifier,
        )
    }
}
