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
import org.grovealliance.questionnaire.internal.model.GroveAnswerValue
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireEvaluation
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireEvaluationFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireTask
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireTaskFixtures
import org.grovealliance.ui.DialogComposableContent

/**
 * Question card inputs for tests, with every field defaulted: a yes/no task, before any attempt to
 * move on, with nothing typed, whose answers, entries and dialogs are dropped.
 */
internal object QuestionnaireCardInputFixtures {

    fun create(
        task: GroveQuestionnaireTask = GroveQuestionnaireTaskFixtures.create(),
        evaluation: StateFlow<GroveQuestionnaireEvaluation> = MutableStateFlow(GroveQuestionnaireEvaluationFixtures.create()),
        continueAttempted: StateFlow<Boolean> = MutableStateFlow(false),
        entry: StateFlow<QuestionnaireEntry?> = MutableStateFlow(null),
        hasNextField: StateFlow<Boolean> = MutableStateFlow(false),
        scope: CoroutineScope = CoroutineScope(UnconfinedTestDispatcher()),
        onAnswer: (GroveAnswerValue?) -> Unit = {},
        onEntry: (QuestionnaireEntry) -> Unit = {},
        onTypingFinished: () -> Unit = {},
        showDialog: (DialogComposableContent) -> Unit = {},
    ): QuestionnaireCardInput = QuestionnaireCardInput(
        task = task,
        evaluation = evaluation,
        continueAttempted = continueAttempted,
        entry = entry,
        hasNextField = hasNextField,
        scope = scope,
        onAnswer = onAnswer,
        onEntry = onEntry,
        onTypingFinished = onTypingFinished,
        showDialog = showDialog,
    )
}
