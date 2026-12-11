//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.ui.Modifier
import org.grovealliance.testing.screenshot.ScreenshotTest
import org.grovealliance.ui.theme.Spacings
import org.junit.Test

class ValueBadgeScreenshotTest : ScreenshotTest() {

    @Test
    fun `ValueBadge with value`() {
        screenshot(
            ValueBadge(
                text = StringResource("Mar 14, 2026"),
                onClick = {},
            ),
        )
    }

    @Test
    fun `ValueBadge placeholder`() {
        screenshot(
            ValueBadge(
                text = StringResource("Choose a time"),
                isPlaceholder = true,
                onClick = {},
            ),
        )
    }

    @Test
    fun `ValueBadge with icon`() {
        screenshot(
            ValueBadge(
                text = StringResource("Sometimes"),
                icon = ImageResource(Icons.Filled.UnfoldMore),
                onClick = {},
            ),
        )
    }

    @Test
    fun `ValueBadge placeholder with icon`() {
        screenshot(
            ValueBadge(
                text = StringResource("Select…"),
                isPlaceholder = true,
                icon = ImageResource(Icons.Filled.UnfoldMore),
                onClick = {},
            ),
        )
    }

    private fun screenshot(badge: ValueBadge) {
        screenshot {
            badge.Content(modifier = Modifier.padding(Spacings.medium))
        }
    }
}
