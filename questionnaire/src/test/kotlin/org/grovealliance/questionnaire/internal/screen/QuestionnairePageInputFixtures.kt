//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.screen

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaire
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireEvaluation
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireEvaluationFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireSectionFixtures
import org.grovealliance.ui.ActionSink
import org.grovealliance.ui.ActionSource
import org.grovealliance.ui.EventSink
import org.grovealliance.ui.EventSourceFlow
import org.grovealliance.ui.StringResource

/**
 * Questionnaire page inputs for tests, with every field defaulted: the first page of a one-section
 * questionnaire, before any attempt to move on or submit, with nothing typed, whose actions are dropped.
 */
internal object QuestionnairePageInputFixtures {

    @Suppress("detekt:LongParameterList")
    fun create(
        section: GroveQuestionnaire.Section = GroveQuestionnaireSectionFixtures.create(),
        pageIndex: Int = 0,
        evaluation: StateFlow<GroveQuestionnaireEvaluation> = MutableStateFlow(GroveQuestionnaireEvaluationFixtures.create()),
        continueAttempted: StateFlow<Boolean> = MutableStateFlow(false),
        isSubmitting: StateFlow<Boolean> = MutableStateFlow(false),
        entries: StateFlow<Map<String, QuestionnaireEntry>> = MutableStateFlow(emptyMap()),
        announcements: EventSourceFlow<StringResource> = EventSink<StringResource>().source(),
        scope: CoroutineScope = CoroutineScope(UnconfinedTestDispatcher()),
        actionSink: ActionSink<QuestionnaireAction> = ActionSource<QuestionnaireAction>().sink(),
    ): QuestionnairePageInput = QuestionnairePageInput(
        section = section,
        pageIndex = pageIndex,
        evaluation = evaluation,
        continueAttempted = continueAttempted,
        isSubmitting = isSubmitting,
        entries = entries,
        announcements = announcements,
        scope = scope,
        actionSink = actionSink,
    )
}
