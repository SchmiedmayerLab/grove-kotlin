//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

/**
 * Choice options for tests, with every field defaulted.
 */
internal object GroveChoiceOptionFixtures {

    fun create(
        id: String = "option",
        title: GroveLocalizedText = GroveLocalizedTextFixtures.create(),
        subtitle: GroveLocalizedText = GroveLocalizedTextFixtures.create(),
        coding: GroveTaskKind.Choice.Option.Coding? = null,
        answerValue: GroveTaskKind.Choice.Option.AnswerValue? = null,
        weight: Double? = null,
        isExclusive: Boolean = false,
    ): GroveTaskKind.Choice.Option = GroveTaskKind.Choice.Option(
        id = id,
        title = title,
        subtitle = subtitle,
        coding = coding,
        answerValue = answerValue,
        weight = weight,
        isExclusive = isExclusive,
    )
}
