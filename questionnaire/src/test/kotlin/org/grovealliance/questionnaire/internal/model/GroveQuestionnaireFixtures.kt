//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

/**
 * Questionnaires for tests, with every field defaulted.
 */
internal object GroveQuestionnaireFixtures {

    fun create(
        metadata: GroveQuestionnaire.Metadata = GroveQuestionnaireMetadataFixtures.create(),
        sections: List<GroveQuestionnaire.Section> = listOf(GroveQuestionnaireSectionFixtures.create()),
    ): GroveQuestionnaire = GroveQuestionnaire(
        metadata = metadata,
        sections = sections,
    )
}
