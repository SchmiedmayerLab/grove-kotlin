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

class FhirPathDateTest {
    private val context = FhirPathEvaluationContextFixtures.create(
        clock = FhirPathClockFixtures.create(
            instant = Instant.parse("2026-01-01T00:00:00Z"),
            zone = ZoneOffset.UTC,
        ),
    )

    @Test
    fun `reads date-time literals with their offsets`() {
        // when
        val values = listOf(
            "@1998-06-02T13:15:00-05:00",
            "@1998-06-03T02:15:00+08:00",
            "@1998-06-02T18:15:00Z",
            "@2017-11-05T01:30:00-04:00",
        ).map { evaluate(source = it).single() }

        // then
        assertThat(values).containsExactly(
            dateTime(year = 1998, month = 6, day = 2, hour = 13, minute = 15, offsetHours = -5),
            dateTime(year = 1998, month = 6, day = 3, hour = 2, minute = 15, offsetHours = 8),
            dateTime(year = 1998, month = 6, day = 2, hour = 18, minute = 15, offsetHours = 0),
            dateTime(year = 2017, month = 11, day = 5, hour = 1, minute = 30, offsetHours = -4),
        ).inOrder()
    }

    @Test
    fun `fails on malformed literals`() {
        // when
        val zonedDate = expression(source = "@1998-06-02Z").evaluate(context = context)
        val emptyTime = FhirPathExpression.parse(source = "@T")

        // then
        assertThat(zonedDate.exceptionOrNull()).isInstanceOf(FhirPathEvaluationError.MalformedExpression::class.java)
        assertThat(emptyTime.exceptionOrNull()).isInstanceOf(FhirPathEvaluationError.SyntaxError::class.java)
    }

    @Test
    fun `reads dates without a time`() {
        // when
        val values = listOf("today()", "@1998-06-02", "@2024-12-05").map { evaluate(source = it).single() }

        // then
        assertThat(values.map { it::class }).containsExactly(
            FhirPathValue.DateValue::class,
            FhirPathValue.DateValue::class,
            FhirPathValue.DateValue::class,
        )
    }

    @Test
    fun `reads times of day`() {
        // when
        val values = listOf("timeOfDay()", "@T10:30:00", "@T11:21:09", "@T14:34:28").map { evaluate(source = it).single() }

        // then
        assertThat(values).containsExactly(
            time(hour = 0, minute = 0, second = 0),
            time(hour = 10, minute = 30, second = 0),
            time(hour = 11, minute = 21, second = 9),
            time(hour = 14, minute = 34, second = 28),
        ).inOrder()
    }

    @Test
    fun `shifts today by calendar durations`() {
        // when
        val added = evaluate(source = "today() + 3 months")
        val subtracted = evaluate(source = "today() - 3 months")
        val negated = evaluate(source = "today() + (- 3 months)")

        // then
        assertThat(added).containsExactly(date(year = 2026, month = 4, day = 1))
        assertThat(subtracted).containsExactly(date(year = 2025, month = 10, day = 1))
        assertThat(negated).isEqualTo(subtracted)
    }

    @Test
    fun `reads now from the clock`() {
        // when
        val now = evaluate(source = "now()")

        // then
        assertThat(now).containsExactly(dateTime(year = 2026, month = 1, day = 1, hour = 0, minute = 0, offsetHours = 0))
    }

    @Test
    fun `shifts fixed date-times and dates`() {
        // when / then
        assertThat(evaluate(source = "@2015-02-04T14:34:28+00:00 + 0 minutes"))
            .containsExactly(dateTime(year = 2015, month = 2, day = 4, hour = 14, minute = 34, second = 28, offsetHours = 0))
        assertThat(evaluate(source = "@2015-02-04T14:34:28+00:00 + 3 minutes"))
            .containsExactly(dateTime(year = 2015, month = 2, day = 4, hour = 14, minute = 37, second = 28, offsetHours = 0))
        assertThat(evaluate(source = "@2015-02-04 + 1 day")).containsExactly(date(year = 2015, month = 2, day = 5))
        assertThat(evaluate(source = "@2015-02-04 + 2 days")).containsExactly(date(year = 2015, month = 2, day = 6))
        assertThat(evaluate(source = "@2015-02-04 - 7 days")).containsExactly(date(year = 2015, month = 1, day = 28))
        assertThat(evaluate(source = "@2015-02-04 - 7 weeks")).containsExactly(date(year = 2014, month = 12, day = 17))
    }

    @Test
    fun `compares today with itself`() {
        // when
        val equal = evaluate(source = "today() = today()")

        // then
        assertThat(equal).containsExactly(FhirPathValue.BooleanValue(value = true))
    }

    private fun expression(source: String) = FhirPathExpression.parse(source = source).getOrThrow()

    private fun evaluate(source: String) = expression(source = source).evaluate(context = context).getOrThrow()

    private fun date(
        year: Int,
        month: Int,
        day: Int,
    ) = FhirPathValue.DateValue(
        year = year,
        month = month,
        day = day,
    )

    private fun time(
        hour: Int,
        minute: Int,
        second: Int,
    ) = FhirPathValue.TimeValue(
        hour = hour,
        minute = minute,
        second = second,
    )

    @Suppress("detekt:LongParameterList")
    private fun dateTime(
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        second: Int = 0,
        offsetHours: Int,
    ) = FhirPathValue.DateTimeValue(
        year = year,
        month = month,
        day = day,
        hour = hour,
        minute = minute,
        second = second,
        zone = ZoneOffset.ofHours(offsetHours),
    )
}
