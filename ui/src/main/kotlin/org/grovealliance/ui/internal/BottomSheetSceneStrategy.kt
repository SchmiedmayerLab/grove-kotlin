//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.ui.internal

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.scene.OverlayScene
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import org.grovealliance.ui.BottomSheetComposableContent

/**
 * Presents the top entry of the back stack in a bottom sheet above the entries beneath it, when
 * its metadata marks it for one. Dismissing the sheet goes back.
 */
internal class BottomSheetSceneStrategy<T : Any> : SceneStrategy<T> {
    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
        val entry = entries.lastOrNull() ?: return null
        if (!BottomSheetEntryMetadata.isSheet(entry.metadata)) return null
        return BottomSheetScene(
            entry = entry,
            underlay = entries.dropLast(1),
            onDismiss = onBack,
        )
    }
}

/**
 * A scene showing [entry] in a bottom sheet drawn over the [underlay] entries.
 */
internal data class BottomSheetScene<T : Any>(
    val entry: NavEntry<T>,
    val underlay: List<NavEntry<T>>,
    val onDismiss: () -> Unit,
) : OverlayScene<T> {
    override val key: Any = entry.contentKey
    override val entries: List<NavEntry<T>> = listOf(entry)
    override val previousEntries: List<NavEntry<T>> = underlay
    override val overlaidEntries: List<NavEntry<T>> = underlay
    private val sheet = NavigationSheet(
        entry = entry,
        onDismiss = onDismiss,
    )
    override val content: @Composable () -> Unit = { sheet.Sheet(modifier = Modifier) }
}

/**
 * A navigation entry presented in a fully expanded, dismissible sheet without a drag handle,
 * keeping the entry's own scope.
 */
@Immutable
internal data class NavigationSheet<T : Any>(
    val entry: NavEntry<T>,
    override val onDismiss: () -> Unit,
) : BottomSheetComposableContent {
    override val skipPartiallyExpanded: Boolean = true
    override val dragHandle: (@Composable () -> Unit)? = null

    @Composable
    override fun Content(modifier: Modifier) {
        Box(modifier = modifier.fillMaxWidth().fillMaxHeight()) { entry.Content() }
    }
}

/**
 * The navigation entry metadata marking an entry for presentation in a bottom sheet.
 */
@PublishedApi
internal object BottomSheetEntryMetadata {
    private const val KEY = "org.grovealliance.ui.bottomSheet"

    /**
     * The metadata to add to an entry shown in a bottom sheet.
     */
    fun metadata(): Map<String, Any> = mapOf(KEY to true)

    /**
     * Whether [metadata] marks its entry for a bottom sheet.
     */
    fun isSheet(metadata: Map<String, Any>): Boolean = metadata[KEY] == true
}
