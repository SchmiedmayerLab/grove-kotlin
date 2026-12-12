//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.screen

import dev.ohs.fhir.model.r4.QuestionnaireResponse
import org.grovealliance.core.coroutines.runCatchingAsync
import org.grovealliance.fhir.contract.BusinessIdentifier
import org.grovealliance.fhir.contract.IdentifierSystem
import org.grovealliance.foundation.andThen
import org.grovealliance.questionnaire.QuestionnaireConfig
import org.grovealliance.questionnaire.QuestionnaireIssue
import org.grovealliance.questionnaire.QuestionnaireValidator
import org.grovealliance.questionnaire.QuestionnaireWriterContext
import org.grovealliance.questionnaire.internal.fhir.FhirMappingError
import org.grovealliance.questionnaire.internal.fhir.FhirResponseContext
import org.grovealliance.questionnaire.internal.fhir.FhirWriterContext
import org.grovealliance.questionnaire.internal.fhir.QuestionnaireFhirMapper
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireEvaluation
import java.util.UUID

/**
 * Submits completed questionnaires.
 */
internal interface QuestionnaireResponseSubmitter {

    /**
     * Builds the response of [evaluation] with a new identity and hands it to [config]'s submit
     * handler; fails when the response can't be built, doesn't pass validation against [config]'s
     * questionnaire, or the handler fails.
     */
    suspend fun submit(
        evaluation: GroveQuestionnaireEvaluation,
        config: QuestionnaireConfig,
    ): Result<Unit>
}

internal class QuestionnaireResponseSubmitterImpl(
    private val mapper: QuestionnaireFhirMapper,
    private val validator: QuestionnaireValidator,
    private val writerContext: QuestionnaireWriterContext?,
) : QuestionnaireResponseSubmitter {

    override suspend fun submit(
        evaluation: GroveQuestionnaireEvaluation,
        config: QuestionnaireConfig,
    ): Result<Unit> = mapWriterContext(writerContext)
        .andThen { fhirWriterContext ->
            mapper.mapResponse(
                evaluation = evaluation,
                context = FhirResponseContext(
                    id = UUID.randomUUID(),
                    subject = config.responseContext.subject,
                    author = config.responseContext.author,
                    source = config.responseContext.source,
                    writerContext = fhirWriterContext,
                ),
            )
        }
        .andThen { response -> checked(response = response, config = config) }
        .andThen { response -> runCatchingAsync { config.onSubmit(response) }.andThen { it } }

    private fun checked(
        response: QuestionnaireResponse,
        config: QuestionnaireConfig,
    ): Result<QuestionnaireResponse> {
        val errors = validator.validate(questionnaire = config.questionnaire, response = response).issues
            .filter { it.severity == QuestionnaireIssue.Severity.ERROR }
        if (errors.isEmpty()) return Result.success(response)
        return FhirMappingError.failure(
            "The response doesn't fit its questionnaire: " + errors.joinToString { "${it.linkId ?: "questionnaire"}: ${it.message}" },
        )
    }

    private fun mapWriterContext(context: QuestionnaireWriterContext?): Result<FhirWriterContext?> {
        context ?: return Result.success(null)
        return IdentifierSystem.create(rawValue = context.applicationIdentifierSystem)
            .andThen { system -> BusinessIdentifier.create(system = system, value = context.applicationIdentifier) }
            .andThen { identifier ->
                FhirWriterContext.create(
                    applicationIdentifier = identifier,
                    applicationName = context.applicationName,
                    applicationVersion = context.applicationVersion,
                    applicationBuild = context.applicationBuild,
                    hostModel = context.hostModel,
                    hostOperatingSystemName = context.hostOperatingSystemName,
                    hostOperatingSystemVersion = context.hostOperatingSystemVersion,
                    hostOperatingSystemBuild = context.hostOperatingSystemBuild,
                )
            }
    }
}
