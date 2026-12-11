//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

/**
 * Enable conditions for tests, one per kind of condition.
 */
internal object GroveEnableConditionFixtures {

    fun createNot(
        condition: GroveEnableCondition = createHasAnswer(),
    ): GroveEnableCondition.Not = GroveEnableCondition.Not(condition = condition)

    fun createAny(
        conditions: Set<GroveEnableCondition> = setOf(createHasAnswer()),
    ): GroveEnableCondition.Any = GroveEnableCondition.Any(conditions = conditions)

    fun createAll(
        conditions: Set<GroveEnableCondition> = setOf(createHasAnswer()),
    ): GroveEnableCondition.All = GroveEnableCondition.All(conditions = conditions)

    fun createHasAnswer(taskId: String = "task"): GroveEnableCondition.HasAnswer = GroveEnableCondition.HasAnswer(taskId = taskId)

    fun createMissingAnswer(taskId: String = "task"): GroveEnableCondition.MissingAnswer =
        GroveEnableCondition.MissingAnswer(taskId = taskId)

    fun createComparison(
        taskId: String = "task",
        operator: GroveEnableCondition.Operator = GroveEnableCondition.Operator.Equal,
        value: GroveEnableCondition.Value = GroveEnableConditionValueFixtures.createYesNo(),
    ): GroveEnableCondition.Comparison = GroveEnableCondition.Comparison(taskId = taskId, operator = operator, value = value)

    fun createExpression(expression: String = "true"): GroveEnableCondition.Expression =
        GroveEnableCondition.Expression(expression = expression)
}
