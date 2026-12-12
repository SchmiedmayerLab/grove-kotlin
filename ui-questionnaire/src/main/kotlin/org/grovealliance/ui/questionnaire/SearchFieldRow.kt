//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.ui.questionnaire

import androidx.compose.foundation.layout.fillMaxWidth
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
import org.grovealliance.ui.GroveSearchFieldComposable
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.theme.Colors
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.ThemePreviews

/**
 * A search field, such as one narrowing down a long list of options.
 */
data class SearchFieldRow(
    val query: StateFlow<String>,
    val placeholder: StringResource,
    val onQueryChange: (String) -> Unit,
) : QuestionRow {

    @Composable
    override fun Content(modifier: Modifier) {
        val text by query.collectAsStateWithLifecycle()

        GroveSearchFieldComposable(
            modifier = modifier
                .fillMaxWidth()
                .padding(
                    horizontal = Spacings.medium,
                    vertical = Spacings.small,
                ),
            value = text,
            placeholder = placeholder.text(),
            containerColor = Colors.surfaceContainerHigh,
            onValueChanged = onQueryChange,
        )
    }
}

private class SearchFieldRowPreviewProvider : PreviewParameterProvider<SearchFieldRow> {
    private val base = SearchFieldRow(
        query = MutableStateFlow(""),
        placeholder = StringResource("Search options…"),
        onQueryChange = {},
    )

    override val values = sequenceOf(
        base,
        base.copy(query = MutableStateFlow("Card")),
    )
}

@ThemePreviews
@Composable
private fun Preview(
    @PreviewParameter(SearchFieldRowPreviewProvider::class) content: SearchFieldRow,
) {
    GroveTheme {
        GroveCard(modifier = Modifier.padding(Spacings.medium)) {
            content.Content()
        }
    }
}
