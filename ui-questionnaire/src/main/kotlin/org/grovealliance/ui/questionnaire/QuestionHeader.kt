//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.ui.questionnaire

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import org.grovealliance.ui.theme.Sizes
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.TextStyles
import org.grovealliance.ui.theme.ThemePreviews
import org.grovealliance.ui.theme.medium

/**
 * The heading of a question; the title and subtitle take inline markdown.
 *
 * @param position such as "Question 3 of 12"
 * @param selectionHint such as "Select all that apply"
 */
data class QuestionHeader(
    val position: StateFlow<StringResource?>,
    val title: StringResource,
    val subtitle: StringResource?,
    val selectionHint: StringResource?,
) : ComposableContent {

    @Composable
    override fun Content(modifier: Modifier) {
        val currentPosition by position.collectAsStateWithLifecycle()

        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(Spacings.medium),
            verticalArrangement = Arrangement.spacedBy(Spacings.extraSmall),
        ) {
            currentPosition?.let {
                AnimatedContent(
                    targetState = it,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "QuestionHeaderPosition",
                ) { text ->
                    Text(
                        text = text.text(),
                        style = TextStyles.bodyMedium,
                        color = Colors.onSurfaceVariant,
                    )
                }
            }
            MarkdownText(
                text = title.text(),
                style = TextStyles.bodyLarge.medium(),
                color = Colors.onSurface,
            )
            subtitle?.let {
                MarkdownText(
                    text = it.text(),
                    style = TextStyles.bodyMedium,
                    color = Colors.onSurfaceVariant,
                )
            }
            selectionHint?.let { SelectionHint(text = it) }
        }
    }

    @Composable
    private fun SelectionHint(text: StringResource) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacings.tiny),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                modifier = Modifier.size(Sizes.Icon.extraSmall),
                imageVector = Icons.Outlined.Checklist,
                contentDescription = null,
                tint = Colors.onSurfaceVariant,
            )
            Text(
                text = text.text(),
                style = TextStyles.bodySmall,
                color = Colors.onSurfaceVariant,
            )
        }
    }
}

private class QuestionHeaderPreviewProvider : PreviewParameterProvider<QuestionHeader> {
    private val base = QuestionHeader(
        position = MutableStateFlow(null),
        title = StringResource("How many hours of sleep do you usually get?"),
        subtitle = null,
        selectionHint = null,
    )

    override val values = sequenceOf(
        base,
        base.copy(subtitle = StringResource("Count the hours you are actually asleep.")),
        base.copy(title = StringResource("On workdays:\n\nWhat time do you usually go to bed?")),
        base.copy(
            position = MutableStateFlow(StringResource("Question 3 of 12")),
            title = StringResource("Which of these conditions **have you been diagnosed with**?"),
            selectionHint = StringResource("Select all that apply"),
        ),
    )
}

@ThemePreviews
@Composable
private fun Preview(
    @PreviewParameter(QuestionHeaderPreviewProvider::class) content: QuestionHeader,
) {
    GroveTheme {
        GroveCard(modifier = Modifier.padding(Spacings.medium)) {
            content.Content()
        }
    }
}
