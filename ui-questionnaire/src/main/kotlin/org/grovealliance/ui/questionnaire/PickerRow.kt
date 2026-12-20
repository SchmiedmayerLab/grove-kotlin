//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.ui.questionnaire

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.grovealliance.ui.GroveCard
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.ValueBadgeComposable
import org.grovealliance.ui.questionnaire.internal.QuestionRowLayout
import org.grovealliance.ui.theme.Colors
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.TextStyles
import org.grovealliance.ui.theme.ThemePreviews

/**
 * A value chosen in a picker, shown in a pill beside an optional [label]. Opening the picker takes the
 * focus off any field being typed in.
 *
 * @param value already formatted, `null` while none is chosen
 */
data class PickerRow(
    val label: StringResource?,
    val value: StateFlow<StringResource?>,
    val placeholder: StringResource,
    val onClick: () -> Unit,
) : QuestionRow {

    @Composable
    override fun Content(modifier: Modifier) {
        val chosen by value.collectAsStateWithLifecycle()
        val focusManager = LocalFocusManager.current

        QuestionRowLayout(modifier = modifier) {
            if (label != null) {
                Text(
                    modifier = Modifier.weight(1f),
                    text = label.text(),
                    style = TextStyles.bodyLarge,
                    color = Colors.onSurface,
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
            ValueBadgeComposable(
                text = (chosen ?: placeholder).text(),
                isPlaceholder = chosen == null,
                onClick = {
                    focusManager.clearFocus()
                    onClick()
                },
            )
        }
    }
}

private class PickerRowPreviewProvider : PreviewParameterProvider<PickerRow> {
    private val base = PickerRow(
        label = StringResource("Time"),
        value = MutableStateFlow(null),
        placeholder = StringResource("Choose a time"),
        onClick = {},
    )

    override val values = sequenceOf(
        base,
        base.copy(value = MutableStateFlow(StringResource("22:30"))),
        base.copy(
            label = StringResource("Date"),
            value = MutableStateFlow(StringResource("Mar 14, 2026")),
        ),
        base.copy(
            label = StringResource("Date & Time"),
            placeholder = StringResource("Choose a date and time"),
        ),
        base.copy(label = null),
    )
}

@ThemePreviews
@Composable
private fun Preview(
    @PreviewParameter(PickerRowPreviewProvider::class) content: PickerRow,
) {
    GroveTheme {
        GroveCard(modifier = Modifier.padding(Spacings.medium)) {
            content.Content()
        }
    }
}
