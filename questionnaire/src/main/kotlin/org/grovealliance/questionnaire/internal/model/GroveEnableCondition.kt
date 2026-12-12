//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

/**
 * When a task or group is shown, in terms of the answers to other tasks. Conditions are compared
 * by their [simplified] form.
 */
internal sealed interface GroveEnableCondition {

    /**
     * Holds when [condition] does not.
     */
    data class Not(val condition: GroveEnableCondition) : GroveEnableCondition

    /**
     * Holds when at least one of [conditions] does; never when there are none.
     */
    data class Any(val conditions: Set<GroveEnableCondition>) : GroveEnableCondition

    /**
     * Holds when every one of [conditions] does; always when there are none.
     */
    data class All(val conditions: Set<GroveEnableCondition>) : GroveEnableCondition

    /**
     * Holds when the task with [taskId] is answered.
     */
    data class HasAnswer(val taskId: String) : GroveEnableCondition

    /**
     * Holds when the task with [taskId] is not answered.
     */
    data class MissingAnswer(val taskId: String) : GroveEnableCondition

    /**
     * Holds when the answer to the task with [taskId] compares to [value] by [operator].
     */
    data class Comparison(
        val taskId: String,
        val operator: Operator,
        val value: Value,
    ) : GroveEnableCondition

    /**
     * Holds when the FHIRPath [expression] evaluates to true.
     */
    data class Expression(val expression: String) : GroveEnableCondition

    /**
     * How an answer is compared to a [Comparison]'s value.
     */
    enum class Operator {
        Equal,
        NotEqual,
        LessThan,
        GreaterThan,
        LessThanOrEqual,
        GreaterThanOrEqual,
    }

    /**
     * The value an answer is compared to.
     */
    sealed interface Value {

        data class YesNo(val value: Boolean) : Value

        data class Integer(val value: Long) : Value

        data class Decimal(val value: Double) : Value

        data class Text(val value: String) : Value

        data class Temporal(val value: GroveTemporalValue) : Value

        data class Quantity(
            val value: Double,
            val unitCode: String?,
        ) : Value

        /**
         * A choice option, by its [GroveTaskKind.Choice.Option.id].
         */
        data class Option(val id: String) : Value
    }

    /**
     * This condition without constant parts and double negations.
     */
    fun simplified(): GroveEnableCondition = when (this) {
        is Not -> negation(condition.simplified())
        is Any -> disjunction(conditions.map { it.simplified() }.filterNot { it == Never }.toSet())
        is All -> conjunction(conditions.map { it.simplified() }.filterNot { it == Always }.toSet())
        is HasAnswer, is MissingAnswer, is Comparison, is Expression -> this
    }

    /**
     * Holds when both this condition and [other] do.
     */
    infix fun and(other: GroveEnableCondition): GroveEnableCondition = All(setOf(this, other))

    /**
     * Holds when this condition, [other] or both do.
     */
    infix fun or(other: GroveEnableCondition): GroveEnableCondition = Any(setOf(this, other))

    /**
     * Holds when this condition does not.
     */
    operator fun not(): GroveEnableCondition = Not(this)

    companion object {
        val Always: GroveEnableCondition = All(emptySet())
        val Never: GroveEnableCondition = Any(emptySet())

        private fun negation(inner: GroveEnableCondition): GroveEnableCondition = when (inner) {
            is Not -> inner.condition
            Always -> Never
            Never -> Always
            else -> Not(inner)
        }

        private fun disjunction(parts: Set<GroveEnableCondition>): GroveEnableCondition = when {
            parts.isEmpty() -> Never
            Always in parts -> Always
            parts.size == 1 -> parts.single()
            else -> Any(parts)
        }

        private fun conjunction(parts: Set<GroveEnableCondition>): GroveEnableCondition = when {
            parts.isEmpty() -> Always
            Never in parts -> Never
            parts.size == 1 -> parts.single()
            else -> All(parts)
        }
    }
}
