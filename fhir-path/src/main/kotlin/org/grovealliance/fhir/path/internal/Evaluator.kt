//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path.internal

import org.grovealliance.fhir.path.FhirPathEvaluationContext
import org.grovealliance.fhir.path.FhirPathEvaluationError
import org.grovealliance.fhir.path.FhirPathValue
import org.grovealliance.fhir.path.internal.grammar.FHIRPathParser

/**
 * Evaluates a parsed expression against a [context], failing with a [FhirPathEvaluationError] where the
 * expression cannot be evaluated.
 *
 * @param iterationIndex the `$index` of the innermost iteration function, if any
 */
internal class Evaluator(
    private val context: FhirPathEvaluationContext,
    private val iterationIndex: Int? = null,
    private val functions: Functions = Functions.create(),
) {

    private val literals = Literals()
    private val syntax = Syntax()
    private val descendants = DescendantsLookup(
        literals = literals,
        memberFilters = MemberFilters(
            literals = literals,
            syntax = syntax,
        ),
    )
    private val coercion = Coercion()
    private val arithmetic = Arithmetic(coercion = coercion)
    private val comparison = Comparison(coercion = coercion)
    private val logic = Logic(coercion = coercion)

    fun evaluate(
        expression: FHIRPathParser.ExpressionContext,
        focus: List<FhirPathValue>,
    ): List<FhirPathValue> = when (expression) {
        is FHIRPathParser.TermExpressionContext -> term(
            term = expression.term(),
            focus = focus,
        )
        is FHIRPathParser.InvocationExpressionContext -> invocationExpression(
            expression = expression,
            focus = focus,
        )
        is FHIRPathParser.IndexerExpressionContext -> indexer(
            expression = expression,
            focus = focus,
        )
        is FHIRPathParser.PolarityExpressionContext -> arithmetic.polarity(
            operator = syntax.operatorText(context = expression),
            values = evaluate(
                expression = expression.expression(),
                focus = focus,
            ),
        )
        is FHIRPathParser.TypeExpressionContext -> comparison.type(
            operator = syntax.operatorText(context = expression),
            values = evaluate(
                expression = expression.expression(),
                focus = focus,
            ),
            typeName = expression.typeSpecifier().text,
        )
        is FHIRPathParser.MultiplicativeExpressionContext, is FHIRPathParser.InequalityExpressionContext -> singletons(
            expression = expression,
            focus = focus,
        )
        else -> binary(
            expression = expression,
            focus = focus,
        )
    }

    /**
     * An evaluator for the arguments of an iteration function, where `$index` is [index].
     */
    fun iterating(index: Int): Evaluator = Evaluator(
        context = context,
        iterationIndex = index,
        functions = functions,
    )

    /**
     * Applies [invocation] to [input]: a member, a function, `$this`, `$index` or `$total`.
     *
     * @param isRootTerm whether the invocation starts the expression, where a capitalized member names a resource
     * type to select
     */
    fun invocation(
        invocation: FHIRPathParser.InvocationContext,
        input: List<FhirPathValue>,
        focus: List<FhirPathValue>,
        isRootTerm: Boolean = false,
    ): List<FhirPathValue> = when (invocation) {
        is FHIRPathParser.MemberInvocationContext -> member(
            name = literals.unquote(text = invocation.identifier().text),
            input = input,
            isRootTerm = isRootTerm,
        )
        is FHIRPathParser.FunctionInvocationContext -> functions.evaluate(
            call = FunctionCall(
                name = literals.unquote(text = invocation.function().identifier().text),
                input = input,
                clock = context.clock,
                arguments = invocation.function().paramList()?.expression().orEmpty(),
                focus = focus,
                evaluator = this,
            ),
        )
        is FHIRPathParser.ThisInvocationContext -> focus
        is FHIRPathParser.IndexInvocationContext -> index()
        is FHIRPathParser.TotalInvocationContext ->
            throw FhirPathEvaluationError.Unsupported(feature = "\$total (aggregate() is not supported)")
        else -> throw FhirPathEvaluationError.Unsupported(feature = "invocation '${invocation.text}'")
    }

    /**
     * `lhs.invocation`, read from the context's descendants cache where it keeps the result.
     */
    private fun invocationExpression(
        expression: FHIRPathParser.InvocationExpressionContext,
        focus: List<FhirPathValue>,
    ): List<FhirPathValue> {
        val walk = { operand: FHIRPathParser.ExpressionContext, call: FHIRPathParser.InvocationContext ->
            invocation(
                invocation = call,
                input = evaluate(
                    expression = operand,
                    focus = focus,
                ),
                focus = focus,
            )
        }
        val cache = context.descendants
        return cache?.let { descendants.evaluate(expression = expression, cache = it, walk = walk) }
            ?: walk(expression.expression(), expression.invocation())
    }

    private fun term(
        term: FHIRPathParser.TermContext,
        focus: List<FhirPathValue>,
    ): List<FhirPathValue> = when (term) {
        is FHIRPathParser.LiteralTermContext -> literals.values(literal = term.literal())
        is FHIRPathParser.InvocationTermContext -> invocation(
            invocation = term.invocation(),
            input = focus,
            focus = focus,
            isRootTerm = true,
        )
        is FHIRPathParser.ExternalConstantTermContext -> constant(constant = term.externalConstant())
        is FHIRPathParser.ParenthesizedTermContext -> evaluate(
            expression = term.expression(),
            focus = focus,
        )
        else -> throw FhirPathEvaluationError.Unsupported(feature = "term '${term.text}'")
    }

    private fun constant(constant: FHIRPathParser.ExternalConstantContext): List<FhirPathValue> {
        val name = literals.unquote(text = constant.identifier()?.text ?: constant.STRING()?.text.orEmpty())
        return context.constant(name = name) ?: throw FhirPathEvaluationError.UnknownConstant(name = name)
    }

    /**
     * The children named [name] of every element in [input]. As the first term, a capitalized name that names a
     * resource type instead selects the resources of that type, when the input holds resources.
     */
    private fun member(
        name: String,
        input: List<FhirPathValue>,
        isRootTerm: Boolean,
    ): List<FhirPathValue> {
        if (isRootTerm && name.firstOrNull()?.isUpperCase() == true) {
            val resourceTypes = input.map { (it as? FhirPathValue.ObjectValue)?.node?.stringMember(name = RESOURCE_TYPE) }
            if (resourceTypes.any { it != null }) {
                return input.filterIndexed { index, _ -> resourceTypes[index] == name }
            }
        }
        return input.flatMap { value ->
            (value as? FhirPathValue.ObjectValue)?.node?.children(name = name)?.map { FhirPathValue.from(node = it) }.orEmpty()
        }
    }

    private fun index(): List<FhirPathValue> {
        val index = iterationIndex
            ?: throw FhirPathEvaluationError.Unsupported(feature = "\$index outside of an iteration function")
        return listOf(FhirPathValue.IntegerValue(value = index.toLong()))
    }

    private fun indexer(
        expression: FHIRPathParser.IndexerExpressionContext,
        focus: List<FhirPathValue>,
    ): List<FhirPathValue> {
        val input = evaluate(
            expression = expression.expression(0),
            focus = focus,
        )
        val index = coercion.singleton(
            values = evaluate(
                expression = expression.expression(1),
                focus = focus,
            ),
        ) as? FhirPathValue.IntegerValue
        return listOfNotNull(index?.value?.takeIf { it >= 0 && it < input.size }?.let { input[it.toInt()] })
    }

    /**
     * The operators that take one value on each side: the right side is not evaluated when the left one is empty.
     */
    private fun singletons(
        expression: FHIRPathParser.ExpressionContext,
        focus: List<FhirPathValue>,
    ): List<FhirPathValue> {
        val lhs = coercion.singleton(values = evaluate(expression = syntax.operand(expression = expression, index = 0), focus = focus))
            ?: return emptyList()
        val rhs = coercion.singleton(values = evaluate(expression = syntax.operand(expression = expression, index = 1), focus = focus))
            ?: return emptyList()
        val operator = syntax.operatorText(context = expression)
        return if (expression is FHIRPathParser.MultiplicativeExpressionContext) {
            arithmetic.multiplicative(
                operator = operator,
                lhs = lhs,
                rhs = rhs,
            )
        } else {
            comparison.inequality(
                operator = operator,
                lhs = lhs,
                rhs = rhs,
            )
        }
    }

    private fun binary(
        expression: FHIRPathParser.ExpressionContext,
        focus: List<FhirPathValue>,
    ): List<FhirPathValue> {
        val operator = syntax.operatorText(context = expression)
        val lhs = evaluate(expression = syntax.operand(expression = expression, index = 0), focus = focus)
        val rhs = evaluate(expression = syntax.operand(expression = expression, index = 1), focus = focus)
        return when (expression) {
            is FHIRPathParser.AdditiveExpressionContext -> arithmetic.additive(operator = operator, lhs = lhs, rhs = rhs)
            is FHIRPathParser.UnionExpressionContext -> comparison.union(lhs = lhs, rhs = rhs)
            is FHIRPathParser.EqualityExpressionContext -> comparison.equality(operator = operator, lhs = lhs, rhs = rhs)
            is FHIRPathParser.MembershipExpressionContext -> comparison.membership(operator = operator, lhs = lhs, rhs = rhs)
            is FHIRPathParser.AndExpressionContext -> logic.and(lhs = lhs, rhs = rhs)
            is FHIRPathParser.OrExpressionContext -> logic.or(operator = operator, lhs = lhs, rhs = rhs)
            is FHIRPathParser.ImpliesExpressionContext -> logic.implies(lhs = lhs, rhs = rhs)
            else -> throw FhirPathEvaluationError.Unsupported(feature = "expression form '${expression.text}'")
        }
    }

    private companion object {
        const val RESOURCE_TYPE = "resourceType"
    }
}
