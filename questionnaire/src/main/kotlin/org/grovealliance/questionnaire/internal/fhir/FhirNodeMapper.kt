//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.fhir

import dev.ohs.fhir.model.r4.Questionnaire
import dev.ohs.fhir.model.r4.QuestionnaireResponse
import kotlinx.serialization.json.Json
import org.grovealliance.fhir.path.FhirPathNode

/**
 * Maps questionnaires and responses to the FHIR JSON tree FHIRPath expressions read.
 */
internal class FhirNodeMapper {

    private val json = Json

    /**
     * [questionnaire] as a FHIRPath node; a failure when it can't be encoded.
     */
    fun mapQuestionnaire(questionnaire: Questionnaire): Result<FhirPathNode> = runCatching {
        FhirPathNode.from(json = json.encodeToJsonElement(Questionnaire.serializer(), questionnaire))
    }

    /**
     * [response] as a FHIRPath node; a failure when it can't be encoded.
     */
    fun mapResponse(response: QuestionnaireResponse): Result<FhirPathNode> = runCatching {
        FhirPathNode.from(json = json.encodeToJsonElement(QuestionnaireResponse.serializer(), response))
    }
}
