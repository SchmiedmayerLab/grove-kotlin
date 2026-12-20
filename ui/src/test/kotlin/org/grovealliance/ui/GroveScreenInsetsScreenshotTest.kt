//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlinx.coroutines.flow.MutableStateFlow
import org.grovealliance.testing.screenshot.ScreenshotTest
import org.grovealliance.ui.theme.Colors
import org.junit.Test

class GroveScreenInsetsScreenshotTest : ScreenshotTest() {
    private val navBar = groveFloatingNavBar(selectedIndex = MutableStateFlow(0)) {
        item(title = StringResource("People"), image = ImageResource(Icons.Default.Person)) {}
        item(title = StringResource("Settings"), image = ImageResource(Icons.Default.Settings)) {}
    }
    private val list = groveSectionList {
        section(key = "section") {
            title("Section")
            card(key = "card") {
                row(
                    key = "last",
                    content = ItemDisplayRow(
                        leadingImage = null,
                        label = StringResource("Last row"),
                        value = StringResource("Value"),
                        showArrow = false,
                    ),
                )
            }
        }
    }

    @Test
    fun `GroveScreenInsets section list ends above the nav bar screenshot`() {
        // when / then
        screenshot(state = GroveScaffoldState()) {
            list.Content(modifier = Modifier.align(Alignment.BottomCenter))
        }
    }

    @Test
    fun `GroveScreenInsets section list behind the app bar starts below it screenshot`() {
        // given
        val state = GroveScaffoldState(
            appBar = groveAppBar { title("My Screen") },
            ignoreAppBarPadding = true,
        )

        // when / then
        screenshot(state = state) { list.Content() }
    }

    @Test
    fun `GroveScreenInsets overlay of a nested scaffold keeps the nav bar inset screenshot`() {
        // when / then
        screenshot(state = GroveScaffoldState(overlay = InsetMarker))
    }

    @Test
    fun `GroveScreenInsets bottom sheet of a nested scaffold has no inset screenshot`() {
        // when / then
        screenshot(state = GroveScaffoldState(bottomSheet = InsetMarkerSheet))
    }

    private fun screenshot(
        state: GroveScaffoldState,
        content: @Composable BoxScope.() -> Unit = {},
    ) {
        screenshot {
            StaticGroveScaffold(navBar = navBar) {
                GroveScaffold(state = state, content = content)
            }
        }
    }

    private object InsetMarker : ComposableContent {
        @Composable
        override fun Content(modifier: Modifier) {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(bottom = GroveScreenInsets.current.navBar),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Text(
                    text = "End of content",
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Colors.primaryContainer),
                )
            }
        }
    }

    private object InsetMarkerSheet : BottomSheetComposableContent {
        @Composable
        override fun Content(modifier: Modifier) {
            InsetMarker.Content(modifier = modifier.fillMaxHeight(SHEET_FRACTION))
        }
    }

    private companion object {
        const val SHEET_FRACTION = 0.5f
    }
}
