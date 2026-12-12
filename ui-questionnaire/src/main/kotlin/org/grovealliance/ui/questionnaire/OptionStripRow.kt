//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.ui.questionnaire

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import org.grovealliance.ui.GroveCard
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.questionnaire.internal.MarkdownText
import org.grovealliance.ui.questionnaire.internal.OptionMark
import org.grovealliance.ui.questionnaire.internal.endFadingEdge
import org.grovealliance.ui.questionnaire.internal.optionSelection
import org.grovealliance.ui.theme.Colors
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Sizes
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.TextStyles
import org.grovealliance.ui.theme.ThemePreviews

/**
 * Answer options side by side, scrolling sideways when they don't fit, such as a rating scale.
 */
data class OptionStripRow(
    val options: List<OptionRow>,
) : QuestionRow {

    @Composable
    override fun Content(modifier: Modifier) {
        val scrollState = rememberScrollState()

        Row(
            modifier = modifier
                .fillMaxWidth()
                .endFadingEdge(
                    width = Spacings.large,
                    visible = { scrollState.canScrollForward },
                )
                .horizontalScroll(scrollState)
                .padding(horizontal = Spacings.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEach { option -> Option(option = option) }
        }
    }

    @Composable
    private fun Option(option: OptionRow) {
        val selected by option.isSelected.collectAsStateWithLifecycle()
        Row(
            modifier = Modifier
                .optionSelection(
                    mark = option.mark,
                    selected = selected,
                    onClick = option.onClick,
                )
                .heightIn(min = Sizes.Icon.medium)
                .padding(
                    horizontal = Spacings.small,
                    vertical = Spacings.small,
                ),
            horizontalArrangement = Arrangement.spacedBy(Spacings.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MarkdownText(
                text = option.title.text(),
                style = TextStyles.bodyLarge,
                color = Colors.onSurface,
            )
            OptionMark(
                mark = option.mark,
                selected = selected,
            )
        }
    }
}

private class OptionStripRowPreviewProvider : PreviewParameterProvider<OptionStripRow> {
    private val base = OptionStripRow(
        options = listOf("1", "2", "3", "4", "5").map {
            OptionRow(
                title = StringResource(it),
                subtitle = null,
                mark = OptionRow.Mark.Single,
                isSelected = MutableStateFlow(it == "3"),
                onClick = {},
            )
        },
    )

    override val values = sequenceOf(
        base,
        base.copy(
            options = listOf("Never", "Rarely", "Sometimes", "Often", "Always").map {
                OptionRow(
                    title = StringResource(it),
                    subtitle = null,
                    mark = OptionRow.Mark.Multiple,
                    isSelected = MutableStateFlow(it == "Often"),
                    onClick = {},
                )
            },
        ),
    )
}

@ThemePreviews
@Composable
private fun Preview(
    @PreviewParameter(OptionStripRowPreviewProvider::class) content: OptionStripRow,
) {
    GroveTheme {
        GroveCard(modifier = Modifier.padding(Spacings.medium)) {
            content.Content()
        }
    }
}
