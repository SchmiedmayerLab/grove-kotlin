//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.validation

import org.grovealliance.core.foundation.LocaleProvider
import org.grovealliance.core.foundation.TimeProvider
import org.grovealliance.questionnaire.QuestionnaireValidator
import org.grovealliance.questionnaire.QuestionnaireValueSetSource
import org.grovealliance.questionnaire.internal.fhir.FhirAnswerMapper
import org.grovealliance.questionnaire.internal.fhir.FhirChoiceOptionMapper
import org.grovealliance.questionnaire.internal.fhir.FhirConditionMapper
import org.grovealliance.questionnaire.internal.fhir.FhirExpressionEvaluatorFactoryImpl
import org.grovealliance.questionnaire.internal.fhir.FhirExtensionReader
import org.grovealliance.questionnaire.internal.fhir.FhirInitialValueMapper
import org.grovealliance.questionnaire.internal.fhir.FhirItemMapper
import org.grovealliance.questionnaire.internal.fhir.FhirMetadataMapper
import org.grovealliance.questionnaire.internal.fhir.FhirNodeMapper
import org.grovealliance.questionnaire.internal.fhir.FhirResponseAnswerMapper
import org.grovealliance.questionnaire.internal.fhir.FhirResponseMapper
import org.grovealliance.questionnaire.internal.fhir.FhirResultMapper
import org.grovealliance.questionnaire.internal.fhir.FhirTaskKindMapper
import org.grovealliance.questionnaire.internal.fhir.FhirValueMapper
import org.grovealliance.questionnaire.internal.fhir.QuestionnaireFhirMapperImpl
import org.grovealliance.questionnaire.internal.model.GroveAnswerComparator
import org.grovealliance.questionnaire.internal.model.GroveAnswerValidator
import org.grovealliance.questionnaire.internal.model.GroveLanguageResolverImpl
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireEvaluatorImpl
import org.grovealliance.questionnaire.internal.model.QuestionKinds
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.util.Locale

/**
 * Builds a [QuestionnaireValidator] outside the module's configuration.
 */
internal object QuestionnaireValidatorFactory {

    fun create(
        valueSets: QuestionnaireValueSetSource?,
        questionKinds: QuestionKinds,
    ): QuestionnaireValidator {
        val timeProvider = SystemTimeProvider()
        val extensions = FhirExtensionReader()
        val values = FhirValueMapper(extensions = extensions)
        val nodes = FhirNodeMapper()
        val responses = FhirResponseMapper(
            answers = FhirAnswerMapper(timeProvider = timeProvider),
            timeProvider = timeProvider,
            languages = GroveLanguageResolverImpl(localeProvider = SystemLocaleProvider()),
        )
        return QuestionnaireValidatorImpl(
            mapper = QuestionnaireFhirMapperImpl(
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
                responses = responses,
            ),
            expressionEvaluators = FhirExpressionEvaluatorFactoryImpl(
                values = values,
                responses = responses,
                nodes = nodes,
                results = FhirResultMapper(values = values),
                timeProvider = timeProvider,
            ),
            evaluator = GroveQuestionnaireEvaluatorImpl(comparator = GroveAnswerComparator(), validator = GroveAnswerValidator()),
            answers = FhirResponseAnswerMapper(nodes = nodes, results = FhirResultMapper(values = values)),
        )
    }

    /**
     * The system's clock in its default time zone.
     */
    private class SystemTimeProvider : TimeProvider {
        override fun currentTimeMillis(): Long = nowInstant().toEpochMilli()
        override fun nowInstant(): Instant = Instant.now()
        override fun nowLocalTime(): LocalTime = LocalTime.now()
        override fun nowLocalDate(): LocalDate = LocalDate.now()
        override fun nowZonedDateTime(): ZonedDateTime = ZonedDateTime.now()
        override fun currentOffset(): ZoneOffset = ZonedDateTime.now().offset
        override fun currentZone(): ZoneId = ZoneId.systemDefault()
    }

    /**
     * The device's default locale, for content and system alike.
     */
    private class SystemLocaleProvider : LocaleProvider {
        override fun getSystemLocale(): Locale = Locale.getDefault()
        override fun getCurrentLocale(): Locale = Locale.getDefault()
    }
}
