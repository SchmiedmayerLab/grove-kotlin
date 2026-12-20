//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertTopPositionInRootIsEqualTo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test

class GroveSectionListScrollTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private var list by mutableStateOf(list(hasBanner = false))

    @Test
    fun stays_at_the_top_when_an_item_is_added_above() {
        // given
        composeTestRule.setContent { list.Content(modifier = Modifier) }

        // when
        composeTestRule.runOnIdle { list = list(hasBanner = true) }

        // then
        composeTestRule.onNodeWithText(BANNER).assertTopPositionInRootIsEqualTo(16.dp)
    }

    @Test
    fun keeps_its_place_when_scrolled_and_an_item_is_added_above() {
        // given
        composeTestRule.setContent { list.Content(modifier = Modifier) }
        composeTestRule.onNodeWithText("Item 1").performTouchInput { swipeUp() }

        // when
        composeTestRule.runOnIdle { list = list(hasBanner = true) }

        // then
        composeTestRule.onNodeWithText(BANNER).assertIsNotDisplayed()
    }

    private fun list(hasBanner: Boolean) = groveSectionList {
        section(key = "section") {
            if (hasBanner) content(key = "banner", content = Item(text = BANNER))
            repeat(ITEM_COUNT) { index ->
                content(key = "item-$index", content = Item(text = "Item $index"))
            }
        }
    }

    private data class Item(val text: String) : ComposableContent {
        @Composable
        override fun Content(modifier: Modifier) {
            Text(
                text = text,
                modifier = modifier
                    .fillMaxWidth()
                    .height(120.dp),
            )
        }
    }

    private companion object {
        const val BANNER = "Banner"
        const val ITEM_COUNT = 20
    }
}
