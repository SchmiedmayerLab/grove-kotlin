//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.ui.questionnaire

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.GroveCard
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.questionnaire.internal.MarkdownText
import org.grovealliance.ui.theme.Colors
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.TextStyles
import org.grovealliance.ui.theme.ThemePreviews

/**
 * One question on its own card, tinted while [isBlocking] the page from continuing.
 *
 * @param header `null` for a card without one, such as an instruction
 */
data class QuestionCard(
    val header: QuestionHeader?,
    val rows: List<QuestionRow>,
    val footer: StringResource?,
    val message: QuestionMessage,
    val isBlocking: StateFlow<Boolean>,
) : ComposableContent {

    @Composable
    override fun Content(modifier: Modifier) {
        val blocking by isBlocking.collectAsStateWithLifecycle()
        val baseColor = Colors.surfaceContainerLowest
        val containerColor by animateColorAsState(
            targetValue = if (blocking) {
                Colors.errorContainer.copy(alpha = BLOCKING_TINT_ALPHA).compositeOver(baseColor)
            } else {
                baseColor
            },
            label = "QuestionCardContainerColor",
        )

        GroveCard(
            modifier = modifier.fillMaxWidth(),
            containerColor = containerColor,
        ) {
            header?.let {
                it.Content()
                if (rows.isNotEmpty()) Divider()
            }
            rows.forEachIndexed { index, row ->
                if (index > 0) Divider()
                row.Content()
            }
            footer?.let {
                MarkdownText(
                    modifier = Modifier.padding(
                        horizontal = Spacings.medium,
                        vertical = Spacings.small,
                    ),
                    text = it.text(),
                    style = TextStyles.bodySmall,
                    color = Colors.onSurfaceVariant,
                )
            }
            message.Content()
        }
    }

    @Composable
    private fun Divider() {
        HorizontalDivider(modifier = Modifier.padding(horizontal = Spacings.medium))
    }

    private companion object {
        const val BLOCKING_TINT_ALPHA = 0.4f
    }
}

private class QuestionCardPreviewProvider : PreviewParameterProvider<QuestionCard> {
    private val base = QuestionCard(
        header = QuestionHeader(
            position = MutableStateFlow(null),
            title = StringResource("Do you currently smoke?"),
            subtitle = null,
            selectionHint = null,
        ),
        rows = listOf(
            OptionRow(
                title = StringResource("Yes"),
                subtitle = null,
                mark = OptionRow.Mark.Single,
                isSelected = MutableStateFlow(false),
                onClick = {},
            ),
            OptionRow(
                title = StringResource("No"),
                subtitle = null,
                mark = OptionRow.Mark.Single,
                isSelected = MutableStateFlow(true),
                onClick = {},
            ),
        ),
        footer = null,
        message = QuestionMessage(text = MutableStateFlow(null)),
        isBlocking = MutableStateFlow(false),
    )

    override val values = sequenceOf(
        base,
        base.copy(
            rows = listOf(
                OptionRow(
                    title = StringResource("Yes"),
                    subtitle = null,
                    mark = OptionRow.Mark.Single,
                    isSelected = MutableStateFlow(false),
                    onClick = {},
                ),
                OptionRow(
                    title = StringResource("No"),
                    subtitle = null,
                    mark = OptionRow.Mark.Single,
                    isSelected = MutableStateFlow(false),
                    onClick = {},
                ),
            ),
            message = QuestionMessage(text = MutableStateFlow(StringResource("Answer this question to continue"))),
            isBlocking = MutableStateFlow(true),
        ),
        base.copy(
            header = null,
            rows = listOf(
                InstructionRow(
                    text = StringResource(
                        "The following questions ask about your sleep.\n\nThere are no right or wrong answers.",
                    ),
                ),
            ),
        ),
        base.copy(footer = StringResource("Your answer stays on this device until you submit. [More Information](https://example.org)")),
    )
}

@ThemePreviews
@Composable
private fun Preview(
    @PreviewParameter(QuestionCardPreviewProvider::class) content: QuestionCard,
) {
    GroveTheme {
        content.Content(modifier = Modifier.padding(Spacings.medium))
    }
}
