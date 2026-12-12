//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.fixtures

import dev.ohs.fhir.model.r4.Coding
import dev.ohs.fhir.model.r4.Date
import dev.ohs.fhir.model.r4.Element
import dev.ohs.fhir.model.r4.Extension
import dev.ohs.fhir.model.r4.Integer
import dev.ohs.fhir.model.r4.Questionnaire
import dev.ohs.fhir.model.r4.Reference
import dev.ohs.fhir.model.r4.Time
import dev.ohs.fhir.model.r4.Boolean as FhirBoolean
import dev.ohs.fhir.model.r4.String as FhirString

/**
 * FHIR answer options for tests, with every field defaulted: a coded option.
 */
object QuestionnaireItemAnswerOptionFixtures {

    fun create(
        value: Element = CodingFixtures.create(),
        initialSelected: Boolean = false,
        extensions: List<Extension> = emptyList(),
    ): Questionnaire.Item.AnswerOption = Questionnaire.Item.AnswerOption(
        extension = extensions,
        `value` = choice(value),
        initialSelected = FhirBoolean(value = initialSelected),
    )

    private fun choice(value: Element): Questionnaire.Item.AnswerOption.Value = when (value) {
        is Integer -> Questionnaire.Item.AnswerOption.Value.Integer(value)
        is Date -> Questionnaire.Item.AnswerOption.Value.Date(value)
        is Time -> Questionnaire.Item.AnswerOption.Value.Time(value)
        is FhirString -> Questionnaire.Item.AnswerOption.Value.String(value)
        is Coding -> Questionnaire.Item.AnswerOption.Value.Coding(value)
        is Reference -> Questionnaire.Item.AnswerOption.Value.Reference(value)
        else -> error("No answer option value for ${value::class.simpleName}")
    }
}
