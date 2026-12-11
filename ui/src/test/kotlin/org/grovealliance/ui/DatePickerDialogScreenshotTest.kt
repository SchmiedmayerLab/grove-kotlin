//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.ui

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.ui.Modifier
import org.grovealliance.testing.screenshot.ScreenshotTest
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
class DatePickerDialogScreenshotTest : ScreenshotTest() {
    private val base = DatePickerDialog(
        selection = LocalDate.of(2026, 1, 14),
        displayedMonth = LocalDate.of(2026, 1, 14),
        selectableDates = object : SelectableDates {},
        confirmTitle = StringResource("OK"),
        dismissTitle = StringResource("Cancel"),
        onSelect = {},
    )

    @Test
    fun `DatePickerDialog selected date`() {
        // when / then
        screenshot { base.Dialog(Modifier) }
    }

    @Test
    fun `DatePickerDialog nothing selected`() {
        // given
        val dialog = base.copy(
            selection = null,
            displayedMonth = LocalDate.of(2026, 3, 1),
        )

        // when / then
        screenshot { dialog.Dialog(Modifier) }
    }
}
