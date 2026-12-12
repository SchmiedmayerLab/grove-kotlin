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
 * `empty`, `exists`, `all`, `allTrue`, `anyTrue`, `allFalse`, `anyFalse`, `count`, `distinct`, `isDistinct` and
 * `hasValue`.
 */
internal class ExistenceFunctions(
    private val coercion: Coercion,
) : FunctionGroup {

    override fun evaluate(call: FunctionCall): List<FhirPathValue>? = when (call.name) {
        "empty" -> empty(call = call)
        "exists" -> exists(call = call)
        "all" -> all(call = call)
        "allTrue" -> boolean(value = call.input.all { it == TRUE })
        "anyTrue" -> boolean(value = TRUE in call.input)
        "allFalse" -> boolean(value = call.input.all { it == FALSE })
        "anyFalse" -> boolean(value = FALSE in call.input)
        "count" -> count(call = call)
        "distinct" -> call.input.distinct()
        "isDistinct" -> boolean(value = call.input.distinct().size == call.input.size)
        "hasValue" -> boolean(value = call.input.singleOrNull()?.let { it !is FhirPathValue.ObjectValue } == true)
        else -> null
    }

    private fun empty(call: FunctionCall): List<FhirPathValue> {
        call.requireArguments(counts = 0..0)
        return boolean(value = call.input.isEmpty())
    }

    private fun exists(call: FunctionCall): List<FhirPathValue> {
        call.requireArguments(counts = 0..1)
        if (call.argumentCount == 0) return boolean(value = call.input.isNotEmpty())
        val matches = call.iterate(index = 0) { criteria, item -> if (holds(criteria = criteria)) listOf(item) else emptyList() }
        return boolean(value = matches.isNotEmpty())
    }

    private fun all(call: FunctionCall): List<FhirPathValue> {
        call.requireArguments(counts = 1..1)
        val failures = call.iterate(index = 0) { criteria, item -> if (holds(criteria = criteria)) emptyList() else listOf(item) }
        return boolean(value = failures.isEmpty())
    }

    private fun count(call: FunctionCall): List<FhirPathValue> {
        call.requireArguments(counts = 0..0)
        return listOf(FhirPathValue.IntegerValue(value = call.input.size.toLong()))
    }

    private fun holds(criteria: List<FhirPathValue>) = coercion.singletonBoolean(values = criteria) == FhirPathBoolean.TRUE

    private fun boolean(value: Boolean) = listOf(FhirPathValue.BooleanValue(value = value))

    private companion object {
        val TRUE = FhirPathValue.BooleanValue(value = true)
        val FALSE = FhirPathValue.BooleanValue(value = false)
    }
}
