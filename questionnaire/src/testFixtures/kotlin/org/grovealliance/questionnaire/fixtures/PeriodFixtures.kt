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
import dev.ohs.fhir.model.r4.Period

/**
 * FHIR periods for tests, with every field defaulted: open at both ends.
 */
object PeriodFixtures {

    fun create(
        start: String? = null,
        end: String? = null,
    ): Period = Period(
        start = start?.let { DateTime(value = FhirDateTime.fromString(it)) },
        end = end?.let { DateTime(value = FhirDateTime.fromString(it)) },
    )
}
