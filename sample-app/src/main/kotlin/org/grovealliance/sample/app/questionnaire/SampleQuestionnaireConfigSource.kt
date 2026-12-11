//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.sample.app.questionnaire

import android.content.Context
import dev.ohs.fhir.model.r4.QuestionnaireResponse
import dev.ohs.fhir.model.r4.Reference
import kotlinx.coroutines.withContext
import org.grovealliance.core.coroutines.Concurrency
import org.grovealliance.core.coroutines.runCatchingAsync
import org.grovealliance.core.logging.groveLogger
import org.grovealliance.foundation.andThen
import org.grovealliance.questionnaire.QuestionnaireConfig
import org.grovealliance.questionnaire.QuestionnaireConfigSource
import org.grovealliance.questionnaire.QuestionnaireJson
import org.grovealliance.sample.app.NavigationEvent
import org.grovealliance.sample.app.Navigator
import org.grovealliance.ui.StringResource
import dev.ohs.fhir.model.r4.String as FhirString

/**
 * Reads the questionnaire an id names from the app's assets, logging each submitted response.
 */
class SampleQuestionnaireConfigSource(
    private val context: Context,
    private val concurrency: Concurrency,
    private val questionnaireJson: QuestionnaireJson,
    private val navigator: Navigator,
) : QuestionnaireConfigSource {
    private val logger by groveLogger()

    override suspend fun load(id: String): Result<QuestionnaireConfig> = runCatchingAsync {
        withContext(concurrency.ioDispatcher()) {
            context.assets.open("questionnaires/$id.json").use { it.reader().readText() }
        }
    }.andThen { questionnaireJson.decodeQuestionnaire(json = it) }.map { questionnaire ->
        QuestionnaireConfig(
            questionnaire = questionnaire,
            responseContext = QuestionnaireConfig.ResponseContext(
                subject = Reference(reference = FhirString(value = "Patient/sample")),
            ),
            onSubmit = ::submit,
        )
    }

    private fun submit(response: QuestionnaireResponse): Result<Unit> {
        questionnaireJson.encodeResponse(response = response).onSuccess { json -> logger.i { json } }
        navigator.navigateTo(NavigationEvent.ShowMessage(message = StringResource("Response submitted")))
        return Result.success(Unit)
    }
}
