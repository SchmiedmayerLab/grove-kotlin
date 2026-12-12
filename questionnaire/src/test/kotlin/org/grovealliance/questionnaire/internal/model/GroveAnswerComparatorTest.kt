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
import java.time.LocalTime

class GroveAnswerComparatorTest {
    private val comparator = GroveAnswerComparator()
    private val yes = GroveChoiceOptionFixtures.create(id = "urn:s|yes")
    private val no = GroveChoiceOptionFixtures.create(id = "urn:s|no")
    private val choice = GroveQuestionnaireTaskFixtures.create(
        kind = GroveTaskKindFixtures.createChoice(options = listOf(yes, no), allowsMultipleSelection = true),
    )

    @Test
    fun `a choice equals an option it picked, by system and code or by code alone`() {
        // given
        val answer = GroveAnswerValueFixtures.createChoice(selected = setOf(yes.id))

        // when
        val bySystem = holds(
            choice,
            GroveEnableCondition.Operator.Equal,
            GroveEnableConditionValueFixtures.createOption(id = "urn:s|yes"),
            answer,
        )
        val byCode = holds(choice, GroveEnableCondition.Operator.Equal, GroveEnableConditionValueFixtures.createOption(id = "yes"), answer)
        val otherSystem = holds(
            choice,
            GroveEnableCondition.Operator.Equal,
            GroveEnableConditionValueFixtures.createOption(id = "urn:t|yes"),
            answer,
        )

        // then
        assertThat(listOf(bySystem, byCode, otherSystem)).containsExactly(true, true, false).inOrder()
    }

    @Test
    fun `a choice is unequal to an option when one of its picks differs`() {
        // given
        val both = GroveAnswerValueFixtures.createChoice(selected = setOf(yes.id, no.id))
        val onlyNo = GroveAnswerValueFixtures.createChoice(selected = setOf(no.id))
        val notNo = GroveEnableConditionValueFixtures.createOption(id = "urn:s|no")

        // when
        val withBoth = holds(choice, GroveEnableCondition.Operator.NotEqual, notNo, both)
        val withOnlyNo = holds(choice, GroveEnableCondition.Operator.NotEqual, notNo, onlyNo)
        val unanswered = holds(choice, GroveEnableCondition.Operator.NotEqual, notNo, answer = null)

        // then
        assertThat(listOf(withBoth, withOnlyNo, unanswered)).containsExactly(true, false, false).inOrder()
    }

    @Test
    fun `a choice compares its Other text and its plain option values`() {
        // given
        val seven = GroveChoiceOptionFixtures.create(
            id = "integer|7",
            answerValue = GroveChoiceOptionAnswerValueFixtures.createInteger(value = 7),
        )
        val task = GroveQuestionnaireTaskFixtures.create(
            kind = GroveTaskKindFixtures.createChoice(options = listOf(seven), hasOtherOption = true),
        )
        val answer = GroveAnswerValueFixtures.createChoice(selected = setOf(seven.id), other = "Tea")

        // when
        val text = holds(task, GroveEnableCondition.Operator.Equal, GroveEnableConditionValueFixtures.createText(value = "Tea"), answer)
        val integer = holds(task, GroveEnableCondition.Operator.Equal, GroveEnableConditionValueFixtures.createInteger(value = 7), answer)

        // then
        assertThat(text).isTrue()
        assertThat(integer).isTrue()
    }

    @Test
    fun `Yes-No and free text compare only by equality`() {
        // given
        val yesNo = GroveQuestionnaireTaskFixtures.create(kind = GroveTaskKindFixtures.createYesNo())
        val text = GroveQuestionnaireTaskFixtures.create(kind = GroveTaskKindFixtures.createFreeText())

        // when
        val equal = holds(
            yesNo,
            GroveEnableCondition.Operator.Equal,
            GroveEnableConditionValueFixtures.createYesNo(value = true),
            GroveAnswerValueFixtures.createYesNo(value = true),
        )
        val unequal = holds(
            text,
            GroveEnableCondition.Operator.NotEqual,
            GroveEnableConditionValueFixtures.createText(value = "a"),
            GroveAnswerValueFixtures.createText(text = "b"),
        )
        val ordered = holds(
            text,
            GroveEnableCondition.Operator.LessThan,
            GroveEnableConditionValueFixtures.createText(value = "b"),
            GroveAnswerValueFixtures.createText(text = "a"),
        )

        // then
        assertThat(listOf(equal, unequal, ordered)).containsExactly(true, true, false).inOrder()
    }

