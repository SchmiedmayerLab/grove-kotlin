//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.fixtures

import dev.ohs.fhir.model.r4.Canonical
import dev.ohs.fhir.model.r4.Coding
import dev.ohs.fhir.model.r4.Enumeration
import dev.ohs.fhir.model.r4.Extension
import dev.ohs.fhir.model.r4.Integer
import dev.ohs.fhir.model.r4.Questionnaire
import dev.ohs.fhir.model.r4.terminologies.EnableWhenBehavior
import dev.ohs.fhir.model.r4.terminologies.QuestionnaireItemType
import dev.ohs.fhir.model.r4.Boolean as FhirBoolean
import dev.ohs.fhir.model.r4.String as FhirString

/**
 * FHIR questionnaire items for tests, with every field defaulted: an optional yes/no question.
 */
object QuestionnaireItemFixtures {

    @Suppress("detekt:LongParameterList")
    fun create(
        linkId: String = "item",
        type: QuestionnaireItemType = QuestionnaireItemType.Boolean,
        text: String? = null,
        textExtensions: List<Extension> = emptyList(),
        prefix: String? = null,
        codes: List<Coding> = emptyList(),
        required: Boolean = false,
        repeats: Boolean = false,
        readOnly: Boolean = false,
        maxLength: Int? = null,
        answerValueSet: String? = null,
        answerOptions: List<Questionnaire.Item.AnswerOption> = emptyList(),
        initial: List<Questionnaire.Item.Initial> = emptyList(),
        enableWhen: List<Questionnaire.Item.EnableWhen> = emptyList(),
        enableBehavior: EnableWhenBehavior? = null,
        extensions: List<Extension> = emptyList(),
        items: List<Questionnaire.Item> = emptyList(),
    ): Questionnaire.Item = Questionnaire.Item(
        extension = extensions,
        linkId = FhirString(value = linkId),
        code = codes,
        prefix = prefix?.let { FhirString(value = it) },
        text = if (text != null || textExtensions.isNotEmpty()) FhirString(extension = textExtensions, value = text) else null,
        type = Enumeration(value = type),
        enableWhen = enableWhen,
        enableBehavior = enableBehavior?.let { Enumeration(value = it) },
        required = FhirBoolean(value = required),
        repeats = FhirBoolean(value = repeats),
        readOnly = FhirBoolean(value = readOnly),
        maxLength = maxLength?.let { Integer(value = it) },
        answerValueSet = answerValueSet?.let { Canonical(value = it) },
        answerOption = answerOptions,
        initial = initial,
        item = items,
    )
}
