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
 * `where`, `select`, `extension` and `ofType`. `where` criteria comparing one member to string literals are
 * answered by a [MemberFilter] instead of being evaluated per element.
 */
internal class FilteringFunctions(
    private val coercion: Coercion,
    private val memberFilters: MemberFilters,
) : FunctionGroup {

    override fun evaluate(call: FunctionCall): List<FhirPathValue>? = when (call.name) {
        "where" -> where(call = call)
        "select" -> select(call = call)
        "extension" -> extension(call = call)
        "ofType" -> ofType(call = call)
        else -> null
    }

    private fun where(call: FunctionCall): List<FhirPathValue> {
        call.requireArguments(counts = 1..1)
        val filter = memberFilters.of(criteria = call.argumentExpression(index = 0))
        return filter?.let { call.input.filter(it::matches) } ?: call.iterate(index = 0) { criteria, item ->
            if (coercion.singletonBoolean(values = criteria) == FhirPathBoolean.TRUE) listOf(item) else emptyList()
        }
    }

    private fun select(call: FunctionCall): List<FhirPathValue> {
        call.requireArguments(counts = 1..1)
        return call.iterate(index = 0) { result, _ -> result }
    }

    /**
     * The extensions of each element whose `url` is the argument.
     */
    private fun extension(call: FunctionCall): List<FhirPathValue> {
        call.requireArguments(counts = 1..1)
        val url = (coercion.singleton(values = call.argument(index = 0)) as? FhirPathValue.StringValue)?.value
            ?: return emptyList()
        return call.input.flatMap { value ->
            (value as? FhirPathValue.ObjectValue)?.node?.children(name = EXTENSION).orEmpty()
                .filter { it.stringMember(name = URL) == url }
                .map { FhirPathValue.from(node = it) }
        }
    }

    private fun ofType(call: FunctionCall): List<FhirPathValue> {
        call.requireArguments(counts = 1..1)
        val typeName = call.argumentExpression(index = 0).text
        return call.input.filter { coercion.matchesType(value = it, name = typeName) }
    }

    private companion object {
        const val EXTENSION = "extension"
        const val URL = "url"
    }
}
