//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

/**
 * Answers for tests, one per kind of answer.
 */
internal object GroveAnswerValueFixtures {

    fun createText(text: String = "Text"): GroveAnswerValue.Text = GroveAnswerValue.Text(text = text)

    fun createYesNo(value: Boolean = true): GroveAnswerValue.YesNo = GroveAnswerValue.YesNo(value = value)

    fun createTemporal(
        value: GroveTemporalValue = GroveTemporalValueFixtures.createDate(),
    ): GroveAnswerValue.Temporal = GroveAnswerValue.Temporal(value = value)

    fun createNumber(value: Double = 1.0): GroveAnswerValue.Number = GroveAnswerValue.Number(value = value)

    fun createQuantity(
        value: Double = 1.0,
        unitCode: String = "kg",
    ): GroveAnswerValue.Quantity = GroveAnswerValue.Quantity(value = value, unitCode = unitCode)

    fun createChoice(
        selected: Set<String> = setOf("option"),
        other: String? = null,
    ): GroveAnswerValue.Choice = GroveAnswerValue.Choice(selected = selected, other = other)

    fun createAttachments(
        files: List<GroveAnswerValue.Attachments.File> = listOf(GroveAttachmentsFileFixtures.create()),
    ): GroveAnswerValue.Attachments = GroveAnswerValue.Attachments(files = files)

    fun createCustom(value: Any = 1): GroveAnswerValue.Custom = GroveAnswerValue.Custom(value = value)
}
