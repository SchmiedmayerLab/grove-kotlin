//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path.internal

import org.grovealliance.fhir.path.FhirPathBoolean
import org.grovealliance.fhir.path.FhirPathValue

/**
 * `iif`, `not` and `trace`.
 */
internal class UtilityFunctions(
    private val coercion: Coercion,
) : FunctionGroup {

    override fun evaluate(call: FunctionCall): List<FhirPathValue>? = when (call.name) {
        "iif" -> iif(call = call)
        "not" -> when (coercion.singletonBoolean(values = call.input)) {
            FhirPathBoolean.TRUE -> listOf(FhirPathValue.BooleanValue(value = false))
            FhirPathBoolean.FALSE -> listOf(FhirPathValue.BooleanValue(value = true))
            FhirPathBoolean.EMPTY -> emptyList()
        }
        "trace" -> call.input
        else -> null
    }

    /**
     * The second argument when the first holds, otherwise the third, if given; only the chosen one is evaluated.
     */
    private fun iif(call: FunctionCall): List<FhirPathValue> {
        call.requireArguments(counts = 2..3)
        return when {
            coercion.singletonBoolean(values = call.argument(index = CONDITION)) == FhirPathBoolean.TRUE ->
                call.argument(index = THEN)
            call.argumentCount > OTHERWISE -> call.argument(index = OTHERWISE)
            else -> emptyList()
        }
    }

    private companion object {
        const val CONDITION = 0
        const val THEN = 1
        const val OTHERWISE = 2
    }
}
