//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.fixtures

import dev.ohs.fhir.model.r4.Code
import dev.ohs.fhir.model.r4.Quantity
import dev.ohs.fhir.model.r4.Uri
import dev.ohs.fhir.model.r4.String as FhirString

/**
 * FHIR quantities for tests, with every field defaulted: one hour in UCUM.
 */
object QuantityFixtures {

    fun create(
        value: Double = 0.0,
        unit: String? = null,
        system: String? = null,
        code: String? = null,
    ): Quantity = Quantity(
        `value` = DecimalFixtures.create(value = value),
        unit = unit?.let { FhirString(value = it) },
        system = system?.let { Uri(value = it) },
        code = code?.let { Code(value = it) },
    )
}
