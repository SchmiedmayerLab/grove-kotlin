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
import dev.ohs.fhir.model.r4.Questionnaire
import dev.ohs.fhir.model.r4.Reference
import dev.ohs.fhir.model.r4.Time
import dev.ohs.fhir.model.r4.Uri
import dev.ohs.fhir.model.r4.Boolean as FhirBoolean
import dev.ohs.fhir.model.r4.String as FhirString

/**
 * FHIR initial values of items for tests, with every field defaulted.
 */
object QuestionnaireItemInitialFixtures {

    fun create(value: Element = FhirBooleanFixtures.create()): Questionnaire.Item.Initial =
        Questionnaire.Item.Initial(`value` = choice(value))

    @Suppress("detekt:CyclomaticComplexMethod")
    private fun choice(value: Element): Questionnaire.Item.Initial.Value = when (value) {
        is FhirBoolean -> Questionnaire.Item.Initial.Value.Boolean(value)
        is Decimal -> Questionnaire.Item.Initial.Value.Decimal(value)
        is Integer -> Questionnaire.Item.Initial.Value.Integer(value)
        is Date -> Questionnaire.Item.Initial.Value.Date(value)
        is DateTime -> Questionnaire.Item.Initial.Value.DateTime(value)
        is Time -> Questionnaire.Item.Initial.Value.Time(value)
        is FhirString -> Questionnaire.Item.Initial.Value.String(value)
        is Uri -> Questionnaire.Item.Initial.Value.Uri(value)
        is Attachment -> Questionnaire.Item.Initial.Value.Attachment(value)
        is Coding -> Questionnaire.Item.Initial.Value.Coding(value)
        is Quantity -> Questionnaire.Item.Initial.Value.Quantity(value)
        is Reference -> Questionnaire.Item.Initial.Value.Reference(value)
        else -> error("No initial value for ${value::class.simpleName}")
    }
}
