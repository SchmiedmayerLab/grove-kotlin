//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire

import org.grovealliance.core.ConfigurationBuilder
import org.grovealliance.core.DependencyFactory
import org.grovealliance.core.GroveDsl
import org.grovealliance.core.coroutines.Concurrency
import org.grovealliance.core.viewmodel.viewModel
import org.grovealliance.questionnaire.internal.fhir.FhirAnswerMapper
import org.grovealliance.questionnaire.internal.fhir.FhirChoiceOptionMapper
import org.grovealliance.questionnaire.internal.fhir.FhirConditionMapper
import org.grovealliance.questionnaire.internal.fhir.FhirExpressionEvaluatorFactory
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
import org.grovealliance.questionnaire.internal.fhir.QuestionnaireFhirMapper
import org.grovealliance.questionnaire.internal.fhir.QuestionnaireFhirMapperImpl
import org.grovealliance.questionnaire.internal.model.GroveAnswerComparator
import org.grovealliance.questionnaire.internal.model.GroveAnswerValidator
import org.grovealliance.questionnaire.internal.model.GroveLanguageResolver
import org.grovealliance.questionnaire.internal.model.GroveLanguageResolverImpl
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireEvaluator
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireEvaluatorImpl
import org.grovealliance.questionnaire.internal.model.QuestionKinds
import org.grovealliance.questionnaire.internal.screen.QuestionnaireCardMapper
import org.grovealliance.questionnaire.internal.screen.QuestionnaireCardMapperImpl
import org.grovealliance.questionnaire.internal.screen.QuestionnaireEntryRowMapper
import org.grovealliance.questionnaire.internal.screen.QuestionnaireEntryRowMapperImpl
import org.grovealliance.questionnaire.internal.screen.QuestionnaireIssueMapper
import org.grovealliance.questionnaire.internal.screen.QuestionnaireIssueMapperImpl
import org.grovealliance.questionnaire.internal.screen.QuestionnairePageMapper
import org.grovealliance.questionnaire.internal.screen.QuestionnairePageMapperImpl
import org.grovealliance.questionnaire.internal.screen.QuestionnaireResponseSubmitter
import org.grovealliance.questionnaire.internal.screen.QuestionnaireResponseSubmitterImpl
import org.grovealliance.questionnaire.internal.screen.QuestionnaireSessionFactory
import org.grovealliance.questionnaire.internal.screen.QuestionnaireSessionFactoryImpl
import org.grovealliance.questionnaire.internal.screen.QuestionnaireValueFormatter
import org.grovealliance.questionnaire.internal.screen.QuestionnaireValueFormatterImpl
import org.grovealliance.questionnaire.internal.screen.QuestionnaireViewModel
import org.grovealliance.questionnaire.internal.validation.QuestionnaireValidatorImpl

/**
 * Registers the questionnaire module, making [QuestionnaireScreen] and a [QuestionnaireValidator]
 * available. The [QuestionnaireConfigSource] given through [QuestionnaireConfigurationBuilder.configSource]
 * is registered in the dependency graph.
 *
 * ```kotlin
 * questionnaire {
 *     configSource { AppQuestionnaireConfigSource(questionnaires = dependency()) }
 * }
 * ```
 */
