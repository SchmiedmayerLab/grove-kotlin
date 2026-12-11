//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.ui.questionnaire.internal

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection

/**
 * Fades the content out towards its end edge over [width] while [visible] returns `true`.
 */
internal fun Modifier.endFadingEdge(
    width: Dp,
    visible: () -> Boolean,
): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        if (!visible()) return@drawWithContent
        val fade = width.toPx().coerceAtMost(size.width)
        val isRtl = layoutDirection == LayoutDirection.Rtl
        val start = if (isRtl) fade else size.width - fade
        val end = if (isRtl) 0f else size.width
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Black,
                    Color.Transparent,
                ),
                startX = start,
                endX = end,
            ),
            blendMode = BlendMode.DstIn,
        )
    }
