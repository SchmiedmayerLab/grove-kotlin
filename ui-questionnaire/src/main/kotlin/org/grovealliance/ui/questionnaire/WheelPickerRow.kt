//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.ui.questionnaire

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.grovealliance.ui.GroveCard
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.ValueBadgeComposable
import org.grovealliance.ui.WheelPicker
import org.grovealliance.ui.questionnaire.internal.QuestionRowLayout
import org.grovealliance.ui.theme.Colors
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.TextStyles
import org.grovealliance.ui.theme.ThemePreviews

/**
 * A value chosen on [wheels] that unfold side by side inside the card: tapping the pill shows or hides
 * them.
 *
 * @param value already formatted, `null` while none is chosen
 * @param onUnfold called whenever the wheels unfold
 * @param isInitiallyExpanded whether the wheels are unfolded when the row first appears
 */
data class WheelPickerRow(
    val label: StringResource?,
    val value: StateFlow<StringResource?>,
    val placeholder: StringResource,
    val wheels: List<WheelPicker>,
    val onUnfold: () -> Unit,
    val isInitiallyExpanded: Boolean = false,
) : QuestionRow {

    @Composable
    override fun Content(modifier: Modifier) {
        val chosen by value.collectAsStateWithLifecycle()
        var isExpanded by rememberSaveable { mutableStateOf(isInitiallyExpanded) }

        Column(modifier = modifier.fillMaxWidth()) {
            QuestionRowLayout {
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
                        isExpanded = !isExpanded
                        if (isExpanded) onUnfold()
                    },
                )
            }
            AnimatedVisibility(visible = isExpanded) {
                Row(
                    modifier = Modifier.padding(
                        start = Spacings.medium,
                        end = Spacings.medium,
                        bottom = Spacings.small,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(Spacings.small),
                ) {
                    wheels.forEach { it.Content(Modifier.weight(1f)) }
                }
            }
        }
    }
}

private class WheelPickerRowPreviewProvider : PreviewParameterProvider<WheelPickerRow> {
    private val base = WheelPickerRow(
        label = StringResource("ft, in"),
        value = MutableStateFlow(null),
        placeholder = StringResource("Height"),
        wheels = listOf(
            WheelPicker(
                title = null,
                labels = listOf("4 ft", "5 ft", "6 ft"),
                isLooping = false,
                selection = MutableStateFlow(1),
                onSelectionChange = {},
            ),
            WheelPicker(
                title = null,
                labels = listOf("0 in", "3 in", "6 in", "9 in"),
                isLooping = false,
                selection = MutableStateFlow(2),
                onSelectionChange = {},
            ),
        ),
        onUnfold = {},
    )

    override val values = sequenceOf(
        base,
        base.copy(
            value = MutableStateFlow(StringResource("5′ 6″")),
            isInitiallyExpanded = true,
        ),
        base.copy(label = null),
    )
}

@ThemePreviews
@Composable
private fun Preview(
    @PreviewParameter(WheelPickerRowPreviewProvider::class) content: WheelPickerRow,
) {
    GroveTheme {
        GroveCard(modifier = Modifier.padding(Spacings.medium)) {
            content.Content()
        }
    }
}
