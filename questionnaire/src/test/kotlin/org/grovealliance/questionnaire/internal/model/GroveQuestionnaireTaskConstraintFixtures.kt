//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

/**
 * Constraints for tests, with every field defaulted: an error rule that always holds.
 */
internal object GroveQuestionnaireTaskConstraintFixtures {

    fun create(
        expression: String = "true",
        message: GroveLocalizedText = GroveLocalizedTextFixtures.create(),
        severity: GroveQuestionnaireTask.Constraint.Severity = GroveQuestionnaireTask.Constraint.Severity.Error,
        key: String? = null,
    ): GroveQuestionnaireTask.Constraint = GroveQuestionnaireTask.Constraint(
        expression = expression,
        message = message,
        severity = severity,
        key = key,
    )
}
