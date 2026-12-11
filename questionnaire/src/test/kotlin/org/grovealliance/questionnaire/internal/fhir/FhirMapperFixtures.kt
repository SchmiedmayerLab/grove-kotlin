//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.fhir

import org.grovealliance.core.foundation.FakeLocaleProvider
import org.grovealliance.core.foundation.FakeTimeProvider
import org.grovealliance.core.foundation.TimeProvider
import org.grovealliance.questionnaire.QuestionnaireValueSetSource
import org.grovealliance.questionnaire.internal.model.GroveLanguageResolver
import org.grovealliance.questionnaire.internal.model.GroveLanguageResolverImpl
import org.grovealliance.questionnaire.internal.model.QuestionKinds
import java.time.Instant
import java.time.ZoneId

/**
 * The module's mappers and the expression evaluator factory, wired as the module's configuration
 * does, at 2026-01-01 12:00 in Zurich unless given another time.
 */
internal object FhirMapperFixtures {

    fun createTimeProvider(): FakeTimeProvider = FakeTimeProvider().apply {
        setNow(Instant.parse("2026-01-01T12:00:00Z"))
        setZone(ZoneId.of("Europe/Zurich"))
    }

    fun createAnswerMapper(timeProvider: TimeProvider = createTimeProvider()): FhirAnswerMapper =
        FhirAnswerMapper(timeProvider = timeProvider)

    fun createResponseMapper(
        answers: FhirAnswerMapper = createAnswerMapper(),
        timeProvider: TimeProvider = createTimeProvider(),
        languages: GroveLanguageResolver = GroveLanguageResolverImpl(localeProvider = FakeLocaleProvider()),
    ): FhirResponseMapper = FhirResponseMapper(answers = answers, timeProvider = timeProvider, languages = languages)

    fun createResultMapper(): FhirResultMapper = FhirResultMapper(values = FhirValueMapper(extensions = FhirExtensionReader()))

    fun createExpressionEvaluatorFactory(
        answers: FhirAnswerMapper = createAnswerMapper(),
        timeProvider: TimeProvider = createTimeProvider(),
    ): FhirExpressionEvaluatorFactory = FhirExpressionEvaluatorFactoryImpl(
        values = FhirValueMapper(extensions = FhirExtensionReader()),
        responses = createResponseMapper(answers = answers, timeProvider = timeProvider),
        nodes = FhirNodeMapper(),
        results = createResultMapper(),
        timeProvider = timeProvider,
    )

    fun createQuestionnaireMapper(
        timeProvider: TimeProvider = createTimeProvider(),
        valueSets: QuestionnaireValueSetSource? = null,
        questionKinds: QuestionKinds = QuestionKinds(),
    ): QuestionnaireFhirMapper {
        val extensions = FhirExtensionReader()
        val values = FhirValueMapper(extensions = extensions)
        return QuestionnaireFhirMapperImpl(
            metadata = FhirMetadataMapper(timeProvider = timeProvider, extensions = extensions, values = values),
            conditions = FhirConditionMapper(extensions = extensions, values = values),
            kinds = FhirTaskKindMapper(
                extensions = extensions,
                values = values,
                options = FhirChoiceOptionMapper(extensions = extensions, values = values, valueSets = valueSets),
                questionKinds = questionKinds,
            ),
            items = FhirItemMapper(
                extensions = extensions,
                values = values,
                initialValues = FhirInitialValueMapper(extensions = extensions, values = values),
            ),
            values = values,
            responses = createResponseMapper(timeProvider = timeProvider),
        )
    }
}
