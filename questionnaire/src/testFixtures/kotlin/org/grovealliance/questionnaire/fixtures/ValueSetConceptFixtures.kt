//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.fixtures

import dev.ohs.fhir.model.r4.Code
import dev.ohs.fhir.model.r4.ValueSet
import dev.ohs.fhir.model.r4.String as FhirString

/**
 * Concepts of a FHIR value set's include for tests, with every field defaulted.
 */
object ValueSetConceptFixtures {

    fun create(
        code: String = "code",
        display: String? = null,
    ): ValueSet.Compose.Include.Concept = ValueSet.Compose.Include.Concept(
        code = Code(value = code),
        display = display?.let { FhirString(value = it) },
    )
}
