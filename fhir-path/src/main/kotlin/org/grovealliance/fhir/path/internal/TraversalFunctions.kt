//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path.internal

import org.grovealliance.fhir.path.FhirPathValue

/**
 * `children`, `descendants`, `combine` and `union`.
 */
internal class TraversalFunctions(
    private val comparison: Comparison,
) : FunctionGroup {

    override fun evaluate(call: FunctionCall): List<FhirPathValue>? = when (call.name) {
        "children" -> call.input.flatMap { value ->
            (value as? FhirPathValue.ObjectValue)?.node?.allChildren.orEmpty().map { FhirPathValue.from(node = it) }
        }
        "descendants" -> call.input.flatMap { value ->
            (value as? FhirPathValue.ObjectValue)?.node?.allDescendants.orEmpty().map { FhirPathValue.from(node = it) }
        }
        "combine" -> call.input + argument(call = call)
        "union" -> comparison.union(lhs = call.input, rhs = argument(call = call))
        else -> null
    }

    private fun argument(call: FunctionCall): List<FhirPathValue> {
        call.requireArguments(counts = 1..1)
        return call.argument(index = 0)
    }
}
