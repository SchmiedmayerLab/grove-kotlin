//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

/**
 * Expression scopes for tests, one per kind of scope.
 */
internal object GroveExpressionScopeFixtures {

    fun createQuestionnaire(): GroveExpressionEvaluator.Scope.Questionnaire = GroveExpressionEvaluator.Scope.Questionnaire

    fun createItem(taskId: String = "task"): GroveExpressionEvaluator.Scope.Item = GroveExpressionEvaluator.Scope.Item(taskId = taskId)

    fun createAnswer(taskId: String = "task"): GroveExpressionEvaluator.Scope.Answer =
        GroveExpressionEvaluator.Scope.Answer(taskId = taskId)
}
