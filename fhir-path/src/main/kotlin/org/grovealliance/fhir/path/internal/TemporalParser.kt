//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path.internal

import org.grovealliance.fhir.path.FhirPathValue
import java.time.YearMonth
import java.time.ZoneOffset

/**
 * Reads dates, date-times and times written as FHIRPath literals (`@2026-01-15T10:30:00+01:00`, `@T10:30`) or in
 * the FHIR format (`2026-01-15`, `10:30:00`). Fractional seconds are not supported.
 */
internal class TemporalParser {

    /**
     * The value [text] states, or `null` when it states none.
     */
    fun parse(text: String): FhirPathValue? =
        read(literal = if (text.startsWith(prefix = "@")) text else "@$text") ?: read(literal = "@T$text")

    private fun read(literal: String): FhirPathValue? = runCatching { Reader(text = literal).value() }.getOrNull()

    private class InvalidLiteral : Exception()

    /**
     * One pass over a literal, failing with [InvalidLiteral] at the first part that is malformed or out of range.
     * Text after a complete time, or after a time's zone, is not read.
     */
    private class Reader(private val text: String) {
        private var position = 0

        private val current: Char?
            get() = text.getOrNull(position)

        fun value(): FhirPathValue {
            expect(character = '@')
            if (accept(character = 'T')) return time()
            val date = date()
            return when {
                position >= text.length -> date
                accept(character = 'T') -> dateTime(date = date)
                else -> throw InvalidLiteral()
            }
        }

        private fun dateTime(date: FhirPathValue.DateValue): FhirPathValue.DateTimeValue {
            val time = if (position < text.length) time() else null
            val zone = if (time != null && position < text.length) zone() else null
            return FhirPathValue.DateTimeValue(
                year = date.year,
                month = date.month,
                day = date.day,
                hour = time?.hour,
                minute = time?.minute,
                second = time?.second,
                zone = zone,
            )
        }

        private fun date(): FhirPathValue.DateValue {
            val year = number(range = YEARS)
            val month = if (accept(character = '-')) number(range = MONTHS) else null
            val day = if (month != null && accept(character = '-')) number(range = DAYS) else null
            if (month != null && day != null && !YearMonth.of(year, month).isValidDay(day)) throw InvalidLiteral()
            return FhirPathValue.DateValue(
                year = year,
                month = month,
                day = day,
            )
        }

        private fun time(): FhirPathValue.TimeValue {
            val hour = number(range = HOURS)
            val minute = if (accept(character = ':')) number(range = MINUTES) else null
            val second = if (minute != null && accept(character = ':')) number(range = MINUTES) else null
            if (second != null && current == '.') throw InvalidLiteral()
            return FhirPathValue.TimeValue(
                hour = hour,
                minute = minute,
                second = second,
            )
        }

        private fun zone(): ZoneOffset {
            if (accept(character = 'Z')) return ZoneOffset.UTC
            val sign = when {
                accept(character = '+') -> 1
                accept(character = '-') -> -1
                else -> throw InvalidLiteral()
            }
            val hours = number(range = OFFSET_HOURS)
            expect(character = ':')
            val minutes = number(range = MINUTES)
            if (hours == OFFSET_HOURS.last && minutes != 0) throw InvalidLiteral()
            return ZoneOffset.ofTotalSeconds(sign * (hours * SECONDS_PER_HOUR + minutes * SECONDS_PER_MINUTE))
        }

        /**
         * The run of ASCII digits at the position, which must be one and lie in [range].
         */
        private fun number(range: IntRange): Int {
            val start = position
            while (current?.let { it in '0'..'9' } == true) position++
            val value = text.substring(start, position).toLongOrNull()
            if (value == null || value !in range.first.toLong()..range.last.toLong()) throw InvalidLiteral()
            return value.toInt()
        }

        private fun accept(character: Char): Boolean = (current == character).also { if (it) position++ }

        private fun expect(character: Char) {
            if (!accept(character = character)) throw InvalidLiteral()
        }
    }

    private companion object {
        val YEARS = 1..9999
        val MONTHS = 1..12
        val DAYS = 1..31
        val HOURS = 0..23
        val MINUTES = 0..59
        val OFFSET_HOURS = 0..14
        const val SECONDS_PER_HOUR = 3600
        const val SECONDS_PER_MINUTE = 60
    }
}
