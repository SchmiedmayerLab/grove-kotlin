//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path.internal

import com.google.common.truth.Truth.assertThat
import org.grovealliance.fhir.path.FhirPathValue
import org.junit.Test
import java.time.ZoneOffset

class TemporalParserTest {
    private val parser = TemporalParser()

    @Test
    fun `reads date-times with their offsets`() {
        // when / then
        assertThat(parser.parse(text = "@1998-06-02T13:15:00-05:00")).isEqualTo(
            dateTime(day = 2, hour = 13, minute = 15, zone = ZoneOffset.ofHours(-5)),
        )
        assertThat(parser.parse(text = "@1998-06-03T02:15:00+08:00")).isEqualTo(
            dateTime(day = 3, hour = 2, minute = 15, zone = ZoneOffset.ofHours(8)),
        )
        assertThat(parser.parse(text = "@1998-06-02T18:15:00Z")).isEqualTo(
            dateTime(day = 2, hour = 18, minute = 15, zone = ZoneOffset.UTC),
        )
    }

    @Test
    fun `reads times of day`() {
        // when / then
        assertThat(parser.parse(text = "@T10:30:00")).isEqualTo(
            FhirPathValue.TimeValue(
                hour = 10,
                minute = 30,
                second = 0,
            ),
        )
        assertThat(parser.parse(text = "@T14:34:28")).isEqualTo(
            FhirPathValue.TimeValue(
                hour = 14,
                minute = 34,
                second = 28,
            ),
        )
    }

    @Test
    fun `keeps the precision a literal states`() {
        // when / then
        assertThat(parser.parse(text = "@2026")).isEqualTo(FhirPathValue.DateValue(year = 2026))
        assertThat(parser.parse(text = "@2026-01")).isEqualTo(
            FhirPathValue.DateValue(
                year = 2026,
                month = 1,
            ),
        )
        assertThat(parser.parse(text = "@2026-01-15T")).isEqualTo(
            FhirPathValue.DateTimeValue(
                year = 2026,
                month = 1,
                day = 15,
            ),
        )
        assertThat(parser.parse(text = "@T10")).isEqualTo(FhirPathValue.TimeValue(hour = 10))
        assertThat(parser.parse(text = "@T10:30")).isEqualTo(
            FhirPathValue.TimeValue(
                hour = 10,
                minute = 30,
            ),
        )
    }

    @Test
    fun `reads values in the FHIR format`() {
        // when / then
        assertThat(parser.parse(text = "2026-01-15")).isEqualTo(
            FhirPathValue.DateValue(
                year = 2026,
                month = 1,
                day = 15,
            ),
        )
        assertThat(parser.parse(text = "13:30")).isEqualTo(
            FhirPathValue.TimeValue(
                hour = 13,
                minute = 30,
            ),
        )
    }

    @Test
    fun `rejects parts out of range`() {
        // when
        val values = listOf(
            "@0000",
            "@2026-00",
            "@2026-13",
            "@2026-02-29",
            "@2026-04-31",
            "@T24:00",
            "@T10:60",
            "@2026-01-01T10:00+14:30",
            "@2026-01-01T10:00-15:00",
            "@" + "9".repeat(100),
        ).map { parser.parse(text = it) }

        // then
        assertThat(values.filterNotNull()).isEmpty()
    }

    @Test
    fun `accepts a leap day and the widest offset`() {
        // when / then
        assertThat(parser.parse(text = "@2024-02-29")).isEqualTo(
            FhirPathValue.DateValue(
                year = 2024,
                month = 2,
                day = 29,
            ),
        )
        assertThat((parser.parse(text = "@2026-01-01T10:00+14:00") as? FhirPathValue.DateTimeValue)?.zone)
            .isEqualTo(ZoneOffset.ofHours(14))
    }

    @Test
    fun `does not read fractional seconds`() {
        // when
        val value = parser.parse(text = "@2026-01-01T10:00:00.5Z")

        // then
        assertThat(value).isNull()
    }

    private fun dateTime(
        day: Int,
        hour: Int,
        minute: Int,
        zone: ZoneOffset,
    ) = FhirPathValue.DateTimeValue(
        year = 1998,
        month = 6,
        day = day,
        hour = hour,
        minute = minute,
        second = 0,
        zone = zone,
    )
}
