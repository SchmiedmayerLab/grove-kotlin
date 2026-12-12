//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.screen

import com.google.common.truth.Truth.assertThat
import org.grovealliance.core.foundation.FakeLocaleProvider
import org.grovealliance.questionnaire.internal.model.GroveLanguageResolverImpl
import org.grovealliance.questionnaire.internal.model.GroveLocalizedTextFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireSectionFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireTaskConstraintFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireTaskFixtures
import org.grovealliance.questionnaire.internal.model.GroveTemporalValueFixtures
import org.grovealliance.questionnaire.internal.model.GroveValidationIssue
import org.grovealliance.questionnaire.internal.model.GroveValidationIssueFixtures
import org.grovealliance.resources.Plurals
import org.grovealliance.resources.Strings
import org.grovealliance.ui.StringResource
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

class QuestionnaireIssueMapperTest {
    private val localeProvider = FakeLocaleProvider()
    private val mapper = QuestionnaireIssueMapperImpl(
        formatter = QuestionnaireValueFormatterImpl(localeProvider = localeProvider),
        languages = GroveLanguageResolverImpl(localeProvider = localeProvider),
    )
    private val questionnaire = GroveQuestionnaireFixtures.create()

    @Test
    fun `counts are phrased with plurals`() {
        // when
        val messages = listOf(
            GroveValidationIssueFixtures.createTooFewSelections(minimum = 2),
            GroveValidationIssueFixtures.createTooManySelections(maximum = 3),
            GroveValidationIssueFixtures.createTooShort(minimum = 4),
            GroveValidationIssueFixtures.createTooLong(maximum = 5),
            GroveValidationIssueFixtures.createTooManyDecimalPlaces(maximum = 1),
        ).map { mapper.map(it, questionnaire) }

        // then
        assertThat(messages).containsExactly(
            StringResource.quantity(Plurals.questionnaire_too_few_selections, 2, 2),
            StringResource.quantity(Plurals.questionnaire_too_many_selections, 3, 3),
            StringResource.quantity(Plurals.questionnaire_too_short, 4, 4),
            StringResource.quantity(Plurals.questionnaire_too_long, 5, 5),
            StringResource.quantity(Plurals.questionnaire_too_many_decimal_places, 1, 1),
        ).inOrder()
    }

    @Test
    fun `each expected format has its own message`() {
        // when
        val messages = GroveValidationIssue.Format.entries.map {
            mapper.map(GroveValidationIssueFixtures.createUnexpectedFormat(format = it), questionnaire)
        }

        // then
        assertThat(messages).containsExactly(
            StringResource(Strings.questionnaire_format_web_address),
            StringResource(Strings.questionnaire_format_email),
            StringResource(Strings.questionnaire_format_phone),
            StringResource(Strings.questionnaire_format_number),
            StringResource(Strings.questionnaire_format_other),
        ).inOrder()
    }

    @Test
    fun `bounds are formatted for the current locale`() {
        // given
        localeProvider.setCurrentLocale(Locale.GERMANY)

        // when
        val messages = listOf(
            GroveValidationIssueFixtures.createBelowMinimum(minimum = 1.5),
            GroveValidationIssueFixtures.createAboveMaximum(maximum = 1234.0),
            GroveValidationIssueFixtures.createTooEarly(minimum = GroveTemporalValueFixtures.createDate(date = LocalDate.of(2026, 1, 1))),
            GroveValidationIssueFixtures.createTooLate(maximum = GroveTemporalValueFixtures.createTime(time = LocalTime.of(18, 30))),
        ).map { mapper.map(it, questionnaire) }

        // then
        assertThat(messages).containsExactly(
            StringResource(Strings.questionnaire_below_minimum, "1,5"),
            StringResource(Strings.questionnaire_above_maximum, "1.234"),
            StringResource(Strings.questionnaire_too_early, "01.01.2026"),
            StringResource(Strings.questionnaire_too_late, "18:30"),
        ).inOrder()
    }

    @Test
    fun `the questionnaire's own messages are shown in the language resolved for the current locale`() {
        // given
        localeProvider.setCurrentLocale(Locale.forLanguageTag("es-US"))
        val issue = GroveValidationIssueFixtures.createConstraint(
            message = GroveLocalizedTextFixtures.create(base = "Too high", translations = mapOf("es-US" to "Demasiado alto")),
        )

        val questionnaire = GroveQuestionnaireFixtures.create(
            sections = listOf(
                GroveQuestionnaireSectionFixtures.create(
                    tasks = listOf(GroveQuestionnaireTaskFixtures.create(constraints = listOf(constraint(issue)))),
                ),
            ),
        )

        // when
        val message = mapper.map(issue, questionnaire)

        // then
        assertThat(message).isEqualTo(StringResource("Demasiado alto"))
    }

    @Test
    fun `other issues have fixed messages, file sizes in kB or MB`() {
        // when
        val messages = listOf(
            GroveValidationIssue.MissingOtherText,
            GroveValidationIssueFixtures.createLengthOutOfRange(minimum = 2, maximum = 8),
            GroveValidationIssueFixtures.createFileTooLarge(fileName = "scan.pdf", maximumBytes = 5_000_000),
            GroveValidationIssueFixtures.createFileTooLarge(fileName = "note.txt", maximumBytes = 1_500),
        ).map { mapper.map(it, questionnaire) }

        // then
        assertThat(messages).containsExactly(
            StringResource(Strings.questionnaire_missing_other_text),
            StringResource(Strings.questionnaire_length_out_of_range, 2, 8),
            StringResource(Strings.questionnaire_file_too_large, "scan.pdf", "5 MB"),
            StringResource(Strings.questionnaire_file_too_large, "note.txt", "1.5 kB"),
        ).inOrder()
    }

    private fun constraint(
        issue: GroveValidationIssue.Constraint,
    ) = GroveQuestionnaireTaskConstraintFixtures.create(message = issue.message)
}
