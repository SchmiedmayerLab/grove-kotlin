//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path.internal

import org.grovealliance.fhir.path.FhirPathBoolean
import org.grovealliance.fhir.path.FhirPathEvaluationError
import org.grovealliance.fhir.path.FhirPathValue

/**
 * Reads collections as the single value, condition or type an operator or function takes.
 */
internal class Coercion {

    /**
     * The collection's only value, or `null` when it is empty.
     */
    fun singleton(values: List<FhirPathValue>): FhirPathValue? = when (values.size) {
        0 -> null
        1 -> values.single()
        else -> throw FhirPathEvaluationError.TypeMismatch(detail = "Expected a single value, got ${values.size}")
    }

    fun singletonBoolean(values: List<FhirPathValue>): FhirPathBoolean = when (val value = singleton(values = values)) {
        null -> FhirPathBoolean.EMPTY
        is FhirPathValue.BooleanValue -> FhirPathBoolean.of(value = value.value)
        else -> FhirPathBoolean.TRUE
    }

    /**
     * Whether [value] is of the type [name] names: a system type, optionally `System.`-qualified, or the FHIR
     * primitive spelled in lowercase.
     */
    fun matchesType(
        value: FhirPathValue,
        name: String,
    ): Boolean {
        val bare = name.removePrefix(prefix = SYSTEM_PREFIX)
        return when {
            bare == QUANTITY -> value.quantityValue != null
            bare in SYSTEM_TYPES -> value.systemTypeName == bare.replaceFirstChar { it.uppercaseChar() }
            else -> throw FhirPathEvaluationError.Unsupported(feature = "type '$name' in is/as/ofType")
        }
    }

    private companion object {
        const val SYSTEM_PREFIX = "System."
        const val QUANTITY = "Quantity"
        val SYSTEM_TYPES = setOf(
            "Boolean", "boolean",
            "Integer", "integer",
            "Decimal", "decimal",
            "String", "string",
            "Date", "date",
            "DateTime", "dateTime",
            "Time", "time",
        )
    }
}