    @Test
    fun `numbers compare in order, integers only with whole answers`() {
        // given
        val task = GroveQuestionnaireTaskFixtures.create(kind = GroveTaskKindFixtures.createNumeric())

        // when
        val greater = holds(
            task,
            GroveEnableCondition.Operator.GreaterThan,
            decimal(1.5),
            GroveAnswerValueFixtures.createNumber(value = 2.0),
        )
        val whole = holds(task, GroveEnableCondition.Operator.Equal, integer(2), GroveAnswerValueFixtures.createNumber(value = 2.0))
        val fraction = holds(task, GroveEnableCondition.Operator.LessThan, integer(3), GroveAnswerValueFixtures.createNumber(value = 2.5))

        // then
        assertThat(listOf(greater, whole, fraction)).containsExactly(true, true, false).inOrder()
    }

    @Test
    fun `a quantity compares only in the unit the task answers in`() {
        // given
        val fixed = GroveQuestionnaireTaskFixtures.create(kind = GroveTaskKindFixtures.createNumeric(unitCode = "mm[Hg]"))
        val chosen = GroveQuestionnaireTaskFixtures.create(kind = GroveTaskKindFixtures.createNumeric())
        val answer = GroveAnswerValueFixtures.createNumber(value = 120.0)

        // when
        val sameUnit = holds(fixed, GroveEnableCondition.Operator.GreaterThanOrEqual, quantity(100.0, "mm[Hg]"), answer)
        val otherUnit = holds(fixed, GroveEnableCondition.Operator.GreaterThanOrEqual, quantity(100.0, "kPa"), answer)
        val anyUnit = holds(fixed, GroveEnableCondition.Operator.GreaterThanOrEqual, quantity(100.0, null), answer)
        val chosenUnit = holds(
            chosen,
            GroveEnableCondition.Operator.Equal,
            quantity(5.0, "kg"),
            GroveAnswerValueFixtures.createQuantity(value = 5.0, unitCode = "kg"),
        )

        // then
        assertThat(listOf(sameUnit, otherUnit, anyUnit, chosenUnit)).containsExactly(true, false, true, true).inOrder()
    }

    @Test
    fun `dates and times compare in order by the task's style`() {
        // given
        val date = dateTimeTask(GroveTaskKind.DateTime.Style.Date)
        val time = dateTimeTask(GroveTaskKind.DateTime.Style.Time)
        val januaryFirst = GroveTemporalValueFixtures.createDate(date = LocalDate.of(2026, 1, 1))
        val januarySecond = GroveTemporalValueFixtures.createDate(date = LocalDate.of(2026, 1, 2))

        // when
        val before = holds(
            date,
            GroveEnableCondition.Operator.LessThan,
            GroveEnableConditionValueFixtures.createTemporal(value = januarySecond),
            GroveAnswerValueFixtures.createTemporal(value = januaryFirst),
        )
        val later = holds(
            time,
            GroveEnableCondition.Operator.GreaterThan,
            GroveEnableConditionValueFixtures.createTemporal(value = GroveTemporalValueFixtures.createTime(time = LocalTime.of(8, 0))),
            GroveAnswerValueFixtures.createTemporal(value = GroveTemporalValueFixtures.createTime(time = LocalTime.of(9, 30))),
        )

        // then
        assertThat(before).isTrue()
        assertThat(later).isTrue()
    }

    @Test
    fun `a value of another type never compares`() {
        // given
        val yesNo = GroveQuestionnaireTaskFixtures.create(kind = GroveTaskKindFixtures.createYesNo())

        // when
        val answer = GroveAnswerValueFixtures.createYesNo(value = true)
        val equal = holds(yesNo, GroveEnableCondition.Operator.Equal, GroveEnableConditionValueFixtures.createText(value = "true"), answer)
        val unequal = holds(
            yesNo,
            GroveEnableCondition.Operator.NotEqual,
            GroveEnableConditionValueFixtures.createText(value = "no"),
            answer,
        )

        // then
        assertThat(equal).isFalse()
        assertThat(unequal).isFalse()
    }

    private fun decimal(value: Double) = GroveEnableConditionValueFixtures.createDecimal(value = value)

    private fun integer(value: Long) = GroveEnableConditionValueFixtures.createInteger(value = value)

    private fun dateTimeTask(style: GroveTaskKind.DateTime.Style) =
        GroveQuestionnaireTaskFixtures.create(kind = GroveTaskKindFixtures.createDateTime(style = style))

    private fun quantity(
        value: Double,
        unitCode: String?,
    ) = GroveEnableConditionValueFixtures.createQuantity(value = value, unitCode = unitCode)

    private fun holds(
        task: GroveQuestionnaireTask,
        operator: GroveEnableCondition.Operator,
        value: GroveEnableCondition.Value,
        answer: GroveAnswerValue?,
    ): Boolean = comparator.holds(
        comparison = GroveEnableConditionFixtures.createComparison(taskId = task.id, operator = operator, value = value),
        task = task,
        answer = answer,
    )
}
