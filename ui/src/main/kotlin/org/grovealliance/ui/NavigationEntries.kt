//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.ui

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.ui.NavDisplay
import org.grovealliance.ui.internal.BottomSheetEntryMetadata
import org.grovealliance.ui.internal.BottomSheetSceneStrategy

/**
 * Adds an entry for [K] presented as a full-screen modal: it slides up from the bottom over the
 * existing navigation content, and back down when dismissed, including by a predictive back
 * gesture.
 *
 * @param content the entry's content, given its key
 */
inline fun <reified K : NavKey> EntryProviderScope<NavKey>.modal(
    noinline content: @Composable (K) -> Unit,
) {
    entry<K>(
        metadata = NavDisplay.transitionSpec { verticalModalEnter } +
            NavDisplay.popTransitionSpec { verticalModalExit } +
            NavDisplay.predictivePopTransitionSpec { verticalModalExit },
        content = content,
    )
}

/**
 * Adds an entry for [K] presented in a fully expanded bottom sheet above the existing navigation
 * content. Dismissing the sheet goes back. The [NavDisplay] showing the entry needs the strategy
 * from [bottomSheetSceneStrategy] among its scene strategies.
 *
 * @param content the entry's content, given its key
 */
inline fun <reified K : NavKey> EntryProviderScope<NavKey>.sheet(
    noinline content: @Composable (K) -> Unit,
) {
    entry<K>(
        metadata = BottomSheetEntryMetadata.metadata(),
        content = content,
    )
}

/**
 * The scene strategy presenting entries added with [sheet] in a bottom sheet. Other entries are
 * left to the next strategy.
 */
fun <T : Any> bottomSheetSceneStrategy(): SceneStrategy<T> = BottomSheetSceneStrategy()
