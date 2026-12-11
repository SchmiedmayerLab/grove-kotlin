//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.fixtures

import dev.ohs.fhir.model.r4.Reference
import dev.ohs.fhir.model.r4.String as FhirString

/**
 * FHIR references for tests, with every field defaulted: a reference to a patient.
 */
object ReferenceFixtures {

    fun create(reference: String = "Patient/participant"): Reference = Reference(reference = FhirString(value = reference))
}
