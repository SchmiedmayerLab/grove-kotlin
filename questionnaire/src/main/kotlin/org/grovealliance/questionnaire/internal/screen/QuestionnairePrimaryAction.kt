//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
import org.grovealliance.ui.AsyncTextButton
import org.grovealliance.ui.ComposableContent

/**
 * The button moving on from a page, following [button] as its title and state change.
 */
internal data class QuestionnairePrimaryAction(
    val button: StateFlow<AsyncTextButton>,
) : ComposableContent {

    @Composable
    override fun Content(modifier: Modifier) {
        val current by button.collectAsStateWithLifecycle()
        current.Content(modifier = modifier)
    }
}
