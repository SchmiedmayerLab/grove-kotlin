//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.ui.questionnaire

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.grovealliance.ui.GroveCard
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.bringIntoViewOnFocusedEvent
import org.grovealliance.ui.theme.Colors
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.TextStyles
import org.grovealliance.ui.theme.ThemePreviews

/**
 * A borderless multi-line input field that grows with its text up to a limit.
 */
data class TextAreaRow(
    val value: StateFlow<String>,
    val placeholder: StringResource,
    val onValueChange: (String) -> Unit,
) : QuestionRow {

    @Composable
    override fun Content(modifier: Modifier) {
        val text by value.collectAsStateWithLifecycle()

        TextField(
            modifier = modifier
                .fillMaxWidth()
                .bringIntoViewOnFocusedEvent()
                .heightIn(
                    min = MIN_HEIGHT,
                    max = MAX_HEIGHT,
                ),
            value = text,
            onValueChange = onValueChange,
            textStyle = TextStyles.bodyLarge,
            placeholder = {
                Text(
                    text = placeholder.text(),
                    style = TextStyles.bodyLarge,
                    color = Colors.onSurfaceVariant,
                )
            },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Colors.transparent,
                unfocusedContainerColor = Colors.transparent,
                focusedIndicatorColor = Colors.transparent,
                unfocusedIndicatorColor = Colors.transparent,
            ),
        )
    }

    private companion object {
        val MIN_HEIGHT = 88.dp
        val MAX_HEIGHT = 372.dp
    }
}

private class TextAreaRowPreviewProvider : PreviewParameterProvider<TextAreaRow> {
    private val base = TextAreaRow(
        value = MutableStateFlow(""),
        placeholder = StringResource("Your answer"),
        onValueChange = {},
    )

    override val values = sequenceOf(
        base,
        base.copy(
            value = MutableStateFlow(
                "The app was easy to use.\nI would like reminders in the evening instead of the morning.",
            ),
        ),
    )
}

@ThemePreviews
@Composable
private fun Preview(
    @PreviewParameter(TextAreaRowPreviewProvider::class) content: TextAreaRow,
) {
    GroveTheme {
        GroveCard(modifier = Modifier.padding(Spacings.medium)) {
            content.Content()
        }
    }
}
