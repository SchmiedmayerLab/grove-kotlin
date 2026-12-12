//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire

import dev.ohs.fhir.model.r4.Questionnaire
import dev.ohs.fhir.model.r4.QuestionnaireResponse
import org.grovealliance.questionnaire.fixtures.QuestionnaireFixtures

/**
 * Questionnaire screen configurations for tests, with every field defaulted.
 */
object QuestionnaireConfigFixtures {
    fun create(
        questionnaire: Questionnaire = QuestionnaireFixtures.create(),
        responseContext: QuestionnaireConfig.ResponseContext = QuestionnaireConfig.ResponseContext(),
        onSubmit: suspend (QuestionnaireResponse) -> Result<Unit> = { Result.success(Unit) },
    ): QuestionnaireConfig = QuestionnaireConfig(
        questionnaire = questionnaire,
        responseContext = responseContext,
        onSubmit = onSubmit,
    )
}
