//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path.internal

import org.grovealliance.fhir.path.FhirPathDescendantsCache
import org.grovealliance.fhir.path.FhirPathValue
import org.grovealliance.fhir.path.internal.grammar.FHIRPathParser

/**
 * Answers `%constant.descendants()`, and `%constant.descendants().where(...)` with a [MemberFilter], from a
 * [FhirPathDescendantsCache].
 */
internal class DescendantsLookup(
    private val literals: Literals,
    private val memberFilters: MemberFilters,
) {

    /**
     * The result of [expression] from [cache], or `null` when the expression reads no descendants the cache keeps.
     *
     * @param walk evaluates an operand and an invocation on it without the cache
     */
    fun evaluate(
        expression: FHIRPathParser.InvocationExpressionContext,
        cache: FhirPathDescendantsCache,
        walk: (FHIRPathParser.ExpressionContext, FHIRPathParser.InvocationContext) -> List<FhirPathValue>,
    ): List<FhirPathValue>? {
        val lhs = expression.expression()
        val invocation = expression.invocation()
        cachedConstant(lhs = lhs, invocation = invocation, cache = cache)?.let { constant ->
            return cache.descendants(name = constant) { walk(lhs, invocation) }
        }
        val filter = whereCriteria(invocation = invocation)?.let { memberFilters.of(criteria = it) }
        val inner = lhs as? FHIRPathParser.InvocationExpressionContext
        val constant = inner?.let { cachedConstant(lhs = it.expression(), invocation = it.invocation(), cache = cache) }
        return if (filter != null && inner != null && constant != null) {
            cache.descendants(name = constant, member = filter.member, literals = filter.literals) {
                walk(inner.expression(), inner.invocation())
            }
        } else {
            null
        }
    }

    /**
     * The constant whose kept descendants `lhs.invocation` reads, when that is what it does.
     */
    private fun cachedConstant(
        lhs: FHIRPathParser.ExpressionContext,
        invocation: FHIRPathParser.InvocationContext,
        cache: FhirPathDescendantsCache,
    ): String? = constantName(expression = lhs)?.takeIf { cache.keeps(name = it) && isDescendants(invocation = invocation) }

    private fun constantName(expression: FHIRPathParser.ExpressionContext): String? {
        val term = (expression as? FHIRPathParser.TermExpressionContext)?.term() as? FHIRPathParser.ExternalConstantTermContext
        val constant = term?.externalConstant() ?: return null
        return literals.unquote(text = constant.identifier()?.text ?: constant.STRING()?.text.orEmpty())
    }

    private fun isDescendants(invocation: FHIRPathParser.InvocationContext): Boolean {
        val function = (invocation as? FHIRPathParser.FunctionInvocationContext)?.function() ?: return false
        return function.identifier().text == DESCENDANTS && function.paramList()?.expression().isNullOrEmpty()
    }

    /**
     * The criteria of a `where` invocation with one argument.
     */
    private fun whereCriteria(invocation: FHIRPathParser.InvocationContext): FHIRPathParser.ExpressionContext? {
        val function = (invocation as? FHIRPathParser.FunctionInvocationContext)?.function()
        return function?.takeIf { it.identifier().text == WHERE }?.paramList()?.expression()?.singleOrNull()
    }

    private companion object {
        const val DESCENDANTS = "descendants"
        const val WHERE = "where"
    }
}
