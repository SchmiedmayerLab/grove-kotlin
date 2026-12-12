//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.fixtures

import dev.ohs.fhir.model.r4.Code
import dev.ohs.fhir.model.r4.Enumeration
import dev.ohs.fhir.model.r4.Extension
import dev.ohs.fhir.model.r4.Markdown
import dev.ohs.fhir.model.r4.Period
import dev.ohs.fhir.model.r4.Questionnaire
import dev.ohs.fhir.model.r4.Resource
import dev.ohs.fhir.model.r4.Uri
import dev.ohs.fhir.model.r4.terminologies.PublicationStatus
import dev.ohs.fhir.model.r4.String as FhirString

/**
 * Questionnaires for tests: the example questionnaires in test resources, each made for one use case
 * (`showcase` every kind of question, `conditions` enable conditions, `expressions` FHIRPath), and
 * ones built with every field defaulted.
 */
object QuestionnaireFixtures {

    /**
     * A questionnaire with every field defaulted: an active questionnaire with one yes/no question.
     */
    @Suppress("detekt:LongParameterList")
    fun create(
        url: String? = "https://example.org/questionnaire",
        version: String? = "1.0.0",
        language: String? = "en-US",
        status: PublicationStatus = PublicationStatus.Active,
        title: String? = null,
        purpose: String? = null,
        effectivePeriod: Period? = null,
        contained: List<Resource> = emptyList(),
        extensions: List<Extension> = emptyList(),
        items: List<Questionnaire.Item> = listOf(QuestionnaireItemFixtures.create()),
    ): Questionnaire = Questionnaire(
        language = language?.let { Code(value = it) },
        contained = contained,
        extension = extensions,
        url = url?.let { Uri(value = it) },
        version = version?.let { FhirString(value = it) },
        title = title?.let { FhirString(value = it) },
        status = Enumeration(value = status),
        purpose = purpose?.let { Markdown(value = it) },
        effectivePeriod = effectivePeriod,
        item = items,
    )
}
