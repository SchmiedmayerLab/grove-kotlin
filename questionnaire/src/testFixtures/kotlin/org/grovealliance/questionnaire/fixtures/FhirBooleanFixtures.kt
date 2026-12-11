//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.fixtures

import dev.ohs.fhir.model.r4.Boolean as FhirBoolean

/**
 * FHIR booleans for tests.
 */
object FhirBooleanFixtures {

    fun create(value: Boolean = true): FhirBoolean = FhirBoolean(value = value)
}
