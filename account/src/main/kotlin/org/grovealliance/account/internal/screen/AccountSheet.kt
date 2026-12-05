//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.account.internal.screen

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import org.grovealliance.ui.BottomSheetComposableContent
import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.GroveScaffold
import org.grovealliance.ui.GroveScaffoldState
import org.grovealliance.ui.OnActionVoid
import org.grovealliance.ui.horizontalSlideBackward
import org.grovealliance.ui.horizontalSlideForward

/**
 * Base bottom sheet for account screens, showing the last of a stack of [pages].
 *
 * A page pushed onto the stack slides in from the trailing edge and a page popped off it slides
 * back out, so nested account screens stay within one sheet. Going back while more than one page
 * is stacked calls [onBack].
 *
 * @param scaffoldState Drives the app bar, toasts, and dialogs of every page.
 * @param pages The stacked pages, the one shown last.
 * @param onBack Called to leave the shown page when another page is stacked below it.
 * @param onDismiss Called when the sheet is dismissed.
 * @param draggable Whether the sheet can be dismissed by dragging. Defaults to `true`.
 */
internal data class AccountSheet(
    val scaffoldState: GroveScaffoldState,
    val pages: StateFlow<List<Page>>,
    val onBack: OnActionVoid,
    override val onDismiss: OnActionVoid,
    private val draggable: Boolean = true,
) : BottomSheetComposableContent {

    override val isDraggable: Boolean get() = draggable

    override val onConfirmSheetState: (BottomSheetComposableContent.State) -> Boolean
        get() = { state ->
            if (!isDraggable) {
                state == BottomSheetComposableContent.State.Expanded
            } else {
                true
            }
        }

    @Composable
    override fun Content(modifier: Modifier) {
        GroveScaffold(
            state = scaffoldState,
            content = {
                val pages by pages.collectAsStateWithLifecycle()
                BackHandler(enabled = pages.size > 1, onBack = onBack)
                pages.lastOrNull()?.let { shown ->
                    AnimatedContent(
                        targetState = StackedPage(
                            page = shown,
                            depth = pages.size,
                        ),
                        contentKey = { it.page.key },
                        transitionSpec = {
                            if (targetState.depth > initialState.depth) horizontalSlideForward else horizontalSlideBackward
                        },
                        label = "accountSheetPage",
                        modifier = Modifier.fillMaxSize(),
                    ) { stacked ->
                        Box(modifier = Modifier.fillMaxSize()) {
                            val layout by stacked.page.layout.collectAsStateWithLifecycle(initialValue = null)
                            layout?.Content(modifier = Modifier.fillMaxSize())
                        }
                    }
                }
            },
        )
    }

    /**
     * One screen of the sheet.
     *
     * @param key Identifies the page within its stack.
     * @param layout Emits the content to render as the page body.
     */
    data class Page(
        val key: String,
        val layout: Flow<ComposableContent>,
    )

    private data class StackedPage(
        val page: Page,
        val depth: Int,
    )
}
