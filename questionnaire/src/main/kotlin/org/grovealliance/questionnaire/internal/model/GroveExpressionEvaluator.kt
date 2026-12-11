//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

/**
 * Evaluates the expressions of one questionnaire (enable expressions, calculated values,
 * constraints and initial values) against its answers. Never throws: an expression that cannot be
 * evaluated gives a failure.
 */
internal interface GroveExpressionEvaluator {

    /**
     * What the boolean [expression] comes out as in [scope], given [answers].
     */
    fun evaluateBoolean(
        expression: String,
        scope: Scope,
        answers: GroveQuestionnaireAnswers,
    ): Result<Outcome>

    /**
     * The answer [expression] gives [task] for [answers], `null` when it gives nothing.
     */
    fun evaluateValue(
        expression: String,
        task: GroveQuestionnaireTask,
        answers: GroveQuestionnaireAnswers,
    ): Result<GroveAnswerValue?>

    /**
     * The answer the initial value [expression] gives [task], `null` when it gives nothing.
     */
    fun evaluateInitialValue(
        expression: String,
        task: GroveQuestionnaireTask,
    ): Result<GroveAnswerValue?>

    /**
     * What an expression is evaluated against.
     */
    sealed interface Scope {

        /**
         * An expression of the questionnaire itself.
         */
        data object Questionnaire : Scope

        /**
         * An expression of the task with [taskId], such as its enable expression or calculated value.
         */
        data class Item(val taskId: String) : Scope

        /**
         * A rule about the answers of the task with [taskId], evaluated against those answers.
         */
        data class Answer(val taskId: String) : Scope
    }

    /**
     * What a boolean expression comes out as: [Empty] when it had nothing to evaluate over, which is
     * neither true nor false.
     */
    enum class Outcome {
        True,
        False,
        Empty,
    }
}
