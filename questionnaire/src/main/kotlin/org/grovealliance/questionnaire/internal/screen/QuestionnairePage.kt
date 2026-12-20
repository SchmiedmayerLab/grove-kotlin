//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.screen

import kotlinx.coroutines.flow.StateFlow
import org.grovealliance.ui.GroveAppBar

/**
 * A questionnaire page: its [layout], [appBar], [scrollTo] bringing a task's card to the top, and
 * [reveal] moving the page forward to a task's card unless the participant already sees or passed it.
 */
internal data class QuestionnairePage(
    val layout: QuestionnaireAnsweringLayout,
    val appBar: StateFlow<GroveAppBar>,
    val scrollTo: (taskId: String) -> Unit,
    val reveal: (taskId: String) -> Unit,
)
