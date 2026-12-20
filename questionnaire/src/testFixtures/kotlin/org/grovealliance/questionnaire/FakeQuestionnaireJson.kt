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

/**
 * A [QuestionnaireJson] answering every call with the results set on it, and recording the JSON it
 * was asked to decode.
 */
class FakeQuestionnaireJson : QuestionnaireJson {
    private var questionnaire: Result<Questionnaire> = Result.failure(IllegalStateException("No questionnaire"))
    private var response: Result<QuestionnaireResponse> = Result.failure(IllegalStateException("No response"))
    private var encodedResponse: Result<String> = Result.failure(IllegalStateException("No encoded response"))
    private val decoded = mutableListOf<String>()

    /**
     * The JSON passed to [decodeQuestionnaire] and [decodeResponse], in order.
     */
    val decodedJson: List<String> get() = decoded.toList()

    override fun decodeQuestionnaire(json: String): Result<Questionnaire> {
        decoded.add(json)
        return questionnaire
    }

    override fun decodeResponse(json: String): Result<QuestionnaireResponse> {
        decoded.add(json)
        return response
    }

    override fun encodeResponse(response: QuestionnaireResponse): Result<String> = encodedResponse

    /**
     * Sets the result of [decodeQuestionnaire].
     */
    fun setQuestionnaire(questionnaire: Result<Questionnaire>) {
        this.questionnaire = questionnaire
    }

    /**
     * Sets the result of [decodeResponse].
     */
    fun setResponse(response: Result<QuestionnaireResponse>) {
        this.response = response
    }

    /**
     * Sets the result of [encodeResponse].
     */
    fun setEncodedResponse(encodedResponse: Result<String>) {
        this.encodedResponse = encodedResponse
    }
}
