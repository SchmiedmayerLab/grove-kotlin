//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.ui.questionnaire

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.GroveCard
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.ThemePreviews

/**
 * A row showing any [content], for answers the other rows don't cover; it adds no insets.
 */
data class ContentRow(
    val content: ComposableContent,
) : QuestionRow {

    @Composable
    override fun Content(modifier: Modifier) {
        content.Content(modifier = modifier.fillMaxWidth())
    }
}

private class ContentRowPreviewProvider : PreviewParameterProvider<ContentRow> {
    private val base = ContentRow(
        content = object : ComposableContent {
            @Composable
            override fun Content(modifier: Modifier) {
                Box(modifier = modifier.padding(Spacings.medium)) {
                    Text(text = "Custom content")
                }
            }
        },
    )

    override val values = sequenceOf(base)
}

@ThemePreviews
@Composable
private fun Preview(
    @PreviewParameter(ContentRowPreviewProvider::class) content: ContentRow,
) {
    GroveTheme {
        GroveCard(modifier = Modifier.padding(Spacings.medium)) {
            content.Content()
        }
    }
}
