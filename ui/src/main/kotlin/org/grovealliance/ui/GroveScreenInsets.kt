//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.grovealliance.ui.theme.Spacings

/**
 * The space covered by the bars a [GroveScaffold] draws over its content.
 *
 * Content that reaches behind a bar pads its start or end by it, so that it rests clear of the bar when
 * fully scrolled. [GroveSectionList] does so on its own.
 */
object GroveScreenInsets {
    /**
     * The insets at this point of the composition. They hold for everything inside the scaffold's
     * content, including other scaffolds, but not for bottom sheets and dialogs, which cover the bars.
     */
    val current: ScreenInsets
        @Composable
        @ReadOnlyComposable
        get() = LocalScreenInsets.current

    /**
     * The content padding of a scrolling list: [spacing] on every side, plus the space the bars cover at
     * its start and end. Passed as the list's content padding, it lets items scroll behind the bars.
     * [GroveSectionList] already includes it.
     *
     * @param spacing the gap between the items and the edges of the list or the bars
     */
    @Composable
    @ReadOnlyComposable
    fun listContentPadding(spacing: Dp = Spacings.medium): PaddingValues = PaddingValues(
        start = spacing,
        top = spacing + current.appBar,
        end = spacing,
        bottom = spacing + current.navBar,
    )
}

/**
 * The space covered at the edges of the screen.
 *
 * @param appBar the height the [GroveAppBar] covers at the top of the content, below the status bar, or
 * 0 when the content starts below the app bar or there is none
 * @param navBar the height the [GroveNavBar] covers from the bottom of the screen, including the
 * system navigation bar, or 0 without one
 */
data class ScreenInsets(
    val appBar: Dp,
    val navBar: Dp,
) {
    companion object {
        /**
         * Nothing is covered.
         */
        val Zero = ScreenInsets(
            appBar = 0.dp,
            navBar = 0.dp,
        )
    }
}

internal val LocalScreenInsets = compositionLocalOf { ScreenInsets.Zero }
