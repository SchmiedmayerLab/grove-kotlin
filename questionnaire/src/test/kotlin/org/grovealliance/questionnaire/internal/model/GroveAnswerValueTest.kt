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

class GroveAnswerValueTest {
    private val first = GroveChoiceOptionFixtures.create(id = "first")
    private val second = GroveChoiceOptionFixtures.create(id = "second")
    private val none = GroveChoiceOptionFixtures.create(id = "none", isExclusive = true)
    private val single = GroveTaskKindFixtures.createChoice(options = listOf(first, second), hasOtherOption = true)
    private val multiple = GroveTaskKindFixtures.createChoice(
        options = listOf(first, second, none),
        hasOtherOption = true,
        allowsMultipleSelection = true,
    )

    @Test
    fun `empty text, empty choice and no files are empty answers`() {
        // given
        val empties = listOf(
            GroveAnswerValueFixtures.createText(text = ""),
            GroveAnswerValue.Choice.Empty,
            GroveAnswerValueFixtures.createAttachments(files = emptyList()),
        )

        // then
        assertThat(empties.map { it.isEmpty }).containsExactly(true, true, true)
    }

    @Test
    fun `a chosen Other without text is an answer`() {
        // when
        val choice = GroveAnswerValueFixtures.createChoice(selected = emptySet(), other = "")

        // then
        assertThat(choice.isEmpty).isFalse()
    }

    @Test
    fun `picking an option in a single choice replaces the answer and Other`() {
        // given
        val choice = GroveAnswerValueFixtures.createChoice(selected = setOf(first.id)).toggledOther(single).withOtherText("Tea")

        // when
        val toggled = choice.toggled(second, single)

        // then
        assertThat(toggled).isEqualTo(GroveAnswerValueFixtures.createChoice(selected = setOf(second.id)))
    }

    @Test
    fun `picking the picked option of a single choice clears it`() {
        // given
        val choice = GroveAnswerValue.Choice.Empty.toggled(first, single)

        // when
        val toggled = choice.toggled(first, single)

        // then
        assertThat(toggled).isEqualTo(GroveAnswerValue.Choice.Empty)
    }

    @Test
    fun `picking options of a multiple choice adds and removes them`() {
        // given
        val choice = GroveAnswerValue.Choice.Empty.toggled(first, multiple).toggled(second, multiple)

        // when
        val toggled = choice.toggled(first, multiple)

        // then
        assertThat(choice.selected).containsExactly(first.id, second.id)
        assertThat(toggled.selected).containsExactly(second.id)
    }

    @Test
    fun `an exclusive option clears the other picks and Other`() {
        // given
        val choice = GroveAnswerValue.Choice.Empty.toggled(first, multiple).toggledOther(multiple)

        // when
        val toggled = choice.toggled(none, multiple)

        // then
        assertThat(toggled).isEqualTo(GroveAnswerValueFixtures.createChoice(selected = setOf(none.id)))
    }

    @Test
    fun `another option clears the exclusive one`() {
        // given
        val choice = GroveAnswerValue.Choice.Empty.toggled(none, multiple)

        // when
        val toggled = choice.toggled(first, multiple)

        // then
        assertThat(toggled.selected).containsExactly(first.id)
    }

    @Test
    fun `Other in a single choice replaces the answer and clears it when chosen again`() {
        // given
        val choice = GroveAnswerValue.Choice.Empty.toggled(first, single)

        // when
        val chosen = choice.toggledOther(single)
        val unchosen = chosen.withOtherText("Tea").toggledOther(single)

        // then
        assertThat(chosen).isEqualTo(GroveAnswerValueFixtures.createChoice(selected = emptySet(), other = ""))
        assertThat(unchosen).isEqualTo(GroveAnswerValue.Choice.Empty)
    }

    @Test
    fun `Other in a multiple choice keeps the picked options`() {
        // given
        val choice = GroveAnswerValue.Choice.Empty.toggled(first, multiple)

        // when
        val chosen = choice.toggledOther(multiple).withOtherText("Tea")
        val unchosen = chosen.toggledOther(multiple)

        // then
        assertThat(chosen).isEqualTo(GroveAnswerValueFixtures.createChoice(selected = setOf(first.id), other = "Tea"))
        assertThat(unchosen).isEqualTo(GroveAnswerValueFixtures.createChoice(selected = setOf(first.id)))
    }

    @Test
    fun `Other text is ignored while Other is not chosen`() {
        // given
        val choice = GroveAnswerValue.Choice.Empty.toggled(first, single)

        // when
        val updated = choice.withOtherText("Tea")

        // then
        assertThat(updated).isEqualTo(choice)
    }

    @Test
    fun `attached files compare by content`() {
        // given
        val file = GroveAttachmentsFileFixtures.create(id = "1", fileName = "a.png", contentType = "image/png", data = byteArrayOf(1, 2))

        // when
        val copy = file.copy(data = byteArrayOf(1, 2))

        // then
        assertThat(copy).isEqualTo(file)
        assertThat(copy.hashCode()).isEqualTo(file.hashCode())
        assertThat(copy.size).isEqualTo(2)
    }
}
