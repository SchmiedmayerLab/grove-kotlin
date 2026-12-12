//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.fixtures

import dev.ohs.fhir.model.r4.CodeableConcept
import dev.ohs.fhir.model.r4.Coding

/**
 * FHIR codeable concepts for tests, with every field defaulted: one coding.
 */
object CodeableConceptFixtures {

    fun create(codings: List<Coding> = listOf(CodingFixtures.create())): CodeableConcept = CodeableConcept(coding = codings)
}
