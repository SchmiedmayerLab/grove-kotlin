//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

/**
 * Localized texts for tests; empty without arguments.
 */
internal object GroveLocalizedTextFixtures {

    fun create(
        base: String = "",
        translations: Map<String, String> = emptyMap(),
    ): GroveLocalizedText = GroveLocalizedText(
        base = base,
        translations = translations,
    )
}
