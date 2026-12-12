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
import dev.ohs.fhir.model.r4.Reference

/**
 * What a questionnaire screen shows and where its answers go.
 *
 * @param onSubmit receives the completed response; on failure the screen stays open with the
 *   answers kept
 */
data class QuestionnaireConfig(
    val questionnaire: Questionnaire,
    val responseContext: ResponseContext = ResponseContext(),
    val onSubmit: suspend (QuestionnaireResponse) -> Result<Unit>,
) {

    /**
     * Who a submitted response is about, who recorded it and who supplied the answers.
     */
    data class ResponseContext(
        val subject: Reference? = null,
        val author: Reference? = null,
        val source: Reference? = null,
    )
}
