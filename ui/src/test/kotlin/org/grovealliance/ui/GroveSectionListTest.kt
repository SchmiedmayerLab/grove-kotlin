//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class GroveSectionListTest {
    private val content = object : ComposableContent {
        @Composable
        override fun Content(modifier: Modifier) = Unit
    }

    private val list = groveSectionList {
        section(key = "profile") {
            title("Profile")
            card(key = "card") {
                row(key = "name", content = content)
                row(key = "email", content = content)
            }
            content(key = "note", content = content)
            footer("Only visible to you.")
        }
        section(key = "empty") {}
        section(key = "support") {
            content(key = "contact", content = content)
        }
    }

    @Test
    fun `indexOf counts titles rows contents footers and gaps in display order`() {
        // given
        val keys = listOf(
            "profile-title",
            "profile-card-name",
            "profile-card-email",
            "profile-note",
            "profile-footer",
            "support-gap",
            "support-contact",
        )

        // when
        val indices = keys.map { list.indexOf(it) }

        // then
        assertThat(indices).containsExactly(0, 1, 2, 3, 4, 5, 6).inOrder()
    }

    @Test
    fun `indexOf skips sections adding no items`() {
        // when
        val index = list.indexOf("empty-gap")

        // then
        assertThat(index).isNull()
    }

    @Test
    fun `indicesOf spans every item of a section without the gap before it`() {
        // when
        val indices = listOf("profile", "support").map { list.indicesOf(it) }

        // then
        assertThat(indices).containsExactly(0..4, 6..6).inOrder()
    }

    @Test
    fun `indicesOf returns null for an unknown section or one adding no items`() {
        // when
        val indices = listOf("unknown", "empty").map { list.indicesOf(it) }

        // then
        assertThat(indices).containsExactly(null, null)
    }

    @Test
    fun `indexOf returns null for an unknown key`() {
        // when
        val index = list.indexOf("unknown")

        // then
        assertThat(index).isNull()
    }
}
