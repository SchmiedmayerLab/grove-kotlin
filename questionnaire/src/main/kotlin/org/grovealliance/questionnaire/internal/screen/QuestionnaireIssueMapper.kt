//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.screen

import org.grovealliance.questionnaire.internal.model.GroveLanguageResolver
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaire
import org.grovealliance.questionnaire.internal.model.GroveValidationIssue
import org.grovealliance.resources.Plurals
import org.grovealliance.resources.Strings
import org.grovealliance.ui.StringResource

/**
 * Phrases what is wrong with an answer.
 */
internal interface QuestionnaireIssueMapper {

    /**
     * The message for [issue] in [questionnaire], with its bounds formatted for the current locale
     * and the questionnaire's own messages in the language resolved for it.
     */
    fun map(
        issue: GroveValidationIssue,
        questionnaire: GroveQuestionnaire,
    ): StringResource
}

/**
 * Formats the bounds in an issue with [formatter].
 */
internal class QuestionnaireIssueMapperImpl(
    private val formatter: QuestionnaireValueFormatter,
    private val languages: GroveLanguageResolver,
) : QuestionnaireIssueMapper {

    @Suppress("detekt:CyclomaticComplexMethod")
    override fun map(
        issue: GroveValidationIssue,
        questionnaire: GroveQuestionnaire,
    ): StringResource = when (issue) {
        is GroveValidationIssue.TooFewSelections ->
            StringResource.quantity(Plurals.questionnaire_too_few_selections, issue.minimum, issue.minimum)
        is GroveValidationIssue.TooManySelections ->
            StringResource.quantity(Plurals.questionnaire_too_many_selections, issue.maximum, issue.maximum)
        GroveValidationIssue.MissingOtherText -> StringResource(Strings.questionnaire_missing_other_text)
        is GroveValidationIssue.TooShort -> StringResource.quantity(Plurals.questionnaire_too_short, issue.minimum, issue.minimum)
        is GroveValidationIssue.TooLong -> StringResource.quantity(Plurals.questionnaire_too_long, issue.maximum, issue.maximum)
        is GroveValidationIssue.LengthOutOfRange ->
            StringResource(Strings.questionnaire_length_out_of_range, issue.minimum, issue.maximum)
        is GroveValidationIssue.UnexpectedFormat -> StringResource(format(issue.format))
        is GroveValidationIssue.TooEarly -> StringResource(Strings.questionnaire_too_early, formatter.temporal(issue.minimum))
        is GroveValidationIssue.TooLate -> StringResource(Strings.questionnaire_too_late, formatter.temporal(issue.maximum))
        is GroveValidationIssue.BelowMinimum -> StringResource(Strings.questionnaire_below_minimum, formatter.number(issue.minimum))
        is GroveValidationIssue.AboveMaximum -> StringResource(Strings.questionnaire_above_maximum, formatter.number(issue.maximum))
        is GroveValidationIssue.TooManyDecimalPlaces ->
            StringResource.quantity(Plurals.questionnaire_too_many_decimal_places, issue.maximum, issue.maximum)
        is GroveValidationIssue.FileTooLarge ->
            StringResource(Strings.questionnaire_file_too_large, issue.fileName, formatter.fileSize(issue.maximumBytes))
        is GroveValidationIssue.Constraint -> StringResource(issue.message.resolved(languages.renderingLanguage(questionnaire)))
        is GroveValidationIssue.Custom -> issue.message
    }

    private fun format(format: GroveValidationIssue.Format): Int = when (format) {
        GroveValidationIssue.Format.WebAddress -> Strings.questionnaire_format_web_address
        GroveValidationIssue.Format.Email -> Strings.questionnaire_format_email
        GroveValidationIssue.Format.Phone -> Strings.questionnaire_format_phone
        GroveValidationIssue.Format.Number -> Strings.questionnaire_format_number
        GroveValidationIssue.Format.Other -> Strings.questionnaire_format_other
    }
}
