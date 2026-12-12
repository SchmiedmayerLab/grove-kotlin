//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.validation

import com.google.common.truth.Truth.assertWithMessage
import dev.ohs.fhir.model.r4.QuestionnaireResponse
import kotlinx.serialization.json.Json
import org.grovealliance.questionnaire.internal.fhir.FhirMapperFixtures
import org.grovealliance.questionnaire.internal.fhir.FhirNodeMapper
import org.grovealliance.questionnaire.internal.fhir.FhirResponseAnswerMapper
import org.grovealliance.questionnaire.internal.fhir.QuestionnaireExamples
import org.grovealliance.questionnaire.internal.model.GroveAnswerComparator
import org.grovealliance.questionnaire.internal.model.GroveAnswerValidator
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireEvaluatorImpl
import org.junit.Test
import java.io.File

class QuestionnaireResponseGoldenTest {
    private val json = Json { prettyPrint = true }
    private val validator = QuestionnaireValidatorImpl(
        mapper = FhirMapperFixtures.createQuestionnaireMapper(),
        expressionEvaluators = FhirMapperFixtures.createExpressionEvaluatorFactory(),
        evaluator = GroveQuestionnaireEvaluatorImpl(comparator = GroveAnswerComparator(), validator = GroveAnswerValidator()),
        answers = FhirResponseAnswerMapper(nodes = FhirNodeMapper(), results = FhirMapperFixtures.createResultMapper()),
    )

    @Test
    fun `the example questionnaires export their answers as recorded`() {
        // given
        val names = QuestionnaireExamples.exampleFiles

        // when
        val exported = names.associateWith { name ->
            val given = json.decodeFromString(QuestionnaireResponse.serializer(), File(RESPONSES, "$name.json").readText())
            validator.validate(QuestionnaireExamples.example(name), given).response?.let(::withoutIdentifierValue)
        }

        // then
        exported.forEach { (name, response) ->
            val actual = response?.let { json.encodeToString(QuestionnaireResponse.serializer(), it) + "\n" }
            val golden = File(GOLDENS, "$name.json")
            if (System.getProperty("questionnaire.goldens.record") == "true") actual?.let(golden::writeText)
            assertWithMessage(name).that(actual).isEqualTo(golden.takeIf { it.exists() }?.readText())
        }
    }

    private fun withoutIdentifierValue(response: QuestionnaireResponse): QuestionnaireResponse =
        response.copy(identifier = response.identifier?.copy(value = null))

    private companion object {
        const val RESPONSES = "src/test/resources/responses"
        const val GOLDENS = "src/test/resources/goldens"
    }
}
