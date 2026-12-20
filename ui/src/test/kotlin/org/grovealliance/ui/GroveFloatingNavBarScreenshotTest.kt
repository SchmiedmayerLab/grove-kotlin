//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import org.grovealliance.testing.screenshot.ScreenshotTest
import org.grovealliance.ui.theme.ColorToken
import org.junit.Test

class GroveFloatingNavBarScreenshotTest : ScreenshotTest() {
    private val home = StringResource("Home")
    private val search = StringResource("Search")
    private val settings = StringResource("Settings")
    private val homeImage = ImageResource(image = Icons.Outlined.Home)
    private val searchImage = ImageResource(image = Icons.Outlined.Search)
    private val settingsImage = ImageResource(image = Icons.Outlined.Settings)

    private val base = groveFloatingNavBar(selectedIndex = MutableStateFlow(0)) {
        item(title = home, image = homeImage) {}
        item(title = search, image = searchImage) {}
        item(title = settings, image = settingsImage) {}
    }

    @Test
    fun `GroveFloatingNavBar first item selected screenshot`() {
        // when / then
        screenshot(bar = base)
    }

    @Test
    fun `GroveFloatingNavBar middle item selected screenshot`() {
        // when / then
        screenshot(bar = base.copy(selectedIndex = MutableStateFlow(1)))
    }

    @Test
    fun `GroveFloatingNavBar last item selected screenshot`() {
        // when / then
        screenshot(bar = base.copy(selectedIndex = MutableStateFlow(2)))
    }

    @Test
    fun `GroveFloatingNavBar images only screenshot`() {
        // given
        val bar = groveFloatingNavBar(selectedIndex = MutableStateFlow(0)) {
            item(image = homeImage, contentDescription = home) {}
            item(image = searchImage, contentDescription = search) {}
            item(image = settingsImage, contentDescription = settings) {}
        }

        // when / then
        screenshot(bar = bar)
    }

    @Test
    fun `GroveFloatingNavBar titles only screenshot`() {
        // given
        val bar = groveFloatingNavBar(selectedIndex = MutableStateFlow(0)) {
            item(title = home) {}
            item(title = search) {}
            item(title = settings) {}
        }

        // when / then
        screenshot(bar = bar)
    }

    @Test
    fun `GroveFloatingNavBar custom colors screenshot`() {
        // given
        val colors = GroveNavBarColors(
            container = ColorToken.Primary,
            highlight = ColorToken.OnPrimary,
            selectedImage = ColorToken.Primary,
            selectedTitle = ColorToken.Primary,
            unselectedImage = ColorToken.OnPrimary,
            unselectedTitle = ColorToken.OnPrimary,
        )

        // when / then
        screenshot(bar = base.copy(colors = colors))
    }

    private fun screenshot(bar: GroveFloatingNavBar) {
        screenshot { bar.Content() }
    }
}
