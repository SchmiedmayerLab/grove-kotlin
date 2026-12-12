//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

/**
 * Validation issues for tests, one per issue that carries a bound or message.
 */
@Suppress("detekt:TooManyFunctions")
internal object GroveValidationIssueFixtures {

    fun createTooFewSelections(minimum: Int = 1): GroveValidationIssue.TooFewSelections =
        GroveValidationIssue.TooFewSelections(minimum = minimum)

    fun createTooManySelections(maximum: Int = 1): GroveValidationIssue.TooManySelections =
        GroveValidationIssue.TooManySelections(maximum = maximum)

    fun createTooShort(minimum: Int = 1): GroveValidationIssue.TooShort = GroveValidationIssue.TooShort(minimum = minimum)

    fun createTooLong(maximum: Int = 1): GroveValidationIssue.TooLong = GroveValidationIssue.TooLong(maximum = maximum)

    fun createLengthOutOfRange(
        minimum: Int = 1,
        maximum: Int = 1,
    ): GroveValidationIssue.LengthOutOfRange = GroveValidationIssue.LengthOutOfRange(minimum = minimum, maximum = maximum)

    fun createUnexpectedFormat(
        format: GroveValidationIssue.Format = GroveValidationIssue.Format.Other,
    ): GroveValidationIssue.UnexpectedFormat = GroveValidationIssue.UnexpectedFormat(format = format)

    fun createTooEarly(
        minimum: GroveTemporalValue = GroveTemporalValueFixtures.createDate(),
    ): GroveValidationIssue.TooEarly = GroveValidationIssue.TooEarly(minimum = minimum)

    fun createTooLate(
        maximum: GroveTemporalValue = GroveTemporalValueFixtures.createDate(),
    ): GroveValidationIssue.TooLate = GroveValidationIssue.TooLate(maximum = maximum)

    fun createBelowMinimum(minimum: Double = 0.0): GroveValidationIssue.BelowMinimum = GroveValidationIssue.BelowMinimum(minimum = minimum)

    fun createAboveMaximum(maximum: Double = 1.0): GroveValidationIssue.AboveMaximum = GroveValidationIssue.AboveMaximum(maximum = maximum)

    fun createTooManyDecimalPlaces(maximum: Int = 0): GroveValidationIssue.TooManyDecimalPlaces =
        GroveValidationIssue.TooManyDecimalPlaces(maximum = maximum)

    fun createFileTooLarge(
        fileName: String = "file.pdf",
        maximumBytes: Long = 1,
    ): GroveValidationIssue.FileTooLarge = GroveValidationIssue.FileTooLarge(fileName = fileName, maximumBytes = maximumBytes)

    fun createConstraint(
        message: GroveLocalizedText = GroveLocalizedTextFixtures.create(),
    ): GroveValidationIssue.Constraint = GroveValidationIssue.Constraint(message = message)
}
