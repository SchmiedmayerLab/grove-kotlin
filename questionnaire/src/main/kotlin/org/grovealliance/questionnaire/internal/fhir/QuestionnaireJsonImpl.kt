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
import org.grovealliance.questionnaire.QuestionnaireJson

internal class QuestionnaireJsonImpl : QuestionnaireJson {

    override fun decodeQuestionnaire(json: String): Result<Questionnaire> = runCatching {
        Json.decodeFromString(Questionnaire.serializer(), json)
    }

    override fun decodeResponse(json: String): Result<QuestionnaireResponse> = runCatching {
        Json.decodeFromString(QuestionnaireResponse.serializer(), json)
    }

    override fun encodeResponse(response: QuestionnaireResponse): Result<String> = runCatching {
        Json.encodeToString(QuestionnaireResponse.serializer(), response)
    }
}
