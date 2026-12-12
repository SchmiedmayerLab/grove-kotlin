//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

/**
 * Question positions for tests, with every field defaulted: the first of one question.
 */
internal object GroveQuestionnaireEvaluationPositionFixtures {

    fun create(
        number: Int = 1,
        total: Int = 1,
    ): GroveQuestionnaireEvaluation.Position = GroveQuestionnaireEvaluation.Position(
        number = number,
        total = total,
    )
}
