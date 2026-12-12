//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.screen

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaire
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireEvaluation
import org.grovealliance.ui.ActionSink
import org.grovealliance.ui.EventSourceFlow
import org.grovealliance.ui.StringResource

/**
 * What a questionnaire page is made from.
 *
 * @param pageIndex the page's position among the pages visited, from 0
 * @param entries what was typed or picked on the page's cards, by task id
 * @param announcements the messages accessibility services read out
 */
internal data class QuestionnairePageInput(
    val section: GroveQuestionnaire.Section,
    val pageIndex: Int,
    val evaluation: StateFlow<GroveQuestionnaireEvaluation>,
    val continueAttempted: StateFlow<Boolean>,
    val isSubmitting: StateFlow<Boolean>,
    val entries: StateFlow<Map<String, QuestionnaireEntry>>,
    val announcements: EventSourceFlow<StringResource>,
    val scope: CoroutineScope,
    val actionSink: ActionSink<QuestionnaireAction>,
)
