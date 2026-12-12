//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

/**
 * Progress for tests, with every field defaulted: nothing done and one step remaining.
 */
internal object GroveQuestionnaireEvaluationProgressFixtures {

    fun create(
        completed: Int = 0,
        remaining: Int = 1,
    ): GroveQuestionnaireEvaluation.Progress = GroveQuestionnaireEvaluation.Progress(
        completed = completed,
        remaining = remaining,
    )
}
