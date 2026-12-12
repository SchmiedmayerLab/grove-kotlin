//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.DatePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.ThemePreviews
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * A dialog for choosing a date among [selectableDates]; it answers only when confirmed. Either
 * button closes the dialog, before [onSelect] runs.
 *
 * @param selection the date chosen so far, `null` for none
 * @param displayedMonth a date in the month the calendar opens on
 */
data class DatePickerDialog(
    val selection: LocalDate?,
    val displayedMonth: LocalDate,
    val selectableDates: SelectableDates,
    val confirmTitle: StringResource,
    val dismissTitle: StringResource,
    val onSelect: (LocalDate) -> Unit,
    override val onDismiss: OnActionVoid = {},
) : DialogComposableContent {

    override val dialogProperties: DialogProperties get() = DialogProperties(usePlatformDefaultWidth = false)

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content(modifier: Modifier) {
        val dismiss = LocalDialogDismiss.current ?: onDismiss
        val state = rememberDatePickerState(
            initialSelectedDateMillis = selection?.toUtcMillis(),
            initialDisplayedMonthMillis = displayedMonth.toUtcMillis(),
            selectableDates = selectableDates,
        )
        Column(
            modifier = modifier
                .widthIn(max = MAX_WIDTH)
                .padding(bottom = Spacings.small),
        ) {
            DatePicker(state = state)
            Row(
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(horizontal = Spacings.small),
            ) {
                TextButton(onClick = dismiss) {
                    Text(text = dismissTitle.text())
                }
                TextButton(
                    enabled = state.selectedDateMillis != null,
                    onClick = {
                        val date = state.selectedDateMillis?.toLocalDate() ?: return@TextButton
                        dismiss()
                        onSelect(date)
                    },
                ) {
                    Text(text = confirmTitle.text())
                }
            }
        }
    }

    private fun Long.toLocalDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

    private fun LocalDate.toUtcMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
}

private class DatePickerDialogPreviewProvider : PreviewParameterProvider<DatePickerDialog> {
    private val base = DatePickerDialog(
        selection = LocalDate.parse("2026-03-14"),
        displayedMonth = LocalDate.parse("2026-03-14"),
        selectableDates = object : SelectableDates {},
        confirmTitle = StringResource("OK"),
        dismissTitle = StringResource("Cancel"),
        onSelect = {},
    )

    override val values = sequenceOf(
        base,
        base.copy(
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    utcTimeMillis <= LocalDate.parse("2026-03-20").atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            },
        ),
    )
}

@ThemePreviews
@Composable
private fun Preview(
    @PreviewParameter(DatePickerDialogPreviewProvider::class) content: DatePickerDialog,
) {
    GroveTheme { content.Dialog(Modifier) }
}

private val MAX_WIDTH = 360.dp
