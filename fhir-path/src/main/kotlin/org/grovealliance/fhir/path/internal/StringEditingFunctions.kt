//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path.internal

import org.grovealliance.fhir.path.FhirPathValue

/**
 * `substring`, `replace`, `matches` and `join`.
 */
internal class StringEditingFunctions(
    private val coercion: Coercion,
) : FunctionGroup {

    override fun evaluate(call: FunctionCall): List<FhirPathValue>? = when (call.name) {
        "substring" -> listOfNotNull(substring(call = call)?.let { FhirPathValue.StringValue(value = it) })
        "replace" -> listOfNotNull(replace(call = call)?.let { FhirPathValue.StringValue(value = it) })
        "matches" -> listOfNotNull(matches(call = call)?.let { FhirPathValue.BooleanValue(value = it) })
        "join" -> listOf(FhirPathValue.StringValue(value = join(call = call)))
        else -> null
    }

    /**
     * The part of the string from the start index, at most the given length long; `null` when the start lies
     * outside the string.
     */
    private fun substring(call: FunctionCall): String? {
        call.requireArguments(counts = 1..2)
        val value = string(values = call.input)
        val start = integer(values = call.argument(index = 0))?.takeIf { value != null && it >= 0 && it < value.length }
        if (value == null || start == null) return null
        val length = if (call.argumentCount == 2) integer(values = call.argument(index = 1)) else value.length.toLong()
        return length?.takeIf { it >= 0 }?.let { value.substring(start.toInt(), minOf(value.length.toLong(), start + it).toInt()) }
    }

    /**
     * Every occurrence of the pattern replaced; an empty pattern leaves the string as it is.
     */
    private fun replace(call: FunctionCall): String? {
        call.requireArguments(counts = 2..2)
        val value = string(values = call.input)
        val pattern = string(values = call.argument(index = 0))
        val substitution = string(values = call.argument(index = 1))
        return if (value == null || pattern == null || substitution == null) {
            null
        } else if (pattern.isEmpty()) {
            value
        } else {
            value.replace(pattern, substitution)
        }
    }

    /**
     * Whether the regular expression matches anywhere in the string; `null` for a pattern that does not compile.
     */
    private fun matches(call: FunctionCall): Boolean? {
        call.requireArguments(counts = 1..1)
        val value = string(values = call.input)
        val pattern = string(values = call.argument(index = 0))
        val regex = pattern?.let { runCatching { Regex(it) }.getOrNull() }
        return if (value == null || regex == null) null else regex.containsMatchIn(value)
    }

    /**
     * The input's strings joined by the separator, if one is given as a string.
     */
    private fun join(call: FunctionCall): String {
        call.requireArguments(counts = 0..1)
        val separator = if (call.argumentCount == 1) string(values = call.argument(index = 0)) else null
        return call.input.mapNotNull { it.stringValue }.joinToString(separator = separator.orEmpty())
    }

    private fun string(values: List<FhirPathValue>): String? =
        (coercion.singleton(values = values) as? FhirPathValue.StringValue)?.value

    private fun integer(values: List<FhirPathValue>): Long? =
        (coercion.singleton(values = values) as? FhirPathValue.IntegerValue)?.value
}
