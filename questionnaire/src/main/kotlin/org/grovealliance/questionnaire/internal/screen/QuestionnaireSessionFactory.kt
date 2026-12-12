//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.screen

import dev.ohs.fhir.model.r4.Questionnaire
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import org.grovealliance.core.logging.groveLogger
import org.grovealliance.foundation.andThen
import org.grovealliance.questionnaire.QuestionnaireConfig
import org.grovealliance.questionnaire.QuestionnaireConfigSource
import org.grovealliance.questionnaire.internal.fhir.FhirExpressionEvaluatorFactory
import org.grovealliance.questionnaire.internal.fhir.QuestionnaireFhirMapper
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireEvaluator

/**
 * Prepares a questionnaire for answering.
 */
internal interface QuestionnaireSessionFactory {

    /**
     * Loads the configuration of the questionnaire named [questionnaireId] and prepares it for
     * answering.
     */
    suspend fun prepare(questionnaireId: String): QuestionnairePreparation

    /**
     * Prepares [resource] for answering, opening on its first page with content; `null` when no page
     * has content, a failure when it can't be prepared.
     */
    suspend fun create(resource: Questionnaire): Result<QuestionnaireSession?>
}

/**
 * How preparing a questionnaire ended.
 */
internal sealed interface QuestionnairePreparation {

    /**
     * The questionnaire of [config] is ready to answer in [session].
     */
    data class Ready(
        val config: QuestionnaireConfig,
        val session: QuestionnaireSession,
    ) : QuestionnairePreparation

    /**
     * The questionnaire has no page with content.
     */
    data object Empty : QuestionnairePreparation

    /**
     * The questionnaire was loaded but can't be answered.
     */
    data object Unavailable : QuestionnairePreparation

    /**
     * The questionnaire's configuration couldn't be loaded; loading it again may succeed.
     */
    data object LoadFailed : QuestionnairePreparation
}

internal class QuestionnaireSessionFactoryImpl(
    private val configSource: QuestionnaireConfigSource,
    private val mapper: QuestionnaireFhirMapper,
    private val expressionEvaluators: FhirExpressionEvaluatorFactory,
    private val evaluator: GroveQuestionnaireEvaluator,
    private val defaultDispatcher: CoroutineDispatcher,
) : QuestionnaireSessionFactory {
    private val logger by groveLogger()

    override suspend fun prepare(questionnaireId: String): QuestionnairePreparation {
        val config = configSource.load(id = questionnaireId)
            .onFailure { logger.e(it) { "Loading the questionnaire $questionnaireId failed." } }
            .getOrNull() ?: return QuestionnairePreparation.LoadFailed
        return create(resource = config.questionnaire).fold(
            onSuccess = { session ->
                session?.let { QuestionnairePreparation.Ready(config = config, session = it) }
                    ?: QuestionnairePreparation.Empty
            },
            onFailure = {
                logger.e(it) { "Preparing the questionnaire $questionnaireId failed." }
                QuestionnairePreparation.Unavailable
            },
        )
    }

    override suspend fun create(resource: Questionnaire): Result<QuestionnaireSession?> = withContext(defaultDispatcher) {
        prepare(resource = resource)
    }

    private fun prepare(resource: Questionnaire): Result<QuestionnaireSession?> = mapper.map(resource)
        .andThen { questionnaire ->
            expressionEvaluators.create(resource, questionnaire).andThen { expressions ->
                evaluator.initialAnswers(questionnaire, expressions).map { answers ->
                    val evaluation = evaluator.evaluate(questionnaire, expressions, answers)
                    evaluation.firstRenderedSection()?.let { section ->
                        QuestionnaireSession(
                            expressions = expressions,
                            initialAnswers = answers,
                            evaluation = MutableStateFlow(evaluation),
                            section = section,
                        )
                    }
                }
            }
        }
}
