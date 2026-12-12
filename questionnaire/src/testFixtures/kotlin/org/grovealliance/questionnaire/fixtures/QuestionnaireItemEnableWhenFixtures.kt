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
import dev.ohs.fhir.model.r4.DateTime
import dev.ohs.fhir.model.r4.Decimal
import dev.ohs.fhir.model.r4.Element
import dev.ohs.fhir.model.r4.Enumeration
import dev.ohs.fhir.model.r4.Integer
import dev.ohs.fhir.model.r4.Quantity
import dev.ohs.fhir.model.r4.Questionnaire
import dev.ohs.fhir.model.r4.Reference
import dev.ohs.fhir.model.r4.Time
import dev.ohs.fhir.model.r4.terminologies.QuestionnaireItemOperator
import dev.ohs.fhir.model.r4.Boolean as FhirBoolean
import dev.ohs.fhir.model.r4.String as FhirString

/**
 * FHIR `enableWhen` entries for tests, with every field defaulted: the question `question` has an
 * answer.
 */
object QuestionnaireItemEnableWhenFixtures {

    fun create(
        question: String = "question",
        operator: QuestionnaireItemOperator = QuestionnaireItemOperator.Exists,
        answer: Element = FhirBooleanFixtures.create(),
    ): Questionnaire.Item.EnableWhen = Questionnaire.Item.EnableWhen(
        question = FhirString(value = question),
        `operator` = Enumeration(value = operator),
        answer = choice(answer),
    )

    @Suppress("detekt:CyclomaticComplexMethod")
    private fun choice(value: Element): Questionnaire.Item.EnableWhen.Answer = when (value) {
        is FhirBoolean -> Questionnaire.Item.EnableWhen.Answer.Boolean(value)
        is Decimal -> Questionnaire.Item.EnableWhen.Answer.Decimal(value)
        is Integer -> Questionnaire.Item.EnableWhen.Answer.Integer(value)
        is Date -> Questionnaire.Item.EnableWhen.Answer.Date(value)
        is DateTime -> Questionnaire.Item.EnableWhen.Answer.DateTime(value)
        is Time -> Questionnaire.Item.EnableWhen.Answer.Time(value)
        is FhirString -> Questionnaire.Item.EnableWhen.Answer.String(value)
        is Coding -> Questionnaire.Item.EnableWhen.Answer.Coding(value)
        is Quantity -> Questionnaire.Item.EnableWhen.Answer.Quantity(value)
        is Reference -> Questionnaire.Item.EnableWhen.Answer.Reference(value)
        else -> error("No enableWhen answer for ${value::class.simpleName}")
    }
}
