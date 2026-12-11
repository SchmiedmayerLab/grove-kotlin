//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.fhir

import com.google.common.truth.Truth.assertThat
import dev.ohs.fhir.model.r4.CodeableConcept
import dev.ohs.fhir.model.r4.Coding
import dev.ohs.fhir.model.r4.Identifier
import dev.ohs.fhir.model.r4.terminologies.QuestionnaireResponseStatus
import org.grovealliance.core.foundation.FakeLocaleProvider
import org.grovealliance.fhir.contract.ExtensionUrl
import org.grovealliance.fhir.contract.Profile
import org.grovealliance.questionnaire.fixtures.ReferenceFixtures
import org.grovealliance.questionnaire.internal.model.GroveAnswerValue
import org.grovealliance.questionnaire.internal.model.GroveAnswerValueFixtures
import org.grovealliance.questionnaire.internal.model.GroveChoiceOptionCodingFixtures
import org.grovealliance.questionnaire.internal.model.GroveChoiceOptionFixtures
import org.grovealliance.questionnaire.internal.model.GroveLanguageResolverImpl
import org.grovealliance.questionnaire.internal.model.GroveLocalizedTextFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaire
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireAnswersFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireEvaluation
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireEvaluationFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireMetadataFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireSectionFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireTask
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireTaskFixtures
import org.grovealliance.questionnaire.internal.model.GroveTaskKind
import org.grovealliance.questionnaire.internal.model.GroveTaskKindFixtures
import org.junit.Test
import java.util.Locale
import dev.ohs.fhir.model.r4.String as FhirString

class FhirResponseExportTest {
    private val localeProvider = FakeLocaleProvider()
    private val mapper = FhirMapperFixtures.createResponseMapper(
        languages = GroveLanguageResolverImpl(localeProvider = localeProvider),
    )
    private val question = GroveQuestionnaireTaskFixtures.create(
        id = "question",
        title = GroveLocalizedTextFixtures.create(base = "Question", translations = mapOf("es-US" to "Pregunta")),
    )
    private val yes = GroveAnswerValueFixtures.createYesNo(value = true)

    @Test
    fun `a submitted response claims the Grove profile and names the questionnaire, its writer and its time`() {
        // given
        val context = FhirResponseContextFixtures.create(
            subject = ReferenceFixtures.create(reference = "Patient/participant"),
            author = ReferenceFixtures.create(reference = "Patient/author"),
            source = ReferenceFixtures.create(reference = "Patient/source"),
            writerContext = FhirWriterContextFixtures.create(),
        )

        // when
        val response = mapper.mapResponse(evaluation(answers = mapOf("question" to yes)), context).getOrThrow()

        // then
        assertThat(response.meta?.profile?.map { it.value }).containsExactly(Profile.Questionnaire.GROVE_QUESTIONNAIRE_RESPONSE)
        assertThat(response.questionnaire?.value).isEqualTo("https://example.org/questionnaire|1.0.0")
        assertThat(response.identifier?.let { listOf(it.system?.value, it.value?.value) })
            .containsExactly("https://example.org/questionnaire", "0d3f2c1a-0000-4000-8000-000000000001").inOrder()
        assertThat(response.status.value).isEqualTo(QuestionnaireResponseStatus.Completed)
        assertThat(listOf(response.subject, response.author, response.source).map { it?.reference?.value })
            .containsExactly("Patient/participant", "Patient/author", "Patient/source").inOrder()
        assertThat(response.authored?.value.toString()).isEqualTo("2026-01-01T13:00:00+01:00")
        assertThat(response.language?.value).isEqualTo("en-US")
        assertThat(response.item.single().let { listOf(it.linkId.value, it.text?.value) }).containsExactly("question", "Question").inOrder()
    }

    @Test
    fun `the response states its completion mode and writer context`() {
        // when
        val response = mapper.mapResponse(
            evaluation(answers = mapOf("question" to yes)),
            FhirResponseContextFixtures.create(writerContext = FhirWriterContextFixtures.create(hostOperatingSystemBuild = null)),
        ).getOrThrow()

        // then
        val mode = response.extension.single { it.url == COMPLETION_MODE }.value?.value as CodeableConcept
        assertThat(mode.coding.first().let { listOf(it.system?.value, it.code?.value) })
            .containsExactly("http://terminology.hl7.org/CodeSystem/v3-ParticipationMode", "ELECTRONIC").inOrder()
        val writer = response.extension.single { it.url == ExtensionUrl.Questionnaire.GROVE_QUESTIONNAIRE_WRITER_CONTEXT }
        assertThat(writer.extension.map { it.url }).containsExactly(
            "applicationIdentifier",
            "applicationName",
            "applicationVersion",
            "applicationBuild",
            "hostModel",
            "hostOperatingSystemName",
            "hostOperatingSystemVersion",
        ).inOrder()
        val application = writer.extension.single { it.url == "applicationIdentifier" }.value?.value as Identifier
        assertThat(listOf(application.system?.value, application.value?.value))
            .containsExactly("https://example.org/apps", "org.example.app")
            .inOrder()
        assertThat((writer.extension.single { it.url == "applicationName" }.value?.value as FhirString).value).isEqualTo("Example")
    }

