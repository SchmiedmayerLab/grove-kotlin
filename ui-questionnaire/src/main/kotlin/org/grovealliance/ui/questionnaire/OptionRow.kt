//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.ui.questionnaire

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.grovealliance.ui.GroveCard
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.questionnaire.internal.MarkdownText
import org.grovealliance.ui.questionnaire.internal.OptionRowLayout
import org.grovealliance.ui.theme.Colors
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.TextStyles
import org.grovealliance.ui.theme.ThemePreviews

/**
 * One answer option, tapped to pick it or, while picked, to take it back.
 */
data class OptionRow(
    val title: StringResource,
    val subtitle: StringResource?,
    val mark: Mark,
    val isSelected: StateFlow<Boolean>,
    val onClick: () -> Unit,
) : QuestionRow {

    /**
     * How a picked option is marked.
     */
    enum class Mark {
        /**
         * The option replaces any other pick.
         */
        Single,

        /**
         * The option adds to the other picks.
         */
        Multiple,
    }

    @Composable
    override fun Content(modifier: Modifier) {
        val selected by isSelected.collectAsStateWithLifecycle()
        OptionRowLayout(
            modifier = modifier,
            mark = mark,
            selected = selected,
            onClick = onClick,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacings.extraSmall),
            ) {
                MarkdownText(
                    text = title.text(),
                    style = TextStyles.bodyLarge,
                    color = Colors.onSurface,
                )
                subtitle?.let {
                    MarkdownText(
                        text = it.text(),
                        style = TextStyles.bodySmall,
                        color = Colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private class OptionRowPreviewProvider : PreviewParameterProvider<OptionRow> {
    private val base = OptionRow(
        title = StringResource("Most of the day"),
        subtitle = null,
        mark = OptionRow.Mark.Single,
        isSelected = MutableStateFlow(true),
        onClick = {},
    )

    override val values = sequenceOf(
        base,
        base.copy(isSelected = MutableStateFlow(false)),
        base.copy(subtitle = StringResource("More than 12 hours")),
        base.copy(
            title = StringResource("High blood pressure"),
            mark = OptionRow.Mark.Multiple,
        ),
        base.copy(
            title = StringResource("High blood pressure"),
            mark = OptionRow.Mark.Multiple,
            isSelected = MutableStateFlow(false),
        ),
    )
}

@ThemePreviews
@Composable
private fun Preview(
    @PreviewParameter(OptionRowPreviewProvider::class) content: OptionRow,
) {
    GroveTheme {
        GroveCard(modifier = Modifier.padding(Spacings.medium)) {
            content.Content()
        }
    }
}
