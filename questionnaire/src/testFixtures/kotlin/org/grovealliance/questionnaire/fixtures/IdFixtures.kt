//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.fixtures

import dev.ohs.fhir.model.r4.Id

/**
 * FHIR ids for tests.
 */
object IdFixtures {

    fun create(value: String = "id"): Id = Id(value = value)
}
