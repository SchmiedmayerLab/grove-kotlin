//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.fixtures

import dev.ohs.fhir.model.r4.Integer

/**
 * FHIR integers for tests.
 */
object IntegerFixtures {

    fun create(value: Int = 1): Integer = Integer(value = value)
}
