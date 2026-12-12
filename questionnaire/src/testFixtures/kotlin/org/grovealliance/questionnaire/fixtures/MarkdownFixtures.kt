//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.fixtures

import dev.ohs.fhir.model.r4.Markdown

/**
 * FHIR markdown for tests.
 */
object MarkdownFixtures {

    fun create(value: String = "Text"): Markdown = Markdown(value = value)
}
