//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path.internal

import org.grovealliance.fhir.path.FhirPathEvaluationError
import org.grovealliance.fhir.path.FhirPathValue

/**
 * The function library: the first group with a function of the call's name evaluates it, and a name no group has
 * fails with [FhirPathEvaluationError.UnsupportedFunction].
 */
internal class Functions(
    private val groups: List<FunctionGroup>,
) {

    fun evaluate(call: FunctionCall): List<FhirPathValue> = groups.firstNotNullOfOrNull { it.evaluate(call = call) }
        ?: throw FhirPathEvaluationError.UnsupportedFunction(name = call.name)

    companion object {

        fun create(): Functions {
            val literals = Literals()
            val coercion = Coercion()
            return Functions(
                groups = listOf(
                    ExistenceFunctions(coercion = coercion),
                    FilteringFunctions(
                        coercion = coercion,
                        memberFilters = MemberFilters(
                            literals = literals,
                            syntax = Syntax(),
                        ),
                    ),
                    SubsettingFunctions(coercion = coercion),
                    TraversalFunctions(comparison = Comparison(coercion = coercion)),
                    ConversionFunctions(coercion = coercion),
                    UtilityFunctions(coercion = coercion),
                    StringFunctions(coercion = coercion),
                    StringEditingFunctions(coercion = coercion),
                    MathFunctions(coercion = coercion),
                    ScoringFunctions(),
                    ClockFunctions(),
                ),
            )
        }
    }
}
