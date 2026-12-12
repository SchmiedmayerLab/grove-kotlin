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
 * The three-valued boolean operators `and`, `or`, `xor` and `implies`, where an empty collection is neither true
 * nor false.
 */
internal class Logic(
    private val coercion: Coercion,
) {

    fun and(
        lhs: List<FhirPathValue>,
        rhs: List<FhirPathValue>,
    ): List<FhirPathValue> {
        val lhsValue = coercion.singletonBoolean(values = lhs)
        val rhsValue = coercion.singletonBoolean(values = rhs)
        return when {
            lhsValue == FhirPathBoolean.FALSE || rhsValue == FhirPathBoolean.FALSE -> result(value = false)
            lhsValue == FhirPathBoolean.TRUE && rhsValue == FhirPathBoolean.TRUE -> result(value = true)
            else -> emptyList()
        }
    }

    fun or(
        operator: String,
        lhs: List<FhirPathValue>,
        rhs: List<FhirPathValue>,
    ): List<FhirPathValue> {
        val lhsValue = coercion.singletonBoolean(values = lhs)
        val rhsValue = coercion.singletonBoolean(values = rhs)
        return when {
            operator == XOR && (lhsValue == FhirPathBoolean.EMPTY || rhsValue == FhirPathBoolean.EMPTY) -> emptyList()
            operator == XOR -> result(value = lhsValue != rhsValue)
            lhsValue == FhirPathBoolean.TRUE || rhsValue == FhirPathBoolean.TRUE -> result(value = true)
            lhsValue == FhirPathBoolean.FALSE && rhsValue == FhirPathBoolean.FALSE -> result(value = false)
            else -> emptyList()
        }
    }

    fun implies(
        lhs: List<FhirPathValue>,
        rhs: List<FhirPathValue>,
    ): List<FhirPathValue> {
        val lhsValue = coercion.singletonBoolean(values = lhs)
        val rhsValue = coercion.singletonBoolean(values = rhs)
        return when {
            lhsValue == FhirPathBoolean.FALSE || rhsValue == FhirPathBoolean.TRUE -> result(value = true)
            lhsValue == FhirPathBoolean.TRUE && rhsValue == FhirPathBoolean.FALSE -> result(value = false)
            else -> emptyList()
        }
    }

    private fun result(value: Boolean) = listOf(FhirPathValue.BooleanValue(value = value))

    private companion object {
        const val XOR = "xor"
    }
}
