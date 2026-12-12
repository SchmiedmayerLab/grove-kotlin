//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.fixtures

import dev.ohs.fhir.model.r4.Extension
import dev.ohs.fhir.model.r4.String as FhirString

/**
 * FHIR strings for tests, with every field defaulted.
 */
object FhirStringFixtures {

    fun create(
        value: String = "Text",
        extensions: List<Extension> = emptyList(),
    ): FhirString = FhirString(
        extension = extensions,
        value = value,
    )
}
