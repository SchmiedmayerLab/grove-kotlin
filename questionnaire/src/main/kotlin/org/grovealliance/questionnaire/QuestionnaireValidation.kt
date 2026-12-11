//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire

import dev.ohs.fhir.model.r4.QuestionnaireResponse

/**
 * The [issues] a [QuestionnaireValidator] found, and the [response] the answers give, `null` when
 * none can be written.
 */
data class QuestionnaireValidation(
    val issues: List<QuestionnaireIssue>,
    val response: QuestionnaireResponse?,
) {

    /**
     * Whether the questionnaire can be shown and answered: no issue is an error.
     */
    val isValid: Boolean
        get() = issues.none { it.severity == QuestionnaireIssue.Severity.ERROR }
}

/**
 * One issue a [QuestionnaireValidator] found.
 *
 * @param linkId the item the issue is about, `null` for the whole questionnaire
 */
data class QuestionnaireIssue(
    val severity: Severity,
    val kind: Kind,
    val linkId: String?,
    val message: String,
) {

    /**
     * How serious an issue is.
     */
    enum class Severity {

        /**
         * The questionnaire can't be shown, or a response to it can't be written.
         */
        ERROR,

        /**
         * The questionnaire can be shown, but may not be fit to be.
         */
        WARNING,
    }

    /**
     * What an issue is about.
     */
    enum class Kind {

        /**
         * An item type, extension or value isn't supported or is malformed.
         */
        UNSUPPORTED,

        /**
         * A FHIRPath expression can't be prepared or evaluated.
         */
        EXPRESSION,

        /**
         * No page has anything to show before any answer.
         */
        NOTHING_TO_SHOW,

        /**
         * An answer doesn't fit or isn't accepted, answers a question that isn't shown or carries other
         * text than its item, or a shown required question has none.
         */
        ANSWER,

        /**
         * No response can be written, such as without a url, semantic version or language.
         */
        RESPONSE,

        /**
         * The questionnaire may not be fit to show, such as a draft.
         */
        ADMINISTRATION,
    }
}
