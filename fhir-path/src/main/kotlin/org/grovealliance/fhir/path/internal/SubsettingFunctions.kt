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
 * `first`, `last`, `tail`, `skip`, `take` and `single`.
 */
internal class SubsettingFunctions(
    private val coercion: Coercion,
) : FunctionGroup {

    override fun evaluate(call: FunctionCall): List<FhirPathValue>? = when (call.name) {
        "first" -> call.input.take(1)
        "last" -> call.input.takeLast(1)
        "tail" -> call.input.drop(1)
        "skip" -> count(call = call)?.let { call.input.drop(it) }.orEmpty()
        "take" -> count(call = call)?.let { call.input.take(it) }.orEmpty()
        "single" -> single(call = call)
        else -> null
    }

    /**
     * The argument as a number of items, never below zero; `null` when it is not an integer.
     */
    private fun count(call: FunctionCall): Int? {
        call.requireArguments(counts = 1..1)
        val count = (coercion.singleton(values = call.argument(index = 0)) as? FhirPathValue.IntegerValue)?.value
        return count?.coerceIn(0L, Int.MAX_VALUE.toLong())?.toInt()
    }

    private fun single(call: FunctionCall): List<FhirPathValue> {
        if (call.input.size > 1) {
            throw FhirPathEvaluationError.TypeMismatch(detail = "single() on a collection with ${call.input.size} items")
        }
        return call.input
    }
}
