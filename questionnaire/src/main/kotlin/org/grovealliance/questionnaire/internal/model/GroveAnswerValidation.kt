//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

/**
 * Whether an answer is accepted. An [Incomplete] one is flagged only once the participant tries to
 * move on.
 */
internal sealed interface GroveAnswerValidation {

    data object Valid : GroveAnswerValidation

    data class Invalid(val issue: GroveValidationIssue) : GroveAnswerValidation

    data class Incomplete(val issue: GroveValidationIssue) : GroveAnswerValidation
}
