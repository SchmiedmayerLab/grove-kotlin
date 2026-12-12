//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path

import java.time.Instant
import java.time.ZoneId

/**
 * The moment `now()`, `today()` and `timeOfDay()` read. Evaluation never reads the device clock, so every
 * expression evaluated with one clock agrees on the day, and a replay reads the same day on any device.
 *
 * @param instant the instant `now()` denotes
 * @param zone the zone `today()` and `timeOfDay()` are read in and `now()` states its offset in
 */
data class FhirPathClock(
    val instant: Instant,
    val zone: ZoneId,
)
