//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire

import dev.ohs.fhir.model.r4.Questionnaire
import dev.ohs.fhir.model.r4.QuestionnaireResponse

/**
 * A [QuestionnaireValidator] reporting the issues set by [setIssues] for every validation, and
 * recording the responses it was given.
 */
class FakeQuestionnaireValidator : QuestionnaireValidator {
    private var issues: List<QuestionnaireIssue> = emptyList()
    private val validatedResponses = mutableListOf<Pair<Questionnaire, QuestionnaireResponse>>()

    /**
     * The questionnaires and responses validated together, in order.
     */
    val validated: List<Pair<Questionnaire, QuestionnaireResponse>> get() = validatedResponses.toList()

    /**
     * Reports [issues] for every following validation.
     */
    fun setIssues(issues: List<QuestionnaireIssue>) {
        this.issues = issues
    }

    override fun validate(questionnaire: Questionnaire): QuestionnaireValidation = QuestionnaireValidation(
        issues = issues,
        response = null,
    )

    override fun validate(
        questionnaire: Questionnaire,
        response: QuestionnaireResponse,
    ): QuestionnaireValidation {
        validatedResponses += questionnaire to response
        return QuestionnaireValidation(
            issues = issues,
            response = response,
        )
    }
}
