//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.fhir

import com.google.common.truth.Truth.assertWithMessage
import dev.ohs.fhir.model.r4.Questionnaire
import dev.ohs.fhir.model.r4.QuestionnaireResponse
import dev.ohs.fhir.model.r4.ValueSet
import kotlinx.serialization.json.Json
import org.grovealliance.foundation.andThen
import org.grovealliance.questionnaire.FakeQuestionnaireValueSetSource
import org.grovealliance.questionnaire.fixtures.ReferenceFixtures
import org.grovealliance.questionnaire.internal.model.GroveAnswerComparator
import org.grovealliance.questionnaire.internal.model.GroveAnswerValidator
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireEvaluatorImpl
import org.junit.Test
import java.io.File

/**
 * Answers the grove-fhir questionnaire guide's sample questionnaire as its sample response does and
 * writes the submitted response, with the pair it belongs to, for `Scripts/validate-fhir-conformance.sh
 * questionnaire`.
 */
class QuestionnaireConformanceFixtureTest {
    private val json = Json { prettyPrint = true }
    private val valueSets = FakeQuestionnaireValueSetSource()
    private val mapper = FhirMapperFixtures.createQuestionnaireMapper(valueSets = valueSets)
    private val expressionEvaluators = FhirMapperFixtures.createExpressionEvaluatorFactory()
    private val evaluator = GroveQuestionnaireEvaluatorImpl(comparator = GroveAnswerComparator(), validator = GroveAnswerValidator())
    private val answers = FhirResponseAnswerMapper(nodes = FhirNodeMapper(), results = FhirMapperFixtures.createResultMapper())
    private val context = FhirResponseContextFixtures.create(
        subject = ReferenceFixtures.create(reference = "Patient/example"),
        writerContext = FhirWriterContextFixtures.create(),
    )

    @Test
    fun `the guide's sample pair is answered and submitted in the guide's profile`() {
        // given
        val valueSetFiles = listOf(File(GUIDE_PAIR, "value-set.json"))
        valueSetFiles.forEach(::supply)
        val questionnaire = json.decodeFromString(Questionnaire.serializer(), File(GUIDE_PAIR, "questionnaire.json").readText())
        val given = json.decodeFromString(QuestionnaireResponse.serializer(), File(GUIDE_PAIR, "response.json").readText())

        // when
        val response = submitted(questionnaire = questionnaire, given = given)

        // then
        assertWithMessage("guide pair").that(response.exceptionOrNull()).isNull()
        write(
            case = "guide-pair",
            questionnaire = File(GUIDE_PAIR, "questionnaire.json"),
            response = response.getOrThrow(),
            valueSets = valueSetFiles,
        )
    }

    private fun submitted(
        questionnaire: Questionnaire,
        given: QuestionnaireResponse,
    ): Result<QuestionnaireResponse> = mapper.map(questionnaire).andThen { model ->
        answers.map(model, given).andThen { answered ->
            expressionEvaluators.create(questionnaire, model).andThen { expressions ->
                mapper.mapResponse(evaluator.evaluate(model, expressions, answered), context)
            }
        }
    }

    private fun supply(file: File) {
        val valueSet = json.decodeFromString(ValueSet.serializer(), file.readText())
        val url = requireNotNull(valueSet.url?.value) { "Value set ${file.name} has no url" }
        valueSets.setValueSet(canonical = url, valueSet = valueSet)
        valueSet.version?.value?.let { valueSets.setValueSet(canonical = "$url|$it", valueSet = valueSet) }
    }

    private fun write(
        case: String,
        questionnaire: File,
        response: QuestionnaireResponse,
        valueSets: List<File>,
    ) {
        val text = json.encodeToString(QuestionnaireResponse.serializer(), response) + "\n"
        File(OUTPUT, "resources").apply { mkdirs() }.resolve("$case.json").writeText(text)
        val pair = File(OUTPUT, "pairs/$case").apply {
            deleteRecursively()
            mkdirs()
        }
        questionnaire.copyTo(pair.resolve("questionnaire.json"))
        pair.resolve("response.json").writeText(text)
        valueSets.forEachIndexed { index, valueSet -> valueSet.copyTo(pair.resolve("value-set-$index.json")) }
    }

    private companion object {
        const val GUIDE_PAIR = "src/test/resources/grove-fhir/pairs/valid"
        const val OUTPUT = "build/conformance-fixtures/questionnaire"
    }
}
