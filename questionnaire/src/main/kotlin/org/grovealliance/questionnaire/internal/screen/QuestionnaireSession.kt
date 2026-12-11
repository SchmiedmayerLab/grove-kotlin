//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//
package org.grovealliance.questionnaire.internal.screen

import kotlinx.coroutines.flow.MutableStateFlow
import org.grovealliance.questionnaire.internal.model.GroveExpressionEvaluator
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaire
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireAnswers
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireEvaluation

/**
 * A questionnaire being answered: the [evaluation] of its answers and the [section] shown, with what
 * was typed or picked on its cards ([entries], by task id).
 */
internal data class QuestionnaireSession(
    val expressions: GroveExpressionEvaluator,
    val initialAnswers: GroveQuestionnaireAnswers,
    val evaluation: MutableStateFlow<GroveQuestionnaireEvaluation>,
    val section: GroveQuestionnaire.Section,
    val continueAttempted: MutableStateFlow<Boolean> = MutableStateFlow(false),
    val isSubmitting: MutableStateFlow<Boolean> = MutableStateFlow(false),
    val entries: MutableStateFlow<Map<String, QuestionnaireEntry>> = MutableStateFlow(emptyMap()),
) {

    /**
     * This session showing [section], with nothing yet attempted or typed on it.
     */
    fun showing(section: GroveQuestionnaire.Section): QuestionnaireSession = copy(
        section = section,
        continueAttempted = MutableStateFlow(false),
        entries = MutableStateFlow(emptyMap()),
    )

    /**
     * The questionnaire being answered.
     */
    val questionnaire: GroveQuestionnaire get() = evaluation.value.questionnaire
}
