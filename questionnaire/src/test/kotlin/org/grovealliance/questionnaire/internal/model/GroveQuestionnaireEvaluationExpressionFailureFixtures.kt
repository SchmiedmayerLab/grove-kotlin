//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

/**
 * Expression failures for tests, with every field defaulted: a failing questionnaire-level expression.
 */
internal object GroveQuestionnaireEvaluationExpressionFailureFixtures {

    fun create(
        taskId: String? = null,
        expression: String = "expression",
        reason: String = "reason",
    ): GroveQuestionnaireEvaluation.ExpressionFailure = GroveQuestionnaireEvaluation.ExpressionFailure(
        taskId = taskId,
        expression = expression,
        reason = reason,
    )
}
