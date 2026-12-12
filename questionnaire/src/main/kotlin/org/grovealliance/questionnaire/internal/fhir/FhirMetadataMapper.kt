//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.fhir

import dev.ohs.fhir.model.r4.FhirDateTime
import dev.ohs.fhir.model.r4.Questionnaire
import dev.ohs.fhir.model.r4.terminologies.PublicationStatus
import kotlinx.datetime.toJavaLocalDateTime
import org.grovealliance.core.foundation.TimeProvider
import org.grovealliance.foundation.andThen
import org.grovealliance.foundation.orFailure
import org.grovealliance.foundation.zip
import org.grovealliance.questionnaire.internal.model.GroveLocalizedText
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaire
import java.time.Instant
import java.time.ZoneOffset

/**
 * Maps the facts about a FHIR questionnaire as a whole to its [GroveQuestionnaire.Metadata].
 */
internal class FhirMetadataMapper(
    private val timeProvider: TimeProvider,
    private val extensions: FhirExtensionReader,
    private val values: FhirValueMapper,
) {

    /**
     * The metadata of [questionnaire]; a failure for a questionnaire that can't be shown.
     */
    fun map(questionnaire: Questionnaire): Result<GroveQuestionnaire.Metadata> {
        val url = questionnaire.url?.value?.takeIf { it.isNotEmpty() }
        val modifier = questionnaire.modifierExtension.firstOrNull()
        return when {
            modifier != null -> FhirMappingError.failure("Unsupported modifierExtension '${modifier.url}' on the questionnaire")
            else -> (url ?: questionnaire.id)
                .orFailure { FhirMappingError("Missing both 'url' and 'id', at least one must be present") }
        }.andThen { id ->
            zip(lifecycle(questionnaire, id), values.mapVariables(questionnaire.extension)) { lifecycle, variables ->
                GroveQuestionnaire.Metadata(
                    id = id,
                    url = url,
                    version = questionnaire.version?.value,
                    language = questionnaire.language?.value,
                    title = values.mapLocalized(questionnaire.title) ?: GroveLocalizedText.Empty,
                    explainer = values.mapLocalized(questionnaire.description) ?: GroveLocalizedText.Empty,
                    purpose = values.mapLocalized(questionnaire.purpose),
                    lifecycle = lifecycle,
                    publisher = questionnaire.publisher?.value,
                    copyright = questionnaire.copyright?.value,
                    administrationWarnings = administrationWarnings(questionnaire, lifecycle),
                    entryMode = entryMode(questionnaire),
                    variables = variables,
                )
            }
        }
    }

    private fun lifecycle(
        questionnaire: Questionnaire,
        id: String,
    ): Result<GroveQuestionnaire.Lifecycle> = when (questionnaire.status.value) {
        PublicationStatus.Draft -> Result.success(GroveQuestionnaire.Lifecycle.Draft)
        PublicationStatus.Retired -> FhirMappingError.failure("Questionnaire '$id' is retired and must not be administered")
        PublicationStatus.Unknown -> Result.success(GroveQuestionnaire.Lifecycle.Unknown)
        PublicationStatus.Active, null -> Result.success(GroveQuestionnaire.Lifecycle.Active)
    }

    private fun entryMode(questionnaire: Questionnaire): GroveQuestionnaire.EntryMode =
        when (extensions.string(questionnaire.extension, FhirUrls.ENTRY_MODE)) {
            "sequential" -> GroveQuestionnaire.EntryMode.Sequential
            "prior-edit" -> GroveQuestionnaire.EntryMode.PriorEdit
            else -> GroveQuestionnaire.EntryMode.Random
        }

    private fun administrationWarnings(
        questionnaire: Questionnaire,
        lifecycle: GroveQuestionnaire.Lifecycle,
    ): List<String> = buildList {
        val now = timeProvider.nowInstant()
        if (lifecycle == GroveQuestionnaire.Lifecycle.Draft) add("The questionnaire is a draft.")
        val period = questionnaire.effectivePeriod
        period?.start?.value?.takeIf { now.isBefore(instant(it)) }?.let {
            add("The questionnaire is not yet effective (effectivePeriod starts $it).")
        }
        period?.end?.value?.takeIf { now.isAfter(instant(it)) }?.let { add("The questionnaire is past its effectivePeriod (ended $it).") }
        if (extensions.boolean(questionnaire.extension, FhirUrls.STYLE_SENSITIVE) == true) {
            add("The questionnaire declares itself style-sensitive; this renderer does not apply rendering-style/xhtml.")
        }
    }

    private fun instant(value: FhirDateTime): Instant = when (value) {
        is FhirDateTime.DateTime -> value.dateTime.toJavaLocalDateTime().toInstant(ZoneOffset.of(value.utcOffset.toString()))
        else -> values.mapDateTime(value).atZone(timeProvider.currentZone()).toInstant()
    }
}
