//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.fixtures

import dev.ohs.fhir.model.r4.DateTime
import dev.ohs.fhir.model.r4.Enumeration
import dev.ohs.fhir.model.r4.QuestionnaireResponse
import dev.ohs.fhir.model.r4.terminologies.QuestionnaireResponseStatus

/**
 * FHIR questionnaire responses for tests, with every field defaulted: a response without answers.
 */
object QuestionnaireResponseFixtures {

    fun create(
        authored: DateTime? = null,
        items: List<QuestionnaireResponse.Item> = emptyList(),
    ): QuestionnaireResponse = QuestionnaireResponse(
        status = Enumeration(value = QuestionnaireResponseStatus.Completed),
        authored = authored,
        item = items,
    )
}
