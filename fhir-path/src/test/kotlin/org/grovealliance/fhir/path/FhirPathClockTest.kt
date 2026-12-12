//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset
import java.util.TimeZone

class FhirPathClockTest {

    @Test
    fun `reads today in the clock's zone`() {
        // when
        val days = listOf(-8, 9, 0).map { evaluate(source = "today()", offsetHours = it) }

        // then
        assertThat(days).containsExactly(
            listOf(
                FhirPathValue.DateValue(
                    year = 2025,
                    month = 12,
                    day = 31,
                ),
            ),
            listOf(
                FhirPathValue.DateValue(
                    year = 2026,
                    month = 1,
                    day = 1,
                ),
            ),
            listOf(
                FhirPathValue.DateValue(
                    year = 2026,
                    month = 1,
                    day = 1,
                ),
            ),
        ).inOrder()
    }

    @Test
    fun `ignores the device's zone`() {
        // given
        val today = evaluate(source = "today()", offsetHours = -8)
        val now = evaluate(source = "now()", offsetHours = -8)
        val deviceZone = TimeZone.getDefault()

        // when
        val evaluated = try {
            listOf(14, -11).map { offsetHours ->
                TimeZone.setDefault(TimeZone.getTimeZone(ZoneOffset.ofHours(offsetHours)))
                evaluate(source = "today()", offsetHours = -8) to evaluate(source = "now()", offsetHours = -8)
            }
        } finally {
            TimeZone.setDefault(deviceZone)
        }

        // then
        assertThat(evaluated).containsExactly(today to now, today to now)
    }

    @Test
    fun `states the clock's offset in now`() {
        // when
        val now = evaluate(source = "now()", offsetHours = -8)

        // then
        assertThat(now).containsExactly(
            FhirPathValue.DateTimeValue(
                year = 2025,
                month = 12,
                day = 31,
                hour = 23,
                minute = 30,
                second = 0,
                zone = ZoneOffset.ofHours(-8),
            ),
        )
    }

    @Test
    fun `reads the time of day in the clock's zone`() {
        // when
        val time = evaluate(source = "timeOfDay()", offsetHours = 9)

        // then
        assertThat(time).containsExactly(
            FhirPathValue.TimeValue(
                hour = 16,
                minute = 30,
                second = 0,
            ),
        )
    }

    private fun evaluate(
        source: String,
        offsetHours: Int,
    ): List<FhirPathValue> {
        val context = FhirPathEvaluationContextFixtures.create(
            clock = FhirPathClockFixtures.create(
                instant = INSTANT,
                zone = ZoneOffset.ofHours(offsetHours),
            ),
        )
        return FhirPathExpression.parse(source = source).getOrThrow().evaluate(context = context).getOrThrow()
    }

    private companion object {
        val INSTANT: Instant = Instant.parse("2026-01-01T07:30:00Z")
    }
}
