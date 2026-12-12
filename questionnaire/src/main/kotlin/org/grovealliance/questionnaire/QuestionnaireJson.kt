//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire

import android.content.Context
import dev.ohs.fhir.model.r4.Questionnaire
import dev.ohs.fhir.model.r4.QuestionnaireResponse
import org.grovealliance.core.DefaultInitializer
import org.grovealliance.questionnaire.internal.fhir.QuestionnaireJsonImpl

/**
 * Reads and writes the FHIR JSON of questionnaires and their responses. Reading is strict: a document
 * with an element the R4 resource doesn't define fails. Available from the dependency graph without
 * registration.
 */
interface QuestionnaireJson {

    /**
     * The questionnaire [json] describes; a failure when it isn't a valid R4 questionnaire.
     */
    fun decodeQuestionnaire(json: String): Result<Questionnaire>

    /**
     * The response [json] describes; a failure when it isn't a valid R4 questionnaire response.
     */
    fun decodeResponse(json: String): Result<QuestionnaireResponse>

    /**
     * [response] as compact FHIR JSON; a failure when it can't be encoded.
     */
    fun encodeResponse(response: QuestionnaireResponse): Result<String>

    companion object : DefaultInitializer<QuestionnaireJson> {
        override fun create(context: Context): QuestionnaireJson = QuestionnaireJsonImpl()
    }
}
