//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.screen

import com.google.common.truth.Truth.assertThat
import dev.ohs.fhir.model.r4.Identifier
import dev.ohs.fhir.model.r4.QuestionnaireResponse
import kotlinx.coroutines.test.runTest
import org.grovealliance.fhir.contract.ExtensionUrl
import org.grovealliance.questionnaire.FakeQuestionnaireValidator
import org.grovealliance.questionnaire.QuestionnaireConfig
import org.grovealliance.questionnaire.QuestionnaireConfigFixtures
import org.grovealliance.questionnaire.QuestionnaireIssue
import org.grovealliance.questionnaire.QuestionnaireWriterContext
import org.grovealliance.questionnaire.QuestionnaireWriterContextFixtures
import org.grovealliance.questionnaire.fixtures.ReferenceFixtures
import org.grovealliance.questionnaire.internal.fhir.FhirMapperFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaire
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireEvaluationFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireMetadataFixtures
import org.junit.Test
import dev.ohs.fhir.model.r4.String as FhirString

class QuestionnaireResponseSubmitterTest {
    private val validator = FakeQuestionnaireValidator()
    private val submitter = submitter()
    private val submitted = mutableListOf<QuestionnaireResponse>()
    private val onSubmit: suspend (QuestionnaireResponse) -> Result<Unit> = { submitted += it; Result.success(Unit) }

    @Test
    fun `the response carries the response and writer contexts and a new identity, and is handed over`() = runTest {
        // given
        val config = QuestionnaireConfigFixtures.create(
            responseContext = QuestionnaireConfig.ResponseContext(
                subject = ReferenceFixtures.create(reference = "Patient/participant"),
                author = ReferenceFixtures.create(reference = "Patient/author"),
                source = ReferenceFixtures.create(reference = "Patient/source"),
            ),
            onSubmit = onSubmit,
        )

        // when
        val results = listOf(submitter.submit(evaluation(), config), submitter.submit(evaluation(), config))

        // then
        assertThat(results.all { it.isSuccess }).isTrue()
        val response = submitted.first()
        assertThat(listOf(response.subject, response.author, response.source).map { it?.reference?.value })
            .containsExactly("Patient/participant", "Patient/author", "Patient/source").inOrder()
        val writer = response.extension.single { it.url == ExtensionUrl.Questionnaire.GROVE_QUESTIONNAIRE_WRITER_CONTEXT }
        val application = writer.extension.single { it.url == "applicationIdentifier" }.value?.value as Identifier
        assertThat(listOf(application.system?.value, application.value?.value))
            .containsExactly("https://example.org/apps", "org.example.app")
            .inOrder()
        assertThat((writer.extension.single { it.url == "hostOperatingSystemBuild" }.value?.value as FhirString).value)
            .isEqualTo("BP2A.250605.031")
        assertThat(submitted.map { it.identifier?.value?.value }.distinct()).hasSize(2)
    }

    @Test
    fun `without a writer context the response leaves it out`() = runTest {
        // when
        val result = submitter(writerContext = null).submit(evaluation(), QuestionnaireConfigFixtures.create(onSubmit = onSubmit))

        // then
        assertThat(result.isSuccess).isTrue()
        assertThat(submitted.single().extension.map { it.url })
            .doesNotContain(ExtensionUrl.Questionnaire.GROVE_QUESTIONNAIRE_WRITER_CONTEXT)
    }

    @Test
    fun `a failing handler, an invalid writer context or a failed export fails the submission`() = runTest {
        // given
        val failure = IllegalStateException("offline")

        // when
        val results = listOf(
            submitter.submit(evaluation(), QuestionnaireConfigFixtures.create(onSubmit = { Result.failure(failure) })),
            submitter.submit(evaluation(), QuestionnaireConfigFixtures.create(onSubmit = { throw failure })),
            submitter(writerContext = QuestionnaireWriterContextFixtures.create(applicationIdentifierSystem = "no-scheme"))
                .submit(evaluation(), QuestionnaireConfigFixtures.create(onSubmit = onSubmit)),
            submitter(writerContext = QuestionnaireWriterContextFixtures.create(applicationName = ""))
                .submit(evaluation(), QuestionnaireConfigFixtures.create(onSubmit = onSubmit)),
            submitter.submit(
                evaluation(GroveQuestionnaireMetadataFixtures.create(url = null)),
                QuestionnaireConfigFixtures.create(onSubmit = onSubmit),
            ),
        )

        // then
        assertThat(results.map { it.isFailure }).containsExactly(true, true, true, true, true)
        assertThat(results.first().exceptionOrNull()).isSameInstanceAs(failure)
        assertThat(submitted).isEmpty()
    }

    @Test
    fun `the response is checked against the config's questionnaire before it is handed over`() = runTest {
        // given
        val config = QuestionnaireConfigFixtures.create(onSubmit = onSubmit)

        // when
        submitter.submit(evaluation(), config)

        // then
        assertThat(validator.validated.map { it.first }).containsExactly(config.questionnaire)
        assertThat(validator.validated.map { it.second }).containsExactly(submitted.single())
    }

    @Test
    fun `a response with an error is not handed over, while a warning doesn't stop it`() = runTest {
        // given
        val config = QuestionnaireConfigFixtures.create(onSubmit = onSubmit)
        validator.setIssues(issues = listOf(issue(severity = QuestionnaireIssue.Severity.WARNING)))
        val warned = submitter.submit(evaluation(), config)
        validator.setIssues(issues = listOf(issue(severity = QuestionnaireIssue.Severity.ERROR)))

        // when
        val failed = submitter.submit(evaluation(), config)

        // then
        assertThat(warned.isSuccess).isTrue()
        assertThat(failed.isFailure).isTrue()
        assertThat(submitted).hasSize(1)
    }

    private fun submitter(
        writerContext: QuestionnaireWriterContext? = QuestionnaireWriterContextFixtures.create(),
    ) = QuestionnaireResponseSubmitterImpl(
        mapper = FhirMapperFixtures.createQuestionnaireMapper(),
        validator = validator,
        writerContext = writerContext,
    )

    private fun issue(severity: QuestionnaireIssue.Severity) = QuestionnaireIssue(
        severity = severity,
        kind = QuestionnaireIssue.Kind.ANSWER,
        linkId = "question",
        message = "Answered but not shown",
    )

    private fun evaluation(
        metadata: GroveQuestionnaire.Metadata = GroveQuestionnaireMetadataFixtures.create(),
    ) = GroveQuestionnaireEvaluationFixtures.create(questionnaire = GroveQuestionnaireFixtures.create(metadata = metadata))
}
