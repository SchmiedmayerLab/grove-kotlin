//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.ui

import androidx.compose.ui.Modifier
import org.grovealliance.testing.screenshot.ScreenshotTest
import org.junit.Test

class TimePickerDialogScreenshotTest : ScreenshotTest() {
    private val base = TimePickerDialog(
        header = StringResource("Set your preferred notification time"),
        selection = TimePickerDialog.Time(
            hour = 14,
            minute = 30,
        ),
        onSelect = {},
    )

    @Test
    fun `TimePickerDialog`() {
        // when / then
        screenshot { base.Dialog(Modifier) }
    }

    @Test
    fun `TimePickerDialog in quarter hours`() {
        // when / then
        screenshot {
            base.copy(
                selection = TimePickerDialog.Time(
                    hour = 18,
                    minute = 45,
                ),
                minuteStep = 15,
            ).Dialog(Modifier)
        }
    }

    @Test
    fun `TimePickerDialog around midnight without a header`() {
        // when / then
        screenshot {
            base.copy(
                header = null,
                selection = TimePickerDialog.Time(
                    hour = 0,
                    minute = 5,
                ),
            ).Dialog(Modifier)
        }
    }
}
