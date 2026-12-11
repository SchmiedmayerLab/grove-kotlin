//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

/**
 * Nested groups of tasks for tests, with every field defaulted: a group that is always asked.
 */
internal object GroveQuestionnaireTaskGroupFixtures {

    fun create(
        id: String = "group",
        title: GroveLocalizedText = GroveLocalizedTextFixtures.create(),
        shortTitle: GroveLocalizedText? = null,
        condition: GroveEnableCondition = GroveEnableCondition.Always,
        codes: List<GroveQuestionnaireTask.Code> = emptyList(),
        observationExtraction: GroveObservationExtraction? = null,
    ): GroveQuestionnaireTask.Group = GroveQuestionnaireTask.Group(
        id = id,
        title = title,
        shortTitle = shortTitle,
        condition = condition,
        codes = codes,
        observationExtraction = observationExtraction,
    )
}
