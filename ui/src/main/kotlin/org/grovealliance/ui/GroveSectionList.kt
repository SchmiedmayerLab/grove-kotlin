//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.launch
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.ThemePreviews

/**
 * The [sections] in one lazy list, in their given order, set apart from each other. Sections
 * adding no items take no space. The list scrolls on the [events] it receives.
 *
 * @param sections the sections, top to bottom
 * @param events requests to scroll the list, or `null` when nothing scrolls it from outside
 * @param dismissesKeyboardOnDrag whether dragging the list clears the focus while it lies within the
 * list, which hides the keyboard; the list's own scrolling on [events] leaves the focus where it is
 */
data class GroveSectionList(
    val sections: List<GroveSection>,
    val events: EventSourceFlow<Event>? = null,
    val dismissesKeyboardOnDrag: Boolean = false,
) : ComposableContent {

    /**
     * A request to scroll the list, carried out with an animation once the list has laid out its
     * latest items. A target already on screen is eased into place; one further away is jumped
     * towards.
     */
    sealed interface Event {
        /**
         * Brings the item with [key] to the top of the list. Section items are keyed
         * `section-title`, `section-element`, `section-card-row` and `section-footer`, after the
         * keys given to sections, elements and rows. An unknown key leaves the list where it is.
         *
         * @param key the item's key
         */
        data class ScrollTo(val key: String) : Event

        /**
         * Brings the item at [index] to the top of the list, counting every item of every section
         * and the gaps between sections. An index beyond the end scrolls to the last item.
         *
         * @param index the item's position
         */
        data class ScrollToIndex(val index: Int) : Event

        /**
         * Scrolls back to the start of the list.
         */
        data object ScrollToTop : Event

        /**
         * Scrolls to the end of the list.
         */
        data object ScrollToBottom : Event
    }

    @Composable
    override fun Content(modifier: Modifier) {
        val state = rememberLazyListState()
        val shown = sections.filterNot { it.isEmpty }
        val sectionItems = shown.map { it.items() }

        var holdsFocus by remember { mutableStateOf(false) }

        if (dismissesKeyboardOnDrag) {
            val focusManager = LocalFocusManager.current
            LaunchedEffect(state) {
                state.interactionSource.interactions
                    .filterIsInstance<DragInteraction.Start>()
                    .filter { holdsFocus }
                    .collect { focusManager.clearFocus() }
            }
        }

        events?.let { flow ->
            val scope = rememberCoroutineScope()
            val latest by rememberUpdatedState(this)
            ConsumeEvents(eventFlow = flow) { event ->
                scope.launch { latest.scroll(state = state, event = event) }
            }
        }

        LazyColumn(
            modifier = if (dismissesKeyboardOnDrag) {
                modifier.onFocusChanged { holdsFocus = it.hasFocus }
            } else {
                modifier
            },
            state = state,
            contentPadding = PaddingValues(Spacings.medium),
        ) {
            sectionItems.forEachIndexed { index, items ->
                if (index > 0) {
                    item(key = gapKey(shown[index])) { VerticalSpacer(height = Spacings.large) }
                }
                items()
            }
        }
    }

    /**
     * The position of the item with [key] in the list, or `null` when there is none.
     */
    internal fun indexOf(key: String): Int? = itemKeys().indexOf(key).takeIf { it >= 0 }

    private fun itemKeys(): List<String> = buildList {
        sections.filterNot { it.isEmpty }.forEachIndexed { index, section ->
            if (index > 0) add(gapKey(section))
            addAll(section.itemKeys())
        }
    }

    private suspend fun scroll(
        state: LazyListState,
        event: Event,
    ) {
        // Lets an item added together with the request be laid out before looking for it.
        withFrameNanos { }
        val lastIndex = (state.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
        val target = when (event) {
            is Event.ScrollTo -> indexOf(event.key)
            is Event.ScrollToIndex -> event.index.coerceIn(0, lastIndex)
            Event.ScrollToTop -> 0
            Event.ScrollToBottom -> lastIndex
        }
        target?.let { animateScroll(state = state, index = it) }
    }

    private suspend fun animateScroll(
        state: LazyListState,
        index: Int,
    ) {
        val visible = state.layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
        if (visible == null) {
            state.animateScrollToItem(index = index)
        } else {
            state.animateScrollBy(
                value = visible.offset.toFloat(),
                animationSpec = tween(durationMillis = SCROLL_DURATION_MILLIS, easing = FastOutSlowInEasing),
            )
        }
    }

    private fun gapKey(section: GroveSection): String = "${section.key}-gap"

    private companion object {
        const val SCROLL_DURATION_MILLIS = 300
    }
}

private class GroveSectionListPreviewProvider : PreviewParameterProvider<GroveSectionList> {
    private val row = CardRow(
        key = "row",
        content = ItemDisplayRow(
            leadingImage = null,
            label = StringResource("Version"),
            value = StringResource("1.0.0"),
            showArrow = false,
        ),
    )
    override val values = sequenceOf(
        groveSectionList {
            section(key = "app") {
                title("App")
                card(key = "info") { row(row) }
            }
            section(key = "support") {
                title("Support")
                card(key = "info") { row(row) }
                footer("Reach out any time.")
            }
        },
    )
}

@ThemePreviews
@Composable
private fun Preview(@PreviewParameter(GroveSectionListPreviewProvider::class) list: GroveSectionList) {
    GroveTheme { list.Content() }
}
