//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path.internal

import org.grovealliance.fhir.path.FhirPathValue

/**
 * `length`, `upper`, `lower`, `trim`, `startsWith`, `endsWith`, `contains` and `indexOf`, on a single string; any
 * other input yields an empty collection.
 */
internal class StringFunctions(
    private val coercion: Coercion,
) : FunctionGroup {

    override fun evaluate(call: FunctionCall): List<FhirPathValue>? = when (call.name) {
        "length" -> listOfNotNull(string(call = call)?.let { FhirPathValue.IntegerValue(value = it.length.toLong()) })
        "upper" -> map(call = call) { it.uppercase() }
        "lower" -> map(call = call) { it.lowercase() }
        "trim" -> map(call = call) { it.trim() }
        in SEARCHES -> search(call = call)
        else -> null
    }

    private fun string(call: FunctionCall): String? =
        (coercion.singleton(values = call.input) as? FhirPathValue.StringValue)?.value

    private fun map(
        call: FunctionCall,
        transform: (String) -> String,
    ): List<FhirPathValue> = listOfNotNull(string(call = call)?.let { FhirPathValue.StringValue(value = transform(it)) })

    /**
     * `startsWith`, `endsWith`, `contains` and `indexOf`. An empty argument is contained in every string but found at
     * no index.
     */
    private fun search(call: FunctionCall): List<FhirPathValue> {
        call.requireArguments(counts = 1..1)
        val value = string(call = call)
        val argument = (coercion.singleton(values = call.argument(index = 0)) as? FhirPathValue.StringValue)?.value
        if (value == null || argument == null) return emptyList()
        return listOf(
            when (call.name) {
                "startsWith" -> FhirPathValue.BooleanValue(value = value.startsWith(argument))
                "endsWith" -> FhirPathValue.BooleanValue(value = value.endsWith(argument))
                "contains" -> FhirPathValue.BooleanValue(value = argument in value)
                else -> FhirPathValue.IntegerValue(value = if (argument.isEmpty()) -1 else value.indexOf(argument).toLong())
            },
        )
    }

    private companion object {
        val SEARCHES = setOf("startsWith", "endsWith", "contains", "indexOf")
    }
}
