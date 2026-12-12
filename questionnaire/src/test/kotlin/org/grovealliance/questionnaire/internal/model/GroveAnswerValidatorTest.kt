//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class GroveAnswerValidatorTest {
    private val validator = GroveAnswerValidator()

    @Test
    fun `a choice is invalid with too few or too many picks`() {
        // given
        val kind = GroveTaskKindFixtures.createChoice(allowsMultipleSelection = true, minSelections = 2, maxSelections = 3)

        // when
        val tooFew = validate(kind, GroveAnswerValueFixtures.createChoice(selected = setOf("a")))
        val enough = validate(kind, GroveAnswerValueFixtures.createChoice(selected = setOf("a", "b")))
        val tooMany = validate(kind, GroveAnswerValueFixtures.createChoice(selected = setOf("a", "b", "c", "d")))

        // then
        assertThat(tooFew).isEqualTo(invalid(GroveValidationIssueFixtures.createTooFewSelections(minimum = 2)))
        assertThat(enough).isEqualTo(GroveAnswerValidation.Valid)
        assertThat(tooMany).isEqualTo(invalid(GroveValidationIssueFixtures.createTooManySelections(maximum = 3)))
    }

    @Test
    fun `an Other chosen without text is incomplete`() {
        // given
        val kind = GroveTaskKindFixtures.createChoice(hasOtherOption = true)

        // when
        val withoutText = validate(kind, GroveAnswerValueFixtures.createChoice(selected = emptySet(), other = ""))
        val withText = validate(kind, GroveAnswerValueFixtures.createChoice(selected = emptySet(), other = "Tea"))

        // then
        assertThat(withoutText).isEqualTo(GroveAnswerValidationFixtures.createIncomplete(issue = GroveValidationIssue.MissingOtherText))
        assertThat(withText).isEqualTo(GroveAnswerValidation.Valid)
    }

    @Test
    fun `a text is checked against its length bounds in characters as seen`() {
        // given
        val atLeastTwo = GroveTaskKindFixtures.createFreeText(minLength = 2)
        val atMostTwo = GroveTaskKindFixtures.createFreeText(maxLength = 2)
        val twoToThree = GroveTaskKindFixtures.createFreeText(minLength = 2, maxLength = 3)

        // when
        val tooShort = validate(atLeastTwo, GroveAnswerValueFixtures.createText(text = "a"))
        val tooLong = validate(atMostTwo, GroveAnswerValueFixtures.createText(text = "abc"))
        val outOfRange = validate(twoToThree, GroveAnswerValueFixtures.createText(text = "abcd"))
        val emojiPair = validate(atMostTwo, GroveAnswerValueFixtures.createText(text = "👍🏽❤️"))

        // then
        assertThat(tooShort).isEqualTo(invalid(GroveValidationIssueFixtures.createTooShort(minimum = 2)))
        assertThat(tooLong).isEqualTo(invalid(GroveValidationIssueFixtures.createTooLong(maximum = 2)))
        assertThat(outOfRange).isEqualTo(invalid(GroveValidationIssueFixtures.createLengthOutOfRange(minimum = 2, maximum = 3)))
        assertThat(emojiPair).isEqualTo(GroveAnswerValidation.Valid)
    }

    @Test
    fun `a text must match its whole pattern, phrased by the keyboard it asks for`() {
        // given
        val digits = GroveTaskKindFixtures.createFreeText(regex = "[0-9]+", keyboard = GroveTaskKind.FreeText.Keyboard.Phone)
        val plain = GroveTaskKindFixtures.createFreeText(regex = "[0-9]+")

        // when
        val partly = validate(digits, GroveAnswerValueFixtures.createText(text = "12a"))
        val wholly = validate(digits, GroveAnswerValueFixtures.createText(text = "123"))
        val unphrased = validate(plain, GroveAnswerValueFixtures.createText(text = "a"))

        // then
        assertThat(partly).isEqualTo(invalid(GroveValidationIssueFixtures.createUnexpectedFormat(GroveValidationIssue.Format.Phone)))
        assertThat(wholly).isEqualTo(GroveAnswerValidation.Valid)
        assertThat(unphrased).isEqualTo(invalid(GroveValidationIssueFixtures.createUnexpectedFormat(GroveValidationIssue.Format.Other)))
    }

    @Test
    fun `a web address must be absolute`() {
        // given
        val kind = GroveTaskKindFixtures.createFreeText(expectsUrl = true)

        // when
        val relative = validate(kind, GroveAnswerValueFixtures.createText(text = "example.org"))
        val absolute = validate(kind, GroveAnswerValueFixtures.createText(text = "https://example.org"))

        // then
        assertThat(relative).isEqualTo(invalid(GroveValidationIssueFixtures.createUnexpectedFormat(GroveValidationIssue.Format.WebAddress)))
        assertThat(absolute).isEqualTo(GroveAnswerValidation.Valid)
    }

    @Test
    fun `a date is checked against its bounds`() {
        // given
        val first = GroveTemporalValueFixtures.createDate(date = LocalDate.of(2026, 1, 1))
        val last = GroveTemporalValueFixtures.createDate(date = LocalDate.of(2026, 1, 31))
        val kind = GroveTaskKindFixtures.createDateTime(minValue = first, maxValue = last)

        // when
        val before = validate(kind, dateAnswer(LocalDate.of(2025, 12, 31)))
        val within = validate(kind, GroveAnswerValueFixtures.createTemporal(last))
        val after = validate(kind, dateAnswer(LocalDate.of(2026, 2, 1)))

        // then
        assertThat(before).isEqualTo(invalid(GroveValidationIssueFixtures.createTooEarly(minimum = first)))
        assertThat(within).isEqualTo(GroveAnswerValidation.Valid)
        assertThat(after).isEqualTo(invalid(GroveValidationIssueFixtures.createTooLate(maximum = last)))
    }

    @Test
    fun `a time is checked against its bounds by time of day`() {
        // given
        val nine = GroveTemporalValueFixtures.createTime(time = LocalTime.of(9, 0))
        val kind = GroveTaskKindFixtures.createDateTime(style = GroveTaskKind.DateTime.Style.Time, minValue = nine)
        val earlyOnLaterDay = GroveTemporalValueFixtures.createDateTime(dateTime = LocalDateTime.of(2026, 1, 2, 8, 0))

        // when
        val early = validate(kind, GroveAnswerValueFixtures.createTemporal(earlyOnLaterDay))

        // then
        assertThat(early).isEqualTo(invalid(GroveValidationIssueFixtures.createTooEarly(minimum = nine)))
    }

    @Test
    fun `a number is checked against its inclusive bounds and decimal places`() {
        // given
        val kind = GroveTaskKindFixtures.createNumeric(minimum = 1.0, maximum = 10.0, maxDecimalPlaces = 1)

        // when
        val below = validate(kind, GroveAnswerValueFixtures.createNumber(value = 0.5))
        val bound = validate(kind, GroveAnswerValueFixtures.createNumber(value = 10.0))
        val above = validate(kind, GroveAnswerValueFixtures.createQuantity(value = 10.5))
        val precise = validate(kind, GroveAnswerValueFixtures.createNumber(value = 2.25))

        // then
        assertThat(below).isEqualTo(invalid(GroveValidationIssueFixtures.createBelowMinimum(minimum = 1.0)))
        assertThat(bound).isEqualTo(GroveAnswerValidation.Valid)
        assertThat(above).isEqualTo(invalid(GroveValidationIssueFixtures.createAboveMaximum(maximum = 10.0)))
        assertThat(precise).isEqualTo(invalid(GroveValidationIssueFixtures.createTooManyDecimalPlaces(maximum = 1)))
    }

    @Test
    fun `a file larger than the limit is invalid`() {
        // given
        val kind = GroveTaskKindFixtures.createFileAttachment(maxSize = 2)
        val small = GroveAttachmentsFileFixtures.create(fileName = "small.pdf", data = ByteArray(2))
        val large = GroveAttachmentsFileFixtures.create(fileName = "large.pdf", data = ByteArray(3))

        // when
        val validation = validate(kind, GroveAnswerValueFixtures.createAttachments(files = listOf(small, large)))

        // then
        assertThat(validation).isEqualTo(invalid(GroveValidationIssueFixtures.createFileTooLarge(fileName = "large.pdf", maximumBytes = 2)))
    }

    @Test
    fun `kinds without settings accept every answer`() {
        // when
        val yesNo = validate(GroveTaskKindFixtures.createYesNo(), GroveAnswerValueFixtures.createYesNo())
        val unbounded = validate(GroveTaskKindFixtures.createFreeText(), GroveAnswerValueFixtures.createText(text = ""))

        // then
        assertThat(yesNo).isEqualTo(GroveAnswerValidation.Valid)
        assertThat(unbounded).isEqualTo(GroveAnswerValidation.Valid)
    }

    private fun validate(
        kind: GroveTaskKind,
        answer: GroveAnswerValue,
    ): GroveAnswerValidation = validator.validate(GroveQuestionnaireTaskFixtures.create(kind = kind), answer)

    private fun dateAnswer(date: LocalDate): GroveAnswerValue =
        GroveAnswerValueFixtures.createTemporal(GroveTemporalValueFixtures.createDate(date = date))

    private fun invalid(issue: GroveValidationIssue): GroveAnswerValidation = GroveAnswerValidationFixtures.createInvalid(issue = issue)
}
