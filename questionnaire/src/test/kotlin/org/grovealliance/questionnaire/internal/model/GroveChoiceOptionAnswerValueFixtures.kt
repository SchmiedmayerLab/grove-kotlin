//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

/**
 * Plain values of choice options for tests, one per kind of value.
 */
internal object GroveChoiceOptionAnswerValueFixtures {

    fun createText(value: String = "Text"): GroveTaskKind.Choice.Option.AnswerValue.Text =
        GroveTaskKind.Choice.Option.AnswerValue.Text(value = value)

    fun createInteger(value: Int = 1): GroveTaskKind.Choice.Option.AnswerValue.Integer =
        GroveTaskKind.Choice.Option.AnswerValue.Integer(value = value)

    fun createTemporal(
        value: GroveTemporalValue = GroveTemporalValueFixtures.createDate(),
    ): GroveTaskKind.Choice.Option.AnswerValue.Temporal = GroveTaskKind.Choice.Option.AnswerValue.Temporal(value = value)
}
