//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.fixtures

import dev.ohs.fhir.model.r4.DateTime
import dev.ohs.fhir.model.r4.FhirDateTime

/**
 * FHIR date-times for tests; midnight UTC on 1 January 2026 by default.
 */
object DateTimeFixtures {

    fun create(value: String = "2026-01-01T00:00:00Z"): DateTime = DateTime(value = FhirDateTime.fromString(value))
}