    @Test
    fun `only the answers of tasks asked now are submitted, calculated ones included`() {
        // given
        val unasked = GroveQuestionnaireTaskFixtures.create(id = "unasked")
        val calculated = GroveQuestionnaireTaskFixtures.create(id = "calculated", isHidden = true, calculatedExpression = "true")
        val evaluation = evaluation(
            tasks = listOf(question, unasked, calculated),
            answers = mapOf("question" to yes, "unasked" to yes, "calculated" to yes),
            enabledTaskIds = setOf("question", "calculated"),
        )

        // when
        val response = mapper.mapResponse(evaluation, FhirResponseContextFixtures.create()).getOrThrow()

        // then
        assertThat(response.item.map { it.linkId.value }).containsExactly("question", "calculated").inOrder()
    }

    @Test
    fun `a response in a translation states its language and carries no base texts or displays`() {
        // given
        localeProvider.setCurrentLocale(Locale.forLanguageTag("es-MX"))
        val option = GroveChoiceOptionFixtures.create(
            id = "urn:s|a",
            title = GroveLocalizedTextFixtures.create(base = "A", translations = mapOf("es-US" to "A")),
            coding = GroveChoiceOptionCodingFixtures.create(system = "urn:s", code = "a"),
        )
        val choice = GroveQuestionnaireTaskFixtures.create(
            id = "choice",
            kind = GroveTaskKindFixtures.createChoice(options = listOf(option)),
        )

        // when
        val response = mapper.mapResponse(
            evaluation(
                tasks = listOf(question, choice),
                answers = mapOf("question" to yes, "choice" to GroveAnswerValueFixtures.createChoice(selected = setOf(option.id))),
            ),
            FhirResponseContextFixtures.create(),
        ).getOrThrow()

        // then
        assertThat(response.language?.value).isEqualTo("es-US")
        assertThat(response.item.map { it.text }).containsExactly(null, null)
        assertThat((response.item.last().answer.first().value?.value as Coding).display).isNull()
    }

    @Test
    fun `a questionnaire without url, semantic version or language cannot be exported`() {
        // given
        val metadata = listOf(
            GroveQuestionnaireMetadataFixtures.create(url = null),
            GroveQuestionnaireMetadataFixtures.create(version = null),
            GroveQuestionnaireMetadataFixtures.create(version = "1.0"),
            GroveQuestionnaireMetadataFixtures.create(url = "https://example.org/q|2"),
            GroveQuestionnaireMetadataFixtures.create(language = null),
        )

        // when
        val results = metadata.map { mapper.mapResponse(evaluation(metadata = it), FhirResponseContextFixtures.create()) }

        // then
        assertThat(results.map { it.isFailure }).containsExactly(true, true, true, true, true)
    }

    @Test
    fun `semantic versions with pre-release and build are accepted`() {
        // when
        val response = mapper.mapResponse(
            evaluation(metadata = GroveQuestionnaireMetadataFixtures.create(version = "2.1.0-beta.1+7")),
            FhirResponseContextFixtures.create(),
        )

        // then
        assertThat(response.getOrThrow().questionnaire?.value).isEqualTo("https://example.org/questionnaire|2.1.0-beta.1+7")
    }

    @Test
    fun `an answer without a FHIR form fails the export instead of being dropped`() {
        // given
        val integer = GroveQuestionnaireTaskFixtures.create(
            id = "count",
            kind = GroveTaskKindFixtures.createNumeric(valueKind = GroveTaskKind.Numeric.ValueKind.Integer),
        )

        // when
        val response = mapper.mapResponse(
            evaluation(tasks = listOf(integer), answers = mapOf("count" to GroveAnswerValueFixtures.createNumber(value = 2.5))),
            FhirResponseContextFixtures.create(),
        )

        // then
        assertThat(response.isFailure).isTrue()
    }

    private fun evaluation(
        tasks: List<GroveQuestionnaireTask> = listOf(question),
        answers: Map<String, GroveAnswerValue> = emptyMap(),
        enabledTaskIds: Set<String> = tasks.map { it.id }.toSet(),
        metadata: GroveQuestionnaire.Metadata = GroveQuestionnaireMetadataFixtures.create(),
    ): GroveQuestionnaireEvaluation = GroveQuestionnaireEvaluationFixtures.create(
        questionnaire = GroveQuestionnaireFixtures.create(
            metadata = metadata,
            sections = listOf(GroveQuestionnaireSectionFixtures.create(tasks = tasks)),
        ),
        answers = GroveQuestionnaireAnswersFixtures.create(values = answers),
        enabledTaskIds = enabledTaskIds,
    )

    private companion object {
        const val COMPLETION_MODE = "http://hl7.org/fhir/StructureDefinition/questionnaireresponse-completionMode"
    }
}
