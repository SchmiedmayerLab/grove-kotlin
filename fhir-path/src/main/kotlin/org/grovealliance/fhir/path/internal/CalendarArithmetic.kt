//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path.internal

import org.grovealliance.fhir.path.FhirPathEvaluationError
import org.grovealliance.fhir.path.FhirPathValue
import java.time.DateTimeException
import java.time.LocalDateTime
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import java.time.temporal.Temporal

/**
 * Adds a calendar duration (`3 months`, `1 'wk'`) to a date, date-time or time. Hours and shorter move a zoned
 * date-time by elapsed time, days and longer by the calendar; the result states every part its type has.
 */
internal class CalendarArithmetic {

    fun add(
        temporal: FhirPathValue,
        duration: FhirPathValue,
        subtract: Boolean,
        operator: String,
    ): FhirPathValue {
        val quantity = duration as? FhirPathValue.Quantity
            ?: throw FhirPathEvaluationError.TypeMismatch(detail = "Cannot apply '$operator' to $temporal and $duration")
        val count = count(quantity = quantity)
        val unit = unit(quantity = quantity)
        return runCatching {
            shift(
                temporal = temporal,
                count = if (subtract) Math.negateExact(count) else count,
                unit = unit,
            )
        }.getOrElse { throw failure(error = it) }
    }

    private fun count(quantity: FhirPathValue.Quantity): Long = quantity.value
        .takeIf { it.stripTrailingZeros().scale() <= 0 }
        ?.let { runCatching { it.longValueExact() }.getOrNull() }
        ?: throw FhirPathEvaluationError.TypeMismatch(detail = "Calendar arithmetic requires a whole number of units")

    private fun unit(quantity: FhirPathValue.Quantity): ChronoUnit = UNITS[quantity.unit]
        ?: throw FhirPathEvaluationError.TypeMismatch(detail = "Unsupported calendar unit '${quantity.unit}'")

    /**
     * A result out of the calendar's range as a [FhirPathEvaluationError.TypeMismatch]; any other error as itself.
     */
    private fun failure(error: Throwable): Throwable = if (error is ArithmeticException || error is DateTimeException) {
        FhirPathEvaluationError.TypeMismatch(detail = "Date arithmetic failed: ${error.message}")
    } else {
        error
    }

    private fun shift(
        temporal: FhirPathValue,
        count: Long,
        unit: ChronoUnit,
    ): FhirPathValue = when (temporal) {
        is FhirPathValue.DateValue -> LocalDateTime.of(temporal.year, temporal.month ?: 1, temporal.day ?: 1, 0, 0)
            .plus(count, unit)
            .let {
                FhirPathValue.DateValue(
                    year = it.year,
                    month = it.monthValue,
                    day = it.dayOfMonth,
                )
            }
        is FhirPathValue.TimeValue -> LocalDateTime.of(TIME_BASE_YEAR, 1, 1, temporal.hour, temporal.minute ?: 0, temporal.second ?: 0)
            .plus(count, unit)
            .let {
                FhirPathValue.TimeValue(
                    hour = it.hour,
                    minute = it.minute,
                    second = it.second,
                )
            }
        is FhirPathValue.DateTimeValue -> dateTime(
            value = temporal,
            count = count,
            unit = unit,
        )
        else -> throw FhirPathEvaluationError.TypeMismatch(detail = "Calendar arithmetic on a non-temporal value")
    }

    private fun dateTime(
        value: FhirPathValue.DateTimeValue,
        count: Long,
        unit: ChronoUnit,
    ): FhirPathValue.DateTimeValue {
        val local = LocalDateTime.of(value.year, value.month ?: 1, value.day ?: 1, value.hour ?: 0, value.minute ?: 0, value.second ?: 0)
        val shifted: Temporal = value.zone?.let { ZonedDateTime.of(local, it).plus(count, unit) } ?: local.plus(count, unit)
        val result = (shifted as? ZonedDateTime)?.toLocalDateTime() ?: shifted as LocalDateTime
        return FhirPathValue.DateTimeValue(
            year = result.year,
            month = result.monthValue,
            day = result.dayOfMonth,
            hour = result.hour,
            minute = result.minute,
            second = result.second,
            zone = value.zone,
        )
    }

    private companion object {
        const val TIME_BASE_YEAR = 2000
        val UNITS = mapOf(
            "year" to ChronoUnit.YEARS,
            "years" to ChronoUnit.YEARS,
            "a" to ChronoUnit.YEARS,
            "month" to ChronoUnit.MONTHS,
            "months" to ChronoUnit.MONTHS,
            "mo" to ChronoUnit.MONTHS,
            "week" to ChronoUnit.WEEKS,
            "weeks" to ChronoUnit.WEEKS,
            "wk" to ChronoUnit.WEEKS,
            "day" to ChronoUnit.DAYS,
            "days" to ChronoUnit.DAYS,
            "d" to ChronoUnit.DAYS,
            "hour" to ChronoUnit.HOURS,
            "hours" to ChronoUnit.HOURS,
            "h" to ChronoUnit.HOURS,
            "minute" to ChronoUnit.MINUTES,
            "minutes" to ChronoUnit.MINUTES,
            "min" to ChronoUnit.MINUTES,
            "second" to ChronoUnit.SECONDS,
            "seconds" to ChronoUnit.SECONDS,
            "s" to ChronoUnit.SECONDS,
        )
    }
}
