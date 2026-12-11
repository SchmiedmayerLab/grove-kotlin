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

class GroveQuestionnaireAnswersTest {
    private val questionnaire = GroveQuestionnaireFixtures.create(
        sections = listOf(
            GroveQuestionnaireSectionFixtures.create(
                tasks = listOf(
                    GroveQuestionnaireTaskFixtures.create(
                        id = "n",
                        kind = GroveTaskKindFixtures.createNumeric(),
                        initialValue = GroveAnswerValueFixtures.createNumber(value = 1.5),
                    ),
                    GroveQuestionnaireTaskFixtures.create(id = "t", kind = GroveTaskKindFixtures.createFreeText()),
                ),
            ),
        ),
    )

    @Test
    fun `an answer replaces the one before`() {
        // given
        val answers = GroveQuestionnaireAnswers.Empty.withAnswer("t", GroveAnswerValueFixtures.createText(text = "a"))

        // when
        val updated = answers.withAnswer("t", GroveAnswerValueFixtures.createText(text = "b"))

        // then
        assertThat(updated.value("t")).isEqualTo(GroveAnswerValueFixtures.createText(text = "b"))
        assertThat(answers.value("t")).isEqualTo(GroveAnswerValueFixtures.createText(text = "a"))
    }

    @Test
    fun `an empty answer removes the one before`() {
        // given
        val answers = GroveQuestionnaireAnswers.Empty.withAnswer("t", GroveAnswerValueFixtures.createText(text = "a"))

        // when
        val updated = answers.withAnswer("t", GroveAnswerValueFixtures.createText(text = ""))

        // then
        assertThat(updated).isEqualTo(GroveQuestionnaireAnswers.Empty)
    }

    @Test
    fun `removing an answer leaves the others`() {
        // given
        val answers = GroveQuestionnaireAnswers.Empty
            .withAnswer("t", GroveAnswerValueFixtures.createText(text = "a"))
            .withAnswer("n", GroveAnswerValueFixtures.createNumber(value = 2.0))

        // when
        val updated = answers.withoutAnswer("t")

        // then
        assertThat(updated.values).containsExactly("n", GroveAnswerValueFixtures.createNumber(value = 2.0))
    }

    @Test
    fun `the initial answers are the tasks' initial values`() {
        // when
        val answers = GroveQuestionnaireAnswers.initial(questionnaire)

        // then
        assertThat(answers.values).containsExactly("n", GroveAnswerValueFixtures.createNumber(value = 1.5))
    }

    @Test
    fun `seeded answers are not entered answers`() {
        // given
        val initial = GroveQuestionnaireAnswers.initial(questionnaire)

        // when
        val removedSeed = initial.withoutAnswer("n")

        // then
        assertThat(initial.hasEnteredAnswers(initial)).isFalse()
        assertThat(removedSeed.hasEnteredAnswers(initial)).isFalse()
    }

    @Test
    fun `a changed or new answer is an entered answer`() {
        // given
        val initial = GroveQuestionnaireAnswers.initial(questionnaire)

        // when
        val changed = initial.withAnswer("n", GroveAnswerValueFixtures.createNumber(value = 3.0))
        val added = initial.withAnswer("t", GroveAnswerValueFixtures.createText(text = "a"))

        // then
        assertThat(changed.hasEnteredAnswers(initial)).isTrue()
        assertThat(added.hasEnteredAnswers(initial)).isTrue()
    }
}
