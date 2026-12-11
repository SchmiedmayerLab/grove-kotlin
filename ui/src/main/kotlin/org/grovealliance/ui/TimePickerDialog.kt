//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.ui

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import org.grovealliance.resources.Strings
import org.grovealliance.ui.theme.Colors
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.TextStyles
import org.grovealliance.ui.theme.ThemePreviews
import org.grovealliance.ui.theme.medium
import org.grovealliance.ui.theme.monospacedDigits
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * A dialog for choosing a time of day on an hour and a minute wheel, ticking on every value a wheel
 * passes and showing the time chosen so far in the device's 12- or 24-hour format; it answers only
 * when confirmed. Either button closes the dialog, before [onSelect] runs.
 *
 * @param header what the time is chosen for, shown above it, if any
 * @param minuteStep the minute wheel offers the multiples of this, which must divide 60; a selection
 *   between two of them opens on the earlier one
 */
data class TimePickerDialog(
    val header: StringResource? = null,
    val selection: Time,
    val minuteStep: Int = 1,
    val onSelect: (Time) -> Unit,
    override val onDismiss: OnActionVoid = {},
) : DialogComposableContent {

    init {
        require(minuteStep in 1..MINUTES && MINUTES % minuteStep == 0) { "minuteStep must divide $MINUTES" }
    }

    /**
     * A time of day, [hour] from 0 to 23.
     */
    data class Time(
        val hour: Int,
        val minute: Int,
    )

    @Composable
    override fun Content(modifier: Modifier) {
        val dismiss = LocalDialogDismiss.current ?: onDismiss
        val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
        val locale = LocalConfiguration.current.locales[0]
        val timeLabel = remember(is24Hour, locale) { DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h:mm a", locale) }
        val minuteCount = MINUTES / minuteStep
        val hourLabels = remember(is24Hour, locale) {
            val hourLabel = DateTimeFormatter.ofPattern(if (is24Hour) "HH" else "h a", locale)
            (0 until HOURS).map { LocalTime.of(it, 0).format(hourLabel) }
        }
        val minuteLabels = remember(minuteStep) { (0 until minuteCount).map { "%02d".format(it * minuteStep) } }
        var time by remember(selection, minuteStep) {
            mutableStateOf(Time(hour = selection.hour, minute = selection.minute / minuteStep * minuteStep))
        }

        Column(
            modifier = modifier.padding(Spacings.large),
            verticalArrangement = Arrangement.spacedBy(Spacings.medium),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                header?.let { header ->
                    Text(
                        modifier = Modifier.padding(bottom = Spacings.small),
                        text = header.text(),
                        style = TextStyles.bodyLarge,
                        color = Colors.onSurface,
                        textAlign = TextAlign.Center,
                    )
                }
                Text(
                    text = LocalTime.of(time.hour, time.minute).format(timeLabel),
                    style = TextStyles.displaySmall.medium().monospacedDigits(),
                    color = Colors.onSurface,
                )
                Text(
                    text = stringResource(Strings.time_picker_selection_title),
                    style = TextStyles.bodyLarge,
                    color = Colors.onSurfaceVariant,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacings.small)) {
                WheelPickerComposable(
                    modifier = Modifier.weight(1f),
                    title = stringResource(Strings.time_picker_hour_title),
                    labels = hourLabels,
                    isLooping = true,
                    selection = selection.hour,
                    onSelectionChange = { time = time.copy(hour = it) },
                )
                WheelPickerComposable(
                    modifier = Modifier.weight(1f),
                    title = stringResource(Strings.time_picker_minute_title),
                    labels = minuteLabels,
                    isLooping = true,
                    selection = selection.minute / minuteStep,
                    onSelectionChange = { time = time.copy(minute = it * minuteStep) },
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(Spacings.extraSmall)) {
                AsyncTextButton(
                    text = stringResource(Strings.time_picker_confirm_button_title),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        dismiss()
                        onSelect(time)
                    },
                )
                AsyncTextButton(
                    text = stringResource(Strings.time_picker_dismiss_button_title),
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = Colors.transparent,
                    textColor = Colors.primary,
                    onClick = dismiss,
                )
            }
        }
    }

    private companion object {
        const val HOURS = 24
        const val MINUTES = 60
    }
}

private class TimePickerDialogPreviewProvider : PreviewParameterProvider<TimePickerDialog> {
    private val base = TimePickerDialog(
        header = StringResource("Set your preferred notification time"),
        selection = TimePickerDialog.Time(
            hour = 14,
            minute = 30,
        ),
        onSelect = {},
    )

    override val values = sequenceOf(
        base,
        base.copy(
            selection = TimePickerDialog.Time(
                hour = 0,
                minute = 5,
            ),
        ),
    )
}

@ThemePreviews
@Composable
private fun Preview(
    @PreviewParameter(TimePickerDialogPreviewProvider::class) content: TimePickerDialog,
) {
    GroveTheme { content.Dialog(Modifier) }
}
