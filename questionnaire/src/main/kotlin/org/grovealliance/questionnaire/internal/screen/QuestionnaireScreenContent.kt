//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//
package org.grovealliance.questionnaire.internal.screen

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.grovealliance.ui.ActionSink
import org.grovealliance.ui.ActionSource
import org.grovealliance.ui.AnimatedContent
import org.grovealliance.ui.AsyncTextButton
import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.GroveErrorLayout
import org.grovealliance.ui.GroveScaffold
import org.grovealliance.ui.GroveScaffoldState
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.ThemePreviews

/**
 * The questionnaire screen, showing its current [state]; [actionSink] takes what the screen asks of it.
 */
internal data class QuestionnaireScreenContent(
    val scaffoldState: GroveScaffoldState,
    val state: StateFlow<QuestionnaireScreenState>,
    val actionSink: ActionSink<QuestionnaireAction>,
) : ComposableContent {

    @Composable
    override fun Content(modifier: Modifier) {
        val state by state.collectAsStateWithLifecycle()
        GroveScaffold(state = scaffoldState) {
            state.layout.AnimatedContent(modifier = modifier.fillMaxSize())
        }
    }
}

private class QuestionnaireScreenContentPreviewProvider : PreviewParameterProvider<QuestionnaireScreenContent> {
    private val base = QuestionnaireScreenContent(
        scaffoldState = GroveScaffoldState(),
        state = MutableStateFlow(QuestionnaireScreenState.Loading),
        actionSink = ActionSource<QuestionnaireAction> {}.sink(),
    )
    override val values = sequenceOf(
        base,
        base.copy(
            state = MutableStateFlow(
                QuestionnaireScreenState.Error(
                    layout = GroveErrorLayout(
                        title = StringResource("Questionnaire Unavailable"),
                        message = StringResource("This questionnaire can't be shown."),
                        primaryButton = AsyncTextButton(title = StringResource("Close"), action = {}),
                    ),
                ),
            ),
        ),
    )
}

@ThemePreviews
@Composable
private fun Preview(
    @PreviewParameter(QuestionnaireScreenContentPreviewProvider::class) content: QuestionnaireScreenContent,
) {
    GroveTheme { content.Content() }
}
