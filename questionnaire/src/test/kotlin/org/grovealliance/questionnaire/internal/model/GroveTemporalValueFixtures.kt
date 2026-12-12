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
 * Dates and times for tests, one per kind; neutral values on 1 January 2026.
 */
internal object GroveTemporalValueFixtures {

    fun createDate(date: LocalDate = LocalDate.of(2026, 1, 1)): GroveTemporalValue.Date = GroveTemporalValue.Date(date = date)

    fun createTime(time: LocalTime = LocalTime.of(9, 0)): GroveTemporalValue.Time = GroveTemporalValue.Time(time = time)

    fun createDateTime(
        dateTime: LocalDateTime = LocalDateTime.of(2026, 1, 1, 9, 0),
    ): GroveTemporalValue.DateTime = GroveTemporalValue.DateTime(dateTime = dateTime)
}
