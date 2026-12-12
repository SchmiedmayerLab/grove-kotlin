//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.sample.app

import androidx.lifecycle.ViewModel
import org.grovealliance.ui.GroveScaffoldState
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.mutableScaffoldState

class SampleAppViewModel : ViewModel() {
    private val scaffoldState = mutableScaffoldState()

    val screen = SampleAppScreen(
        scaffoldState = scaffoldState.asScaffoldState(),
        onMessage = { message -> scaffoldState.showToast(message = message) },
    )
}

data class SampleAppScreen(
    val scaffoldState: GroveScaffoldState,
    val onMessage: (StringResource) -> Unit,
)
