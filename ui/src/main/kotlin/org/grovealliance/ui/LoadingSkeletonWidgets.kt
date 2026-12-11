//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.ui

import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import kotlinx.coroutines.launch
import org.grovealliance.ui.theme.Colors
import org.grovealliance.ui.theme.GroveShapes
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Sizes
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.TextStyles
import org.grovealliance.ui.theme.ThemePreviews
import kotlin.math.PI
import kotlin.math.cos

/**
 * Pulsing parts to build loading skeletons from: blocks and text lines in a container colour, placed
 * on the same cards and sections as the content they stand in for.
 */
object LoadingSkeletonWidgets {
    private const val GLOW_DURATION_MILLIS = 2400
    private const val GLOW_MAX_ALPHA = 0.025f
    private const val FULL_TURN_RADIANS = 2f * PI.toFloat()
    private val GlowColor = Color.White

    /**
     * A block clipped to [shape], holding other skeleton parts in [content].
     */
    @Composable
    fun Block(
        modifier: Modifier = Modifier,
        shape: Shape = GroveShapes.small,
        contentAlignment: Alignment = Alignment.TopStart,
        content: @Composable BoxScope.() -> Unit,
    ) {
        Box(
            modifier = modifier
                .clip(shape)
                .skeletonBackground(),
            contentAlignment = contentAlignment,
            content = content,
        )
    }

    /**
     * A block of [size].
     */
    @Composable
    fun Block(
        size: DpSize,
        modifier: Modifier = Modifier,
        shape: Shape = GroveShapes.small,
    ) {
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .skeletonBackground(),
        )
    }

    /**
     * A block as wide as the available width and [height] high.
     */
    @Composable
    fun Block(
        height: Dp,
        modifier: Modifier = Modifier,
        shape: Shape = GroveShapes.small,
    ) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(height)
                .clip(shape)
                .skeletonBackground(),
        )
    }

    /**
     * A line of text in [style], [fraction] of the available width wide: a bar as high as the font
     * size, centred in the style's line height.
     */
    @Composable
    fun Text(
        style: TextStyle,
        modifier: Modifier = Modifier,
        fraction: Float = 1f,
    ) {
        val density = LocalDensity.current
        val fontSize = with(density) { style.fontSize.toDp() }
        val lineHeight = when {
            style.lineHeight.isSp -> with(density) { style.lineHeight.toDp() }
            style.lineHeight.isEm -> fontSize * style.lineHeight.value
            else -> fontSize
        }
        Box(
            modifier = modifier
                .height(lineHeight)
                .fillMaxWidth(fraction),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(fontSize)
                    .clip(GroveShapes.small)
                    .skeletonBackground(),
            )
        }
    }

    @Composable
    private fun Modifier.skeletonBackground(): Modifier =
        this then SkeletonBackgroundElement(color = Colors.surfaceContainerHigh)

    private data class SkeletonBackgroundElement(
        private val color: Color,
    ) : ModifierNodeElement<SkeletonBackgroundNode>() {

        override fun create() = SkeletonBackgroundNode(color = color)

        override fun update(node: SkeletonBackgroundNode) {
            node.color = color
            node.invalidateDraw()
        }

        override fun InspectorInfo.inspectableProperties() {
            name = "skeletonBackground"
        }
    }

    private class SkeletonBackgroundNode(
        var color: Color,
    ) : Modifier.Node(), DrawModifierNode {
        private var frameMillis = 0L

        override fun onAttach() {
            coroutineScope.launch {
                while (true) {
                    withInfiniteAnimationFrameMillis { frameMillis = it }
                    invalidateDraw()
                }
            }
        }

        override fun ContentDrawScope.draw() {
            drawRect(color = color)
            val progress = (frameMillis % GLOW_DURATION_MILLIS) / GLOW_DURATION_MILLIS.toFloat()
            val intensity = (1f - cos(FULL_TURN_RADIANS * progress)) / 2f
            drawRect(
                color = GlowColor,
                alpha = GLOW_MAX_ALPHA * intensity,
            )
            drawContent()
        }
    }
}

private const val PREVIEW_TITLE_FRACTION = 0.4f
private const val PREVIEW_LAST_LINE_FRACTION = 0.6f

@ThemePreviews
@Composable
private fun Preview() {
    GroveTheme {
        GroveCard(modifier = Modifier.padding(Spacings.medium)) {
            Column(
                modifier = Modifier.padding(Spacings.medium),
                verticalArrangement = Arrangement.spacedBy(Spacings.small),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Spacings.small),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LoadingSkeletonWidgets.Block(
                        size = DpSize(
                            width = Sizes.Icon.small,
                            height = Sizes.Icon.small,
                        ),
                    )
                    LoadingSkeletonWidgets.Text(
                        style = TextStyles.titleMedium,
                        fraction = PREVIEW_TITLE_FRACTION,
                    )
                }
                LoadingSkeletonWidgets.Text(style = TextStyles.bodyMedium)
                LoadingSkeletonWidgets.Text(
                    style = TextStyles.bodyMedium,
                    fraction = PREVIEW_LAST_LINE_FRACTION,
                )
            }
        }
    }
}
