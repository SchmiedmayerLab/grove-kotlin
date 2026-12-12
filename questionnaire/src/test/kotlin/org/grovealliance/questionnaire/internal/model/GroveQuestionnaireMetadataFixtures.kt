//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

/**
 * Questionnaire metadata for tests, with every field defaulted.
 */
internal object GroveQuestionnaireMetadataFixtures {

    fun create(
        id: String = "https://example.org/questionnaire",
        url: String? = id,
        version: String? = "1.0.0",
        language: String? = "en-US",
        title: GroveLocalizedText = GroveLocalizedTextFixtures.create(),
        explainer: GroveLocalizedText = GroveLocalizedTextFixtures.create(),
        purpose: GroveLocalizedText? = null,
        lifecycle: GroveQuestionnaire.Lifecycle = GroveQuestionnaire.Lifecycle.Active,
        publisher: String? = null,
        copyright: String? = null,
        administrationWarnings: List<String> = emptyList(),
        entryMode: GroveQuestionnaire.EntryMode = GroveQuestionnaire.EntryMode.Sequential,
        variables: List<GroveExpressionVariable> = emptyList(),
    ): GroveQuestionnaire.Metadata = GroveQuestionnaire.Metadata(
        id = id,
        url = url,
        version = version,
        language = language,
        title = title,
        explainer = explainer,
        purpose = purpose,
        lifecycle = lifecycle,
        publisher = publisher,
        copyright = copyright,
        administrationWarnings = administrationWarnings,
        entryMode = entryMode,
        variables = variables,
    )
}
