//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path

import org.grovealliance.fhir.path.internal.Coercion
import org.grovealliance.fhir.path.internal.Evaluator
import org.grovealliance.fhir.path.internal.ExpressionParser
import org.grovealliance.fhir.path.internal.grammar.FHIRPathParser

/**
 * A FHIRPath expression, parsed once and evaluated any number of times.
 *
 * @param source the expression as written
 */
class FhirPathExpression internal constructor(
    val source: String,
    private val tree: FHIRPathParser.ExpressionContext,
) {

    /**
     * The collection the expression yields in [context], starting from its focus.
     */
    fun evaluate(context: FhirPathEvaluationContext): Result<List<FhirPathValue>> = runCatching {
        Evaluator(context = context).evaluate(
            expression = tree,
            focus = context.focus,
        )
    }

    /**
     * The expression's result read as a condition: [FhirPathBoolean.EMPTY] for an empty collection, the value of a
     * single boolean, and [FhirPathBoolean.TRUE] for any other single value. More than one value fails with
     * [FhirPathEvaluationError.TypeMismatch].
     */
    fun evaluateBoolean(context: FhirPathEvaluationContext): Result<FhirPathBoolean> =
        evaluate(context = context).mapCatching { Coercion().singletonBoolean(values = it) }

    companion object {

        /**
         * Parses [source], failing with [FhirPathEvaluationError.SyntaxError] when its leading expression is not
         * valid FHIRPath. Input after a complete expression is ignored.
         */
        fun parse(source: String): Result<FhirPathExpression> = ExpressionParser().parse(source = source).map {
            FhirPathExpression(
                source = source,
                tree = it,
            )
        }
    }
}
