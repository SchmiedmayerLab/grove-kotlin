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
 * The comparison and collection operators: `=`, `!=`, `~`, `!~`, `<`, `<=`, `>`, `>=`, `in`, `contains`, `|`,
 * `is` and `as`.
 */
internal class Comparison(
    private val coercion: Coercion,
) {

    /**
     * Compares two single values; an empty collection when they cannot be ordered against each other.
     */
    fun inequality(
        operator: String,
        lhs: FhirPathValue,
        rhs: FhirPathValue,
    ): List<FhirPathValue> {
        val comparison = lhs.fhirCompare(other = rhs) ?: return emptyList()
        val result = when (operator) {
            "<" -> comparison < 0
            ">" -> comparison > 0
            "<=" -> comparison <= 0
            ">=" -> comparison >= 0
            else -> throw FhirPathEvaluationError.Unsupported(feature = "operator '$operator'")
        }
        return listOf(FhirPathValue.BooleanValue(value = result))
    }

    /**
     * Compares two collections item by item. Equivalence (`~`, `!~`) compares strings ignoring case and treats two
     * empty collections as equivalent.
     */
    fun equality(
        operator: String,
        lhs: List<FhirPathValue>,
        rhs: List<FhirPathValue>,
    ): List<FhirPathValue> {
        val equivalence = operator == EQUIVALENT || operator == NOT_EQUIVALENT
        val equal = equal(
            lhs = lhs,
            rhs = rhs,
            equivalence = equivalence,
        )
        return when {
            equal == FhirPathBoolean.EMPTY && equivalence -> listOf(FhirPathValue.BooleanValue(value = operator != EQUIVALENT))
            equal == FhirPathBoolean.EMPTY -> emptyList()
            operator == EQUAL || operator == EQUIVALENT -> listOf(FhirPathValue.BooleanValue(value = equal == FhirPathBoolean.TRUE))
            operator == NOT_EQUAL || operator == NOT_EQUIVALENT ->
                listOf(FhirPathValue.BooleanValue(value = equal != FhirPathBoolean.TRUE))
            else -> throw FhirPathEvaluationError.Unsupported(feature = "operator '$operator'")
        }
    }

    fun membership(
        operator: String,
        lhs: List<FhirPathValue>,
        rhs: List<FhirPathValue>,
    ): List<FhirPathValue> {
        val isIn = operator == IN
        val needles = if (isIn) lhs else rhs
        val haystack = if (isIn) rhs else lhs
        return when {
            needles.isEmpty() && isIn -> emptyList()
            needles.isEmpty() -> listOf(FhirPathValue.BooleanValue(value = false))
            else -> listOf(
                FhirPathValue.BooleanValue(
                    value = needles.all { needle -> haystack.any { it.fhirEquals(other = needle) == FhirPathBoolean.TRUE } },
                ),
            )
        }
    }

    /**
     * Both collections' items without repeats, the left ones first.
     */
    fun union(
        lhs: List<FhirPathValue>,
        rhs: List<FhirPathValue>,
    ): List<FhirPathValue> = lhs + rhs.filter { it !in lhs }.distinct()

    /**
     * `is` (whether the single value is of the type) or `as` (the values of the type).
     */
    fun type(
        operator: String,
        values: List<FhirPathValue>,
        typeName: String,
    ): List<FhirPathValue> = when (operator) {
        IS -> coercion.singleton(values = values)
            ?.let { listOf(FhirPathValue.BooleanValue(value = coercion.matchesType(value = it, name = typeName))) }
            .orEmpty()
        AS -> values.filter { coercion.matchesType(value = it, name = typeName) }
        else -> throw FhirPathEvaluationError.Unsupported(feature = "operator '$operator'")
    }

    private fun equal(
        lhs: List<FhirPathValue>,
        rhs: List<FhirPathValue>,
        equivalence: Boolean,
    ): FhirPathBoolean = when {
        lhs.isNotEmpty() && rhs.isNotEmpty() -> allEqual(
            lhs = lhs,
            rhs = rhs,
            equivalence = equivalence,
        )
        equivalence -> FhirPathBoolean.of(value = lhs.isEmpty() && rhs.isEmpty())
        else -> FhirPathBoolean.EMPTY
    }

    /**
     * Whether same-sized collections are equal item by item: [FhirPathBoolean.EMPTY] as soon as a pair cannot be
     * compared, before any later pair that differs.
     */
    private fun allEqual(
        lhs: List<FhirPathValue>,
        rhs: List<FhirPathValue>,
        equivalence: Boolean,
    ): FhirPathBoolean {
        if (lhs.size != rhs.size) return FhirPathBoolean.FALSE
        for ((lhsValue, rhsValue) in lhs.zip(rhs)) {
            val equal = if (equivalence && lhsValue is FhirPathValue.StringValue && rhsValue is FhirPathValue.StringValue) {
                FhirPathBoolean.of(value = lhsValue.value.lowercase() == rhsValue.value.lowercase())
            } else {
                lhsValue.fhirEquals(other = rhsValue)
            }
            if (equal != FhirPathBoolean.TRUE) return equal
        }
        return FhirPathBoolean.TRUE
    }

    private companion object {
        const val EQUAL = "="
        const val NOT_EQUAL = "!="
        const val EQUIVALENT = "~"
        const val NOT_EQUIVALENT = "!~"
        const val IN = "in"
        const val IS = "is"
        const val AS = "as"
    }
}
