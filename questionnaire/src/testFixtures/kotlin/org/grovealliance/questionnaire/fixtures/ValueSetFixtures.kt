//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.fixtures

import dev.ohs.fhir.model.r4.Enumeration
import dev.ohs.fhir.model.r4.Uri
import dev.ohs.fhir.model.r4.ValueSet
import dev.ohs.fhir.model.r4.terminologies.PublicationStatus

/**
 * FHIR value sets for tests, with every field defaulted: an active value set to contain, with one
 * include.
 */
object ValueSetFixtures {

    fun create(
        id: String = "answers",
        url: String? = null,
        version: String? = null,
        includes: List<ValueSet.Compose.Include> = listOf(ValueSetIncludeFixtures.create()),
    ): ValueSet = ValueSet(
        id = id,
        url = url?.let { Uri(value = it) },
        version = version?.let { FhirStringFixtures.create(value = it) },
        status = Enumeration(value = PublicationStatus.Active),
        compose = ValueSet.Compose(include = includes),
    )
}
