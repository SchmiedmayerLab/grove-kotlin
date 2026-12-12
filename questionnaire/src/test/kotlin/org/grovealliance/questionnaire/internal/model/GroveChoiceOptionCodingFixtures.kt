//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

/**
 * Codings of choice options for tests, with every field defaulted.
 */
internal object GroveChoiceOptionCodingFixtures {

    fun create(
        system: String = "https://example.org/codes",
        code: String = "code",
    ): GroveTaskKind.Choice.Option.Coding = GroveTaskKind.Choice.Option.Coding(system = system, code = code)
}
