//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * A date, a time of day or both, as answers, answer options, bounds and conditions carry them.
 */
internal sealed interface GroveTemporalValue {

    data class Date(val date: LocalDate) : GroveTemporalValue

    data class Time(val time: LocalTime) : GroveTemporalValue

    data class DateTime(val dateTime: LocalDateTime) : GroveTemporalValue

    /**
     * The time of day of this value; midnight for a date.
     */
    fun asTime(): LocalTime = when (this) {
        is Time -> time
        is DateTime -> dateTime.toLocalTime()
        is Date -> LocalTime.MIDNIGHT
    }

    /**
     * The date of this value; the first day of year 1 for a time.
     */
    fun asDate(): LocalDate = when (this) {
        is Date -> date
        is DateTime -> dateTime.toLocalDate()
        is Time -> NO_DATE
    }

    /**
     * The date and time of this value; the start of the day for a date, the first day of year 1 for
     * a time.
     */
    fun asDateTime(): LocalDateTime = when (this) {
        is DateTime -> dateTime
        is Date -> date.atStartOfDay()
        is Time -> NO_DATE.atTime(time)
    }

    private companion object {
        val NO_DATE: LocalDate = LocalDate.of(1, 1, 1)
    }
}
