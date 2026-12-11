//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.animation.AnimatedContent as ComposeAnimatedContent

/**
 * Renders this content, cross-fading from the previously rendered content when its type changes,
 * such as from a loading to a loaded or failed layout. A new content of the same type replaces the
 * shown one without a transition. The content fills the space given by [modifier].
 */
@Composable
fun ComposableContent.AnimatedContent(modifier: Modifier = Modifier) {
    ComposeAnimatedContent(
        targetState = this,
        contentKey = { it::class },
        transitionSpec = { crossFade },
        label = "animatedComposableContent",
        modifier = modifier,
    ) { shown ->
        shown.Content(modifier = Modifier.fillMaxSize())
    }
}
