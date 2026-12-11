//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.ui.questionnaire

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.questionnaire.internal.QuestionRowLayout
import org.grovealliance.ui.theme.Colors
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.TextStyles
import org.grovealliance.ui.theme.ThemePreviews

/**
 * Answer options that can change while shown, such as those matching a search, one below the
 * other and set apart by dividers.
 *
 * @param emptyText shown in place of the options while there are none, such as when nothing
 * matches a search
 */
data class OptionListRow(
    val options: StateFlow<List<OptionRow>>,
    val emptyText: StateFlow<StringResource>,
) : QuestionRow {

    @Composable
    override fun Content(modifier: Modifier) {
        val shown by options.collectAsStateWithLifecycle()
        Column(modifier = modifier.fillMaxWidth()) {
            if (shown.isEmpty()) EmptyText()
            shown.forEachIndexed { index, option ->
                if (index > 0) HorizontalDivider(modifier = Modifier.padding(horizontal = Spacings.medium))
                option.Content()
            }
        }
    }

    @Composable
    private fun EmptyText() {
        val text by emptyText.collectAsStateWithLifecycle()
        QuestionRowLayout {
            Text(
                text = text.text(),
                style = TextStyles.bodyLarge,
                color = Colors.onSurfaceVariant,
            )
        }
    }
}

private class OptionListRowPreviewProvider : PreviewParameterProvider<OptionListRow> {
    private fun option(
        title: String,
        isSelected: Boolean,
    ) = OptionRow(
        title = StringResource(title),
        subtitle = null,
        mark = OptionRow.Mark.Single,
        isSelected = MutableStateFlow(isSelected),
        onClick = {},
    )

    private val base = OptionListRow(
        options = MutableStateFlow(
            listOf(
                option(title = "Cardiomyopathy", isSelected = false),
                option(title = "Cardiac arrhythmia", isSelected = true),
            ),
        ),
        emptyText = MutableStateFlow(StringResource("No matching options for “xyz”")),
    )

    override val values = sequenceOf(
        base,
        base.copy(options = MutableStateFlow(emptyList())),
    )
}

@ThemePreviews
@Composable
private fun Preview(
    @PreviewParameter(OptionListRowPreviewProvider::class) content: OptionListRow,
) {
    GroveTheme {
        content.Content()
    }
}
