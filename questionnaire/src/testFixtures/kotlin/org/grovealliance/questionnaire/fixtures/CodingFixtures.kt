//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.fixtures

import dev.ohs.fhir.model.r4.Code
import dev.ohs.fhir.model.r4.Coding
import dev.ohs.fhir.model.r4.Uri
import dev.ohs.fhir.model.r4.String as FhirString

/**
 * FHIR codings for tests, with every field defaulted.
 */
object CodingFixtures {

    fun create(
        system: String? = "https://example.org/codes",
        code: String = "code",
        display: String? = null,
    ): Coding = Coding(
        system = system?.let { Uri(value = it) },
        code = Code(value = code),
        display = display?.let { FhirString(value = it) },
    )
}
