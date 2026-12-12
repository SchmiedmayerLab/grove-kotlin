//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.sample.app

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import org.grovealliance.ui.EventSink
import org.grovealliance.ui.StringResource

class Navigator {
    private val eventsSink = EventSink<NavigationEvent>()

    val events = eventsSink.source()

    fun navigateTo(event: NavigationEvent) {
        eventsSink.push(event)
    }
}

sealed interface NavigationEvent {
    data object Health : NavigationEvent
    data object AccountLogin : NavigationEvent
    data object AccountOverview : NavigationEvent
    data object LicenseInformation : NavigationEvent
    data object Questionnaire : NavigationEvent
    data object PopBackStack : NavigationEvent
    data class ShowMessage(val message: StringResource) : NavigationEvent
    data object NavigateUp : NavigationEvent
}

@Serializable
sealed interface Routes : NavKey {
    @Serializable
    data object Home : Routes

    @Serializable
    data object Health : Routes

    @Serializable
    data object AccountLogin : Routes

    @Serializable
    data object AccountOverview : Routes

    @Serializable
    data object LicenseInformation : Routes

    @Serializable
    data object Questionnaire : Routes
}
