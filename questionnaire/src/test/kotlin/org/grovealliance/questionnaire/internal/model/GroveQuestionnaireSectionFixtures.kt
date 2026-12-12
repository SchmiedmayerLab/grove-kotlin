//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

/**
 * Questionnaire sections for tests, with every field defaulted.
 */
internal object GroveQuestionnaireSectionFixtures {

    fun create(
        id: String = "section",
        title: GroveLocalizedText = GroveLocalizedTextFixtures.create(),
        shortTitle: GroveLocalizedText? = null,
        tasks: List<GroveQuestionnaireTask> = listOf(GroveQuestionnaireTaskFixtures.create()),
        codes: List<GroveQuestionnaireTask.Code> = emptyList(),
        observationExtraction: GroveObservationExtraction? = null,
        fhirGroupId: String? = null,
    ): GroveQuestionnaire.Section = GroveQuestionnaire.Section(
        id = id,
        title = title,
        shortTitle = shortTitle,
        tasks = tasks,
        codes = codes,
        observationExtraction = observationExtraction,
        fhirGroupId = fhirGroupId,
    )
}
