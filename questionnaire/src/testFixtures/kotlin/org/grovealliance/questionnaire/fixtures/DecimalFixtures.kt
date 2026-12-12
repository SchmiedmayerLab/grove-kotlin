//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.fixtures

import dev.ohs.fhir.model.r4.Decimal
import dev.ohs.fhir.model.r4.FhirDecimal

/**
 * FHIR decimals for tests.
 */
object DecimalFixtures {

    fun create(value: Double = 1.0): Decimal = Decimal(value = FhirDecimal.fromString(value.toBigDecimal().toPlainString()))
}
