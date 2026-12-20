//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.ui.questionnaire

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.grovealliance.ui.AsyncTextButton
import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.GroveSectionList
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.groveSectionList
import org.grovealliance.ui.theme.Colors
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.ThemePreviews

/**
 * One page of a questionnaire: its [sections] scrolling above the [primaryAction].
 */
data class QuestionnairePageLayout(
    val sections: StateFlow<GroveSectionList>,
    val primaryAction: ComposableContent,
) : ComposableContent {

    @Composable
    override fun Content(modifier: Modifier) {
        val sections by sections.collectAsStateWithLifecycle()

        Column(
            modifier = modifier
                .fillMaxSize()
                .imePadding(),
        ) {
            sections.Content(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Colors.background),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = -Spacings.large)
                        .fillMaxWidth()
                        .height(Spacings.large)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Colors.background.copy(alpha = 0f),
                                    Colors.background,
                                ),
                            ),
                        ),
                )
                primaryAction.Content(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = Spacings.medium,
                            end = Spacings.medium,
                            bottom = Spacings.medium,
                        ),
                )
            }
        }
    }
}

private class QuestionnairePageLayoutPreviewProvider : PreviewParameterProvider<QuestionnairePageLayout> {
    private val base = QuestionnairePageLayout(
        sections = MutableStateFlow(
            groveSectionList {
                section(key = "introduction") {
                    content(
                        key = "introduction",
                        content = QuestionCard(
                            header = null,
                            rows = listOf(
                                InstructionRow(text = StringResource("The following questions ask about your sleep.")),
                            ),
                            footer = null,
                            message = QuestionMessage(text = MutableStateFlow(null)),
                            isBlocking = MutableStateFlow(false),
                        ),
                    )
                }
                section(key = "bedtime") {
                    content(
                        key = "bedtime",
                        content = QuestionCard(
                            header = QuestionHeader(
                                position = MutableStateFlow(null),
                                title = StringResource("What time do you usually go to bed?"),
                                subtitle = null,
                                selectionHint = null,
                            ),
                            rows = listOf(
                                PickerRow(
                                    label = StringResource("Time"),
                                    value = MutableStateFlow(StringResource("22:30")),
                                    placeholder = StringResource("Choose a time"),
                                    onClick = {},
                                ),
                            ),
                            footer = null,
                            message = QuestionMessage(text = MutableStateFlow(null)),
                            isBlocking = MutableStateFlow(false),
                        ),
                    )
                }
                section(key = "sleep") {
                    content(
                        key = "sleep",
                        content = QuestionCard(
                            header = QuestionHeader(
                                position = MutableStateFlow(null),
                                title = StringResource("How long does it take you to fall asleep?"),
                                subtitle = null,
                                selectionHint = null,
                            ),
                            rows = listOf(
                                InputFieldRow(
                                    value = MutableStateFlow(""),
                                    placeholder = StringResource("Enter a number"),
                                    suffix = InputFieldRow.Suffix.Label(StringResource("min")),
                                    keyboardType = KeyboardType.Decimal,
                                    hasNextField = MutableStateFlow(false),
                                    onValueChange = {},
                                    onDone = {},
                                ),
                            ),
                            footer = null,
                            message = QuestionMessage(
                                text = MutableStateFlow(StringResource("Answer this question to continue")),
                            ),
                            isBlocking = MutableStateFlow(true),
                        ),
                    )
                }
            },
        ),
        primaryAction = AsyncTextButton(
            title = StringResource("Continue"),
            action = {},
        ),
    )

    override val values = sequenceOf(
        base,
        base.copy(
            primaryAction = AsyncTextButton(
                title = StringResource("Submit"),
                action = {},
            ),
        ),
    )
}

@ThemePreviews
@Composable
private fun Preview(
    @PreviewParameter(QuestionnairePageLayoutPreviewProvider::class) content: QuestionnairePageLayout,
) {
    GroveTheme { content.Content() }
}
