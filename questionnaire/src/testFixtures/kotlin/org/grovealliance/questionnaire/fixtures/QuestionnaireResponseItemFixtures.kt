//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.fixtures

import dev.ohs.fhir.model.r4.Attachment
import dev.ohs.fhir.model.r4.Coding
import dev.ohs.fhir.model.r4.Date
import dev.ohs.fhir.model.r4.DateTime
import dev.ohs.fhir.model.r4.Decimal
import dev.ohs.fhir.model.r4.Element
import dev.ohs.fhir.model.r4.Integer
import dev.ohs.fhir.model.r4.Quantity
import dev.ohs.fhir.model.r4.QuestionnaireResponse
import dev.ohs.fhir.model.r4.Reference
import dev.ohs.fhir.model.r4.Time
import dev.ohs.fhir.model.r4.Uri
import dev.ohs.fhir.model.r4.Boolean as FhirBoolean
import dev.ohs.fhir.model.r4.String as FhirString

/**
 * FHIR questionnaire response items for tests, with every field defaulted: the item `item`
 * without answers.
 */
object QuestionnaireResponseItemFixtures {

    fun create(
        linkId: String = "item",
        answers: List<Element> = emptyList(),
        items: List<QuestionnaireResponse.Item> = emptyList(),
    ): QuestionnaireResponse.Item = QuestionnaireResponse.Item(
        linkId = FhirString(value = linkId),
        answer = answers.map { QuestionnaireResponse.Item.Answer(`value` = choice(it)) },
        item = items,
    )

    @Suppress("detekt:CyclomaticComplexMethod")
    private fun choice(value: Element): QuestionnaireResponse.Item.Answer.Value = when (value) {
        is FhirBoolean -> QuestionnaireResponse.Item.Answer.Value.Boolean(value)
        is Decimal -> QuestionnaireResponse.Item.Answer.Value.Decimal(value)
        is Integer -> QuestionnaireResponse.Item.Answer.Value.Integer(value)
        is Date -> QuestionnaireResponse.Item.Answer.Value.Date(value)
        is DateTime -> QuestionnaireResponse.Item.Answer.Value.DateTime(value)
        is Time -> QuestionnaireResponse.Item.Answer.Value.Time(value)
        is FhirString -> QuestionnaireResponse.Item.Answer.Value.String(value)
        is Uri -> QuestionnaireResponse.Item.Answer.Value.Uri(value)
        is Attachment -> QuestionnaireResponse.Item.Answer.Value.Attachment(value)
        is Coding -> QuestionnaireResponse.Item.Answer.Value.Coding(value)
        is Quantity -> QuestionnaireResponse.Item.Answer.Value.Quantity(value)
        is Reference -> QuestionnaireResponse.Item.Answer.Value.Reference(value)
        else -> error("No answer value for ${value::class.simpleName}")
    }
}
