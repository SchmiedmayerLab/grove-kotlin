//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path.internal

import org.grovealliance.fhir.path.FhirPathValue

/**
 * `today()`, `now()` and `timeOfDay()`, read from the evaluation's clock in its zone; `now()` states that zone.
 */
internal class ClockFunctions : FunctionGroup {

    override fun evaluate(call: FunctionCall): List<FhirPathValue>? {
        val time = call.clock.instant.atZone(call.clock.zone)
        return when (call.name) {
            "today" -> listOf(
                FhirPathValue.DateValue(
                    year = time.year,
                    month = time.monthValue,
                    day = time.dayOfMonth,
                ),
            )
            "now" -> listOf(
                FhirPathValue.DateTimeValue(
                    year = time.year,
                    month = time.monthValue,
                    day = time.dayOfMonth,
                    hour = time.hour,
                    minute = time.minute,
                    second = time.second,
                    zone = call.clock.zone,
                ),
            )
            "timeOfDay" -> listOf(
                FhirPathValue.TimeValue(
                    hour = time.hour,
                    minute = time.minute,
                    second = time.second,
                ),
            )
            else -> null
        }
    }
}
