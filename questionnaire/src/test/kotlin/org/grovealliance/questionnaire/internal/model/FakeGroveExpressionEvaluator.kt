//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

/**
 * A [GroveExpressionEvaluator] answering with results set per expression. Without one, a boolean
 * expression comes out empty and a value expression gives nothing.
 */
internal class FakeGroveExpressionEvaluator : GroveExpressionEvaluator {
    private val booleans = mutableMapOf<String, (
        GroveQuestionnaireAnswers,
    ) -> Result<GroveExpressionEvaluator.Outcome>>()
    private val values = mutableMapOf<String, (GroveQuestionnaireAnswers) -> Result<GroveAnswerValue?>>()
    private val initialValues = mutableMapOf<String, Result<GroveAnswerValue?>>()

    /**
     * How many boolean expressions have been evaluated.
     */
    var booleanEvaluations: Int = 0
        private set

    /**
     * Makes the boolean [expression] come out as [result] gives for the answers.
     */
    fun setBoolean(
        expression: String,
        result: (GroveQuestionnaireAnswers) -> Result<GroveExpressionEvaluator.Outcome>,
    ) {
        booleans[expression] = result
    }

    /**
     * Makes the value [expression] give what [result] gives for the answers.
     */
    fun setValue(
        expression: String,
        result: (GroveQuestionnaireAnswers) -> Result<GroveAnswerValue?>,
    ) {
        values[expression] = result
    }

    /**
     * Makes the initial value [expression] give [result].
     */
    fun setInitialValue(
        expression: String,
        result: Result<GroveAnswerValue?>,
    ) {
        initialValues[expression] = result
    }

    override fun evaluateBoolean(
        expression: String,
        scope: GroveExpressionEvaluator.Scope,
        answers: GroveQuestionnaireAnswers,
    ): Result<GroveExpressionEvaluator.Outcome> {
        booleanEvaluations += 1
        return booleans[expression]?.invoke(answers) ?: Result.success(GroveExpressionEvaluator.Outcome.Empty)
    }

    override fun evaluateValue(
        expression: String,
        task: GroveQuestionnaireTask,
        answers: GroveQuestionnaireAnswers,
    ): Result<GroveAnswerValue?> = values[expression]?.invoke(answers) ?: Result.success(null)

    override fun evaluateInitialValue(
        expression: String,
        task: GroveQuestionnaireTask,
    ): Result<GroveAnswerValue?> = initialValues[expression] ?: Result.success(null)
}
