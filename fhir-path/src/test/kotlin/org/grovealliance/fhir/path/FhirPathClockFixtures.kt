//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path

import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * Builds [FhirPathClock]s; by default the epoch in UTC.
 */
object FhirPathClockFixtures {
    fun create(
        instant: Instant = Instant.EPOCH,
        zone: ZoneId = ZoneOffset.UTC,
    ) = FhirPathClock(
        instant = instant,
        zone = zone,
    )
}
