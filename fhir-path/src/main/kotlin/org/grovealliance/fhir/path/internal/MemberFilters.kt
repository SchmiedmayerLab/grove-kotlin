//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path.internal

import org.grovealliance.fhir.path.internal.grammar.FHIRPathParser

/**
 * Recognizes `where` criteria that a [MemberFilter] can answer without evaluating them per element.
 */
internal class MemberFilters(
    private val literals: Literals,
    private val syntax: Syntax,
) {

    /**
     * The filter [criteria] express, or `null` when they are anything but a member compared to string literals.
     */
    fun of(criteria: FHIRPathParser.ExpressionContext): MemberFilter? = when (criteria) {
        is FHIRPathParser.OrExpressionContext -> union(expression = criteria)
        is FHIRPathParser.EqualityExpressionContext -> comparison(expression = criteria)
        is FHIRPathParser.TermExpressionContext ->
            (criteria.term() as? FHIRPathParser.ParenthesizedTermContext)?.let { of(criteria = it.expression()) }
        else -> null
    }

    private fun union(expression: FHIRPathParser.OrExpressionContext): MemberFilter? {
        if (syntax.operatorText(context = expression) != OR) return null
        val left = of(criteria = syntax.operand(expression = expression, index = 0))
        val right = of(criteria = syntax.operand(expression = expression, index = 1))
        return if (left != null && right != null && left.member == right.member) {
            left.copy(literals = left.literals + right.literals)
        } else {
            null
        }
    }

    private fun comparison(expression: FHIRPathParser.EqualityExpressionContext): MemberFilter? {
        if (syntax.operatorText(context = expression) != EQUALS) return null
        val member = memberName(expression = syntax.operand(expression = expression, index = 0))
        val literal = stringLiteral(expression = syntax.operand(expression = expression, index = 1))
        return if (member != null && literal != null) {
            MemberFilter(
                member = member,
                literals = setOf(literal),
            )
        } else {
            null
        }
    }

    /**
     * A plain member of the element; a capitalized name would select a resource type instead.
     */
    private fun memberName(expression: FHIRPathParser.ExpressionContext): String? {
        val term = (expression as? FHIRPathParser.TermExpressionContext)?.term() as? FHIRPathParser.InvocationTermContext
        val invocation = term?.invocation() as? FHIRPathParser.MemberInvocationContext
        return invocation?.let { literals.unquote(text = it.identifier().text) }?.takeUnless { it.first().isUpperCase() }
    }

    private fun stringLiteral(expression: FHIRPathParser.ExpressionContext): String? {
        val term = (expression as? FHIRPathParser.TermExpressionContext)?.term() as? FHIRPathParser.LiteralTermContext
        return (term?.literal() as? FHIRPathParser.StringLiteralContext)?.let { literals.unquote(text = it.text) }
    }

    private companion object {
        const val OR = "or"
        const val EQUALS = "="
    }
}
