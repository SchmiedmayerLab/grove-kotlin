//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.fixtures

import dev.ohs.fhir.model.r4.Date
import dev.ohs.fhir.model.r4.FhirDate

/**
 * FHIR dates for tests; 1 January 2026 by default.
 */
object DateFixtures {

    fun create(value: String = "2026-01-01"): Date = Date(value = FhirDate.fromString(value))
}
