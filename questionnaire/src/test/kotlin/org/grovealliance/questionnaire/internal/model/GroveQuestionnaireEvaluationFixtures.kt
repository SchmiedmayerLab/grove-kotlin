//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

/**
 * Evaluations for tests, with every field defaulted: every task asked and settled, all answers
 * accepted and no failures.
 */
internal object GroveQuestionnaireEvaluationFixtures {

    fun create(
        questionnaire: GroveQuestionnaire = GroveQuestionnaireFixtures.create(),
        answers: GroveQuestionnaireAnswers = GroveQuestionnaireAnswersFixtures.create(),
        enabledTaskIds: Set<String> = questionnaire.tasks.map { it.id }.toSet(),
        settledTaskIds: Set<String> = questionnaire.tasks.map { it.id }.toSet(),
        validations: Map<String, GroveAnswerValidation> = emptyMap(),
        expressionFailures: List<GroveQuestionnaireEvaluation.ExpressionFailure> = emptyList(),
    ): GroveQuestionnaireEvaluation = GroveQuestionnaireEvaluation(
        questionnaire = questionnaire,
        answers = answers,
        enabledTaskIds = enabledTaskIds,
        settledTaskIds = settledTaskIds,
        validations = validations,
        expressionFailures = expressionFailures,
    )
}
