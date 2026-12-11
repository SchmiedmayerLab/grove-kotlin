//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.sample.app.questionnaire

import androidx.lifecycle.ViewModel
import org.grovealliance.sample.app.NavigationEvent
import org.grovealliance.sample.app.Navigator

class QuestionnaireSampleViewModel(
    private val navigator: Navigator,
) : ViewModel() {

    val screen = QuestionnaireSampleLayout(
        questionnaireId = "showcase+en-US",
        onDismiss = ::dismiss,
    )

    private fun dismiss() {
        navigator.navigateTo(NavigationEvent.PopBackStack)
    }
}
