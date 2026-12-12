//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

/**
 * Question counts for tests, with every field defaulted: nothing answered of one question.
 */
internal object GroveQuestionnaireEvaluationQuestionCountFixtures {

    fun create(
        answered: Int = 0,
        total: Int = 1,
    ): GroveQuestionnaireEvaluation.QuestionCount = GroveQuestionnaireEvaluation.QuestionCount(
        answered = answered,
        total = total,
    )
}
