//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import org.grovealliance.ui.theme.Colors
import org.grovealliance.ui.theme.GroveShapes
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.TextStyles
import org.grovealliance.ui.theme.ThemePreviews
import kotlin.math.abs

/**
 * A wheel choosing one of its [labels] by index: it snaps to the value in its middle and ticks on every
 * value it passes; tapping a value scrolls to it.
 *
 * @param title shown above the wheel and read as its name, if any
 * @param isLooping whether the wheel wraps around from its last value to its first
 * @param selection the index the wheel starts on, read when it appears
 * @param onSelectionChange called with the index whenever the wheel settles on another value
 */
data class WheelPicker(
    val title: String?,
    val labels: List<String>,
    val isLooping: Boolean,
    val selection: StateFlow<Int>,
    val onSelectionChange: (Int) -> Unit,
) : ComposableContent {

    @Composable
    override fun Content(modifier: Modifier) {
        val selected by selection.collectAsStateWithLifecycle()

        WheelPickerComposable(
            modifier = modifier,
            title = title,
            labels = labels,
            isLooping = isLooping,
            selection = selected,
            onSelectionChange = onSelectionChange,
        )
    }
}

/**
 * The composable form of [WheelPicker].
 */
@Composable
fun WheelPickerComposable(
    title: String?,
    labels: List<String>,
    isLooping: Boolean,
    selection: Int,
    onSelectionChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    require(labels.isNotEmpty()) { "A wheel needs at least one value" }
    val count = labels.size
    val state = rememberWheelState(
        count = count,
        isLooping = isLooping,
        selected = selection,
    )
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val rowHeight = with(LocalDensity.current) { WheelPickerDefaults.ROW_HEIGHT.toPx() }
    val onChange by rememberUpdatedState(onSelectionChange)
    val textStyle = TextStyles.titleLarge
    val textColor = Colors.onSurface
    val selected = labels[state.selectedIndex(count = count, rowHeight = rowHeight)]

    LaunchedEffect(state, rowHeight) {
        snapshotFlow { state.centerIndex(rowHeight = rowHeight) }
            .drop(1)
            .collect { haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick) }
    }
    LaunchedEffect(state, rowHeight, count) {
        snapshotFlow { state.selectedIndex(count = count, rowHeight = rowHeight) }
            .distinctUntilChanged()
            .drop(1)
            .collect { onChange(it) }
    }

    Column(
        modifier = modifier
            .background(
                color = Colors.surfaceContainerLowest,
                shape = GroveShapes.large,
            )
            .padding(Spacings.small)
            .semantics {
                title?.let { contentDescription = it }
                stateDescription = selected
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        title?.let {
            Text(
                text = it,
                style = TextStyles.bodyMedium,
                color = Colors.onSurfaceVariant,
            )
        }
        Box(
            modifier = Modifier.height(WheelPickerDefaults.ROW_HEIGHT * WheelPickerDefaults.VISIBLE_ROWS),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacings.small)
                    .height(WheelPickerDefaults.ROW_HEIGHT)
                    .background(
                        color = Colors.surfaceContainerHigh,
                        shape = GroveShapes.medium,
                    ),
            )
            LazyColumn(
                state = state,
                flingBehavior = rememberSnapFlingBehavior(
                    lazyListState = state,
                    snapPosition = SnapPosition.Center,
                ),
                contentPadding = PaddingValues(vertical = WheelPickerDefaults.ROW_HEIGHT * (WheelPickerDefaults.VISIBLE_ROWS / 2)),
                modifier = Modifier
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to Color.Transparent,
                                WheelPickerDefaults.FADE_EXTENT to Color.Black,
                                1f - WheelPickerDefaults.FADE_EXTENT to Color.Black,
                                1f to Color.Transparent,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                items(count = if (isLooping) count * WheelPickerDefaults.LOOPS else count) { index ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(WheelPickerDefaults.ROW_HEIGHT)
                            .clickable(
                                interactionSource = null,
                                indication = null,
                                role = Role.Button,
                            ) { scope.launch { state.animateScrollToItem(index) } },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            modifier = Modifier.graphicsLayer {
                                val scale = state.scaleOf(index = index)
                                scaleX = scale
                                scaleY = scale
                            },
                            text = labels[index % count],
                            style = textStyle,
                            color = textColor,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberWheelState(
    count: Int,
    isLooping: Boolean,
    selected: Int,
): LazyListState {
    val index = selected.coerceIn(0, count - 1)
    return rememberLazyListState(
        initialFirstVisibleItemIndex = if (isLooping) count * (WheelPickerDefaults.LOOPS / 2) + index else index,
    )
}

private fun LazyListState.centerIndex(rowHeight: Float): Int =
    firstVisibleItemIndex + if (firstVisibleItemScrollOffset > rowHeight / 2) 1 else 0

private fun LazyListState.selectedIndex(
    count: Int,
    rowHeight: Float,
): Int = (centerIndex(rowHeight = rowHeight) % count).coerceIn(0, count - 1)

private fun LazyListState.scaleOf(index: Int): Float {
    val item = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index } ?: return WheelPickerDefaults.MIN_SCALE
    val center = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2f
    val rows = abs(item.offset + item.size / 2f - center) / item.size
    return 1f - (1f - WheelPickerDefaults.MIN_SCALE) * (rows / (WheelPickerDefaults.VISIBLE_ROWS / 2)).coerceAtMost(1f)
}

private object WheelPickerDefaults {
    const val LOOPS = 1000
    const val VISIBLE_ROWS = 3
    const val MIN_SCALE = 0.75f
    const val FADE_EXTENT = 0.3f
    val ROW_HEIGHT = 40.dp
}

private class WheelPickerPreviewProvider : PreviewParameterProvider<WheelPicker> {
    private val base = WheelPicker(
        title = "Inches",
        labels = listOf("0 in", "3 in", "6 in", "9 in"),
        isLooping = true,
        selection = MutableStateFlow(2),
        onSelectionChange = {},
    )

    override val values = sequenceOf(
        base,
        base.copy(
            title = null,
            isLooping = false,
            selection = MutableStateFlow(0),
        ),
    )
}

@ThemePreviews
@Composable
private fun Preview(
    @PreviewParameter(WheelPickerPreviewProvider::class) content: WheelPicker,
) {
    GroveTheme { content.Content() }
}
