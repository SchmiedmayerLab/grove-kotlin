//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path.internal

import org.grovealliance.fhir.path.FhirPathValue
import java.math.BigDecimal

/**
 * The magnitudes arithmetic works on: those of a 128-bit decimal. A number outside them, such as `1e999999999` in a
 * resource, can still be compared and read, but calculating with it yields an empty collection.
 */
internal class DecimalRange {

    fun contains(value: BigDecimal): Boolean = value.signum() == 0 ||
        value.precision().toLong() - value.scale() - 1 in -MAX_EXPONENT..MAX_EXPONENT

    /**
     * Whether every number among [values] is within the range; values that are not numbers are.
     */
    fun containsAll(
        vararg values: FhirPathValue,
    ): Boolean = values.all { value -> value.decimalValue?.let { contains(value = it) } ?: true }

    companion object {
        const val MAX_EXPONENT = 6144L
    }
}
