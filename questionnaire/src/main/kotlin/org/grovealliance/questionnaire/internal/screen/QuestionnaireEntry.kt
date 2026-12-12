//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.screen

import org.grovealliance.questionnaire.internal.model.GroveValidationIssue

/**
 * What the participant typed or picked on a card besides its answer.
 *
 * @param text the text as typed, which may not read as an answer
 * @param unitCode the unit picked for a number, `null` before one is
 * @param query the text the options are narrowed down by
 * @param issue what keeps [text] from being read as an answer, `null` while nothing does
 */
internal data class QuestionnaireEntry(
    val text: String,
    val unitCode: String?,
    val query: String,
    val issue: GroveValidationIssue?,
) {

    companion object {

        /**
         * Nothing typed or picked.
         */
        val Empty = QuestionnaireEntry(
            text = "",
            unitCode = null,
            query = "",
            issue = null,
        )
    }
}
