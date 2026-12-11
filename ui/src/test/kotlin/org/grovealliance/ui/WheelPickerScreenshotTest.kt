//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.ui

import kotlinx.coroutines.flow.MutableStateFlow
import org.grovealliance.testing.screenshot.ScreenshotTest
import org.junit.Test

class WheelPickerScreenshotTest : ScreenshotTest() {
    private val base = WheelPicker(
        title = "Inches",
        labels = listOf("0 in", "3 in", "6 in", "9 in"),
        isLooping = true,
        selection = MutableStateFlow(0),
        onSelectionChange = {},
    )

    @Test
    fun `WheelPicker looping, at its first value`() {
        // when / then
        screenshot { base.Content() }
    }

    @Test
    fun `WheelPicker without title, at its first value`() {
        // when / then
        screenshot {
            base.copy(
                title = null,
                isLooping = false,
            ).Content()
        }
    }
}
