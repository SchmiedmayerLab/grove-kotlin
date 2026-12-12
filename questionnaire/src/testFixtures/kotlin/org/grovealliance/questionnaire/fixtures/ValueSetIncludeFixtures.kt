//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.fixtures

import dev.ohs.fhir.model.r4.Uri
import dev.ohs.fhir.model.r4.ValueSet

/**
 * Includes of a FHIR value set's compose for tests, with every field defaulted: one concept.
 */
object ValueSetIncludeFixtures {

    fun create(
        system: String? = "https://example.org/codes",
        concepts: List<ValueSet.Compose.Include.Concept> = listOf(ValueSetConceptFixtures.create()),
    ): ValueSet.Compose.Include = ValueSet.Compose.Include(
        system = system?.let { Uri(value = it) },
        concept = concepts,
    )
}
