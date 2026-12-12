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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.grovealliance.ui.GroveCard
import org.grovealliance.ui.theme.Colors
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.TextStyles
import org.grovealliance.ui.theme.ThemePreviews
import java.text.NumberFormat
import kotlin.math.roundToInt

/**
 * A number chosen on a slider within [range]; touching the slider chooses a value.
 *
 * @param value `null` while none is chosen
 * @param step `null` for a continuous slider
 */
data class SliderRow(
    val value: StateFlow<Float?>,
    val range: ClosedFloatingPointRange<Float>,
    val step: Float?,
    val onValueChange: (Float) -> Unit,
) : QuestionRow {

    @Composable
    override fun Content(modifier: Modifier) {
        val chosen by value.collectAsStateWithLifecycle()
        val current by rememberUpdatedState(chosen)
        var moved by remember { mutableStateOf(false) }
        val format = remember { NumberFormat.getNumberInstance() }
        val resting = if (0f in range) 0f else range.start
        val steps = step?.takeIf { it > 0f }?.let { ((range.endInclusive - range.start) / it).roundToInt() - 1 } ?: 0

        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(
                    horizontal = Spacings.medium,
                    vertical = Spacings.small,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = chosen?.let { format.format(it) } ?: DASH,
                style = TextStyles.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = if (chosen == null) Colors.onSurfaceVariant else Colors.onSurface,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacings.small),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = format.format(range.start),
                    style = TextStyles.bodyMedium,
                    color = Colors.onSurfaceVariant,
                )
                Slider(
                    modifier = Modifier.weight(1f),
                    value = chosen ?: resting,
                    onValueChange = {
                        moved = true
                        onValueChange(it)
                    },
                    onValueChangeFinished = {
                        if (!moved && current == null) onValueChange(resting)
                        moved = false
                    },
                    valueRange = range,
                    steps = steps.coerceAtLeast(0),
                )
                Text(
                    text = format.format(range.endInclusive),
                    style = TextStyles.bodyMedium,
                    color = Colors.onSurfaceVariant,
                )
            }
        }
    }

    private companion object {
        const val DASH = "—"
    }
}

private class SliderRowPreviewProvider : PreviewParameterProvider<SliderRow> {
    private val base = SliderRow(
        value = MutableStateFlow(null),
        range = 0f..10f,
        step = 1f,
        onValueChange = {},
    )

    override val values = sequenceOf(
        base,
        base.copy(value = MutableStateFlow(value = 7f)),
        base.copy(
            value = MutableStateFlow(value = 2.5f),
            range = 1f..5f,
            step = 0.5f,
        ),
    )
}

@ThemePreviews
@Composable
private fun Preview(
    @PreviewParameter(SliderRowPreviewProvider::class) content: SliderRow,
) {
    GroveTheme {
        GroveCard(modifier = Modifier.padding(Spacings.medium)) {
            content.Content()
        }
    }
}
