//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

import org.grovealliance.ui.StringResource

/**
 * What is wrong with an answer, with the bound or rule it breaks, for the screen to phrase.
 */
internal sealed interface GroveValidationIssue {

    /**
     * Fewer options picked than [minimum].
     */
    data class TooFewSelections(val minimum: Int) : GroveValidationIssue

    /**
     * More options picked than [maximum].
     */
    data class TooManySelections(val maximum: Int) : GroveValidationIssue

    /**
     * "Other" chosen without its text.
     */
    data object MissingOtherText : GroveValidationIssue

    /**
     * A text shorter than [minimum] characters.
     */
    data class TooShort(val minimum: Int) : GroveValidationIssue

    /**
     * A text longer than [maximum] characters.
     */
    data class TooLong(val maximum: Int) : GroveValidationIssue

    /**
     * A text whose length lies outside [minimum] to [maximum] characters.
     */
    data class LengthOutOfRange(
        val minimum: Int,
        val maximum: Int,
    ) : GroveValidationIssue

    /**
     * A text not in the form the question asks for, described by [format].
     */
    data class UnexpectedFormat(val format: Format) : GroveValidationIssue

    /**
     * A date or time before [minimum].
     */
    data class TooEarly(val minimum: GroveTemporalValue) : GroveValidationIssue

    /**
     * A date or time after [maximum].
     */
    data class TooLate(val maximum: GroveTemporalValue) : GroveValidationIssue

    /**
     * A number below [minimum].
     */
    data class BelowMinimum(val minimum: Double) : GroveValidationIssue

    /**
     * A number above [maximum].
     */
    data class AboveMaximum(val maximum: Double) : GroveValidationIssue

    /**
     * A number with more than [maximum] decimal places.
     */
    data class TooManyDecimalPlaces(val maximum: Int) : GroveValidationIssue

    /**
     * The file [fileName] is larger than [maximumBytes].
     */
    data class FileTooLarge(
        val fileName: String,
        val maximumBytes: Long,
    ) : GroveValidationIssue

    /**
     * A rule of the questionnaire that the answer breaks, with the questionnaire's own [message].
     */
    data class Constraint(val message: GroveLocalizedText) : GroveValidationIssue

    /**
     * The [message] an app-defined question kind gives for an answer it doesn't accept.
     */
    data class Custom(val message: StringResource) : GroveValidationIssue

    /**
     * The form a text answer is expected in.
     */
    enum class Format {
        WebAddress,
        Email,
        Phone,
        Number,
        Other,
    }
}
