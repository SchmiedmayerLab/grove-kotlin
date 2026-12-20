//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * A screen's layout with a property for each of its parts, shown as a [GroveSectionList].
 *
 * ```kotlin
 * data class ProfileLayout(
 *     val header: ProfileHeader,
 *     val contact: ContactRow?,
 * ) : GroveSectionListLayout {
 *     override val sectionList = groveSectionList {
 *         section(key = "profile") {
 *             content(key = "header", content = header)
 *             contact?.let { content(key = "contact", content = it) }
 *         }
 *     }
 * }
 * ```
 */
interface GroveSectionListLayout : ComposableContent {
    /**
     * The parts arranged in sections. Assigned once when the layout is created, never computed on
     * access, so that every composition shows the same list.
     */
    val sectionList: GroveSectionList

    @Composable
    override fun Content(modifier: Modifier) {
        sectionList.Content(modifier = modifier)
    }
}