@Suppress("detekt:LongMethod")
fun ConfigurationBuilder.questionnaire(
    builder: QuestionnaireConfigurationBuilder.() -> Unit,
) {
    val configuration = QuestionnaireConfigurationBuilder().apply(builder).build()
    singleton<QuestionnaireConfigSource>(factory = configuration.configSource)
    factory { FhirExtensionReader() }
    factory { FhirValueMapper(extensions = dependency()) }
    factory { FhirConditionMapper(extensions = dependency(), values = dependency()) }
    configuration.valueSetSource?.let { singleton<QuestionnaireValueSetSource>(factory = it) }
    factory {
        FhirChoiceOptionMapper(
            extensions = dependency(),
            values = dependency(),
            valueSets = optionalDependency(),
        )
    }
    singleton { QuestionKinds(kinds = configuration.questionKinds.map { it(this) }) }
    factory {
        FhirTaskKindMapper(
            extensions = dependency(),
            values = dependency(),
            options = dependency(),
            questionKinds = dependency(),
        )
    }
    factory { FhirInitialValueMapper(extensions = dependency(), values = dependency()) }
    factory {
        FhirItemMapper(
            extensions = dependency(),
            values = dependency(),
            initialValues = dependency(),
        )
    }
    factory {
        FhirMetadataMapper(
            timeProvider = dependency(),
            extensions = dependency(),
            values = dependency(),
        )
    }
    factory<QuestionnaireFhirMapper> {
        QuestionnaireFhirMapperImpl(
            metadata = dependency(),
            conditions = dependency(),
            kinds = dependency(),
            items = dependency(),
            values = dependency(),
            responses = dependency(),
        )
    }

    factory<GroveLanguageResolver> { GroveLanguageResolverImpl(localeProvider = dependency()) }
    factory { FhirAnswerMapper(timeProvider = dependency()) }
    factory {
        FhirResponseMapper(
            answers = dependency(),
            timeProvider = dependency(),
            languages = dependency(),
        )
    }
    factory { FhirNodeMapper() }
    factory { FhirResultMapper(values = dependency()) }
    factory { FhirResponseAnswerMapper(nodes = dependency(), results = dependency()) }
    singleton<FhirExpressionEvaluatorFactory> {
        FhirExpressionEvaluatorFactoryImpl(
            values = dependency(),
            responses = dependency(),
            nodes = dependency(),
            results = dependency(),
            timeProvider = dependency(),
        )
    }

    factory { GroveAnswerComparator() }
    factory { GroveAnswerValidator() }
    factory<GroveQuestionnaireEvaluator> {
        GroveQuestionnaireEvaluatorImpl(
            comparator = dependency(),
            validator = dependency(),
        )
    }

    factory<QuestionnaireValueFormatter> { QuestionnaireValueFormatterImpl(localeProvider = dependency()) }
    factory<QuestionnaireIssueMapper> {
        QuestionnaireIssueMapperImpl(
            formatter = dependency(),
            languages = dependency(),
        )
    }
    factory<QuestionnaireEntryRowMapper> {
        QuestionnaireEntryRowMapperImpl(
            formatter = dependency(),
            timeProvider = dependency(),
        )
    }
    factory<QuestionnaireCardMapper> {
        QuestionnaireCardMapperImpl(
            issues = dependency(),
            entries = dependency(),
            languages = dependency(),
        )
    }
    factory<QuestionnairePageMapper> {
        QuestionnairePageMapperImpl(
            cards = dependency(),
            languages = dependency(),
        )
    }
    factory<QuestionnaireSessionFactory> {
        QuestionnaireSessionFactoryImpl(
            configSource = dependency(),
            mapper = dependency(),
            expressionEvaluators = dependency(),
            evaluator = dependency(),
            defaultDispatcher = dependency<Concurrency>().defaultDispatcher(),
        )
    }
    factory<QuestionnaireValidator> {
        QuestionnaireValidatorImpl(
            mapper = dependency(),
            expressionEvaluators = dependency(),
            evaluator = dependency(),
            answers = dependency(),
        )
    }
    factory<QuestionnaireResponseSubmitter> {
        QuestionnaireResponseSubmitterImpl(
            mapper = dependency(),
            validator = dependency(),
            writerContext = configuration.writerContext?.invoke(this),
        )
    }
    viewModel {
        QuestionnaireViewModel(
            savedStateHandle = savedStateHandle(),
            sessions = dependency(),
            evaluator = dependency(),
            pageMapper = dependency(),
            submitter = dependency(),
            ioDispatcher = dependency<Concurrency>().ioDispatcher(),
        )
    }
}

/**
 * Configures the questionnaire module before it is registered.
 *
 * A [configSource] must be supplied. The [writerContext] and [valueSetSource] are optional.
 */
@GroveDsl
class QuestionnaireConfigurationBuilder {
    private var configSource: DependencyFactory<QuestionnaireConfigSource>? = null
    private var writerContext: DependencyFactory<QuestionnaireWriterContext>? = null
    private var valueSetSource: DependencyFactory<QuestionnaireValueSetSource>? = null
    private val questionKinds = mutableListOf<DependencyFactory<QuestionKind<*, *>>>()

    /**
     * Supplies the configurations of the questionnaires [QuestionnaireScreen] shows. Created once, with
     * the dependency graph as receiver.
     */
    fun configSource(factory: DependencyFactory<QuestionnaireConfigSource>) {
        configSource = factory
    }

    /**
     * Supplies the application and device that write submitted responses, with the dependency graph
     * as receiver; without one, responses carry no writer context.
     */
    fun writerContext(factory: DependencyFactory<QuestionnaireWriterContext>) {
        writerContext = factory
    }

    /**
     * Supplies the value sets questionnaires name by canonical, created once with the dependency graph
     * as receiver; without one, only value sets a questionnaire contains resolve.
     */
    fun valueSetSource(factory: DependencyFactory<QuestionnaireValueSetSource>) {
        valueSetSource = factory
    }

    /**
     * Adds a [QuestionKind], created with the dependency graph as receiver. Items it claims are asked as
     * questions of that kind; the first kind registered that claims an item wins.
     */
    fun questionKind(factory: DependencyFactory<QuestionKind<*, *>>) {
        questionKinds += factory
    }

    /**
     * Adds several [QuestionKind]s at once, each created with the dependency graph as receiver, in their
     * order among the kinds registered with [questionKind] and [questionKinds].
     */
    fun questionKinds(vararg factories: DependencyFactory<QuestionKind<*, *>>) {
        questionKinds += factories
    }

    internal fun build(): QuestionnaireConfiguration = QuestionnaireConfiguration(
        configSource = requireNotNull(configSource) { "A questionnaire config source must be provided." },
        writerContext = writerContext,
        valueSetSource = valueSetSource,
        questionKinds = questionKinds.toList(),
    )
}

/**
 * The questionnaire module's settings.
 */
internal data class QuestionnaireConfiguration(
    val configSource: DependencyFactory<QuestionnaireConfigSource>,
    val writerContext: DependencyFactory<QuestionnaireWriterContext>?,
    val valueSetSource: DependencyFactory<QuestionnaireValueSetSource>?,
    val questionKinds: List<DependencyFactory<QuestionKind<*, *>>>,
)
