//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

/**
 * Unit options of numeric questions for tests, with every field defaulted: kilograms in UCUM.
 */
internal object GroveUnitOptionFixtures {

    fun create(
        display: GroveLocalizedText = GroveLocalizedTextFixtures.create(),
        system: String? = "http://unitsofmeasure.org",
        code: String = "kg",
    ): GroveTaskKind.Numeric.UnitOption = GroveTaskKind.Numeric.UnitOption(display = display, system = system, code = code)
}
