//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

/**
 * Answers to a questionnaire for tests: none unless given.
 */
internal object GroveQuestionnaireAnswersFixtures {

    fun create(values: Map<String, GroveAnswerValue> = emptyMap()): GroveQuestionnaireAnswers = GroveQuestionnaireAnswers(values = values)
}
