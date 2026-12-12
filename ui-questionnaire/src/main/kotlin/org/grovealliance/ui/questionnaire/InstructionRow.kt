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
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import org.grovealliance.ui.GroveCard
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.questionnaire.internal.MarkdownText
import org.grovealliance.ui.theme.Colors
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.TextStyles
import org.grovealliance.ui.theme.ThemePreviews

/**
 * Text to read without an answer, with inline markdown applied.
 */
data class InstructionRow(
    val text: StringResource,
) : QuestionRow {

    @Composable
    override fun Content(modifier: Modifier) {
        MarkdownText(
            modifier = modifier
                .fillMaxWidth()
                .padding(Spacings.medium),
            text = text.text(),
            style = TextStyles.bodyLarge,
            color = Colors.onSurface,
        )
    }
}

private class InstructionRowPreviewProvider : PreviewParameterProvider<InstructionRow> {
    private val base = InstructionRow(
        text = StringResource("The following questions ask about your sleep."),
    )

    override val values = sequenceOf(
        base,
        base.copy(
            text = StringResource(
                "Thank you for completing this survey.\n\nYour answers help us understand heart health.",
            ),
        ),
    )
}

@ThemePreviews
@Composable
private fun Preview(
    @PreviewParameter(InstructionRowPreviewProvider::class) content: InstructionRow,
) {
    GroveTheme {
        GroveCard(modifier = Modifier.padding(Spacings.medium)) {
            content.Content()
        }
    }
}
