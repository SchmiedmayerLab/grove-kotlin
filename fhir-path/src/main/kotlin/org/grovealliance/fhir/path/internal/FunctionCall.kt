//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path.internal

import org.grovealliance.fhir.path.FhirPathClock
import org.grovealliance.fhir.path.FhirPathEvaluationError
import org.grovealliance.fhir.path.FhirPathValue
import org.grovealliance.fhir.path.internal.grammar.FHIRPathParser

/**
 * One call of a function named [name] on its [input], with its arguments still unevaluated.
 *
 * @param focus the collection `$this` stands for where the call appears, which its arguments are evaluated against
 */
internal class FunctionCall(
    val name: String,
    val input: List<FhirPathValue>,
    val clock: FhirPathClock,
    private val arguments: List<FHIRPathParser.ExpressionContext>,
    private val focus: List<FhirPathValue>,
    private val evaluator: Evaluator,
) {

    val argumentCount: Int
        get() = arguments.size

    /**
     * Fails with [FhirPathEvaluationError.TypeMismatch] unless the call has a number of arguments within [counts].
     */
    fun requireArguments(counts: IntRange) {
        if (arguments.size !in counts) {
            throw FhirPathEvaluationError.TypeMismatch(
                detail = "$name() expects ${counts.first}..${counts.last} arguments, got ${arguments.size}",
            )
        }
    }

    fun argument(index: Int): List<FhirPathValue> = evaluator.evaluate(
        expression = arguments[index],
        focus = focus,
    )

    /**
     * The argument as written, for functions that read it rather than evaluate it.
     */
    fun argumentExpression(index: Int): FHIRPathParser.ExpressionContext = arguments[index]

    /**
     * Evaluates the argument at [index] once per input item, with `$this` as the item and `$index` as its position,
     * and concatenates what [transform] makes of each result and its item.
     */
    fun iterate(
        index: Int,
        transform: (result: List<FhirPathValue>, item: FhirPathValue) -> List<FhirPathValue>,
    ): List<FhirPathValue> = input.flatMapIndexed { itemIndex, item ->
        transform(
            evaluator.iterating(index = itemIndex).evaluate(
                expression = arguments[index],
                focus = listOf(item),
            ),
            item,
        )
    }
}
