//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

/**
 * Codes of tasks and sections for tests, with every field defaulted.
 */
internal object GroveQuestionnaireTaskCodeFixtures {

    fun create(
        system: String? = "https://example.org/codes",
        code: String = "code",
        display: GroveLocalizedText? = null,
    ): GroveQuestionnaireTask.Code = GroveQuestionnaireTask.Code(
        system = system,
        code = code,
        display = display,
    )
}
