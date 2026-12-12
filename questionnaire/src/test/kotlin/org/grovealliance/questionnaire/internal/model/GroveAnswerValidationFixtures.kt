//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

/**
 * Validation results for tests, one per result that carries an issue.
 */
internal object GroveAnswerValidationFixtures {

    fun createInvalid(
        issue: GroveValidationIssue = GroveValidationIssueFixtures.createConstraint(),
    ): GroveAnswerValidation.Invalid = GroveAnswerValidation.Invalid(issue = issue)

    fun createIncomplete(
        issue: GroveValidationIssue = GroveValidationIssue.MissingOtherText,
    ): GroveAnswerValidation.Incomplete = GroveAnswerValidation.Incomplete(issue = issue)
}
