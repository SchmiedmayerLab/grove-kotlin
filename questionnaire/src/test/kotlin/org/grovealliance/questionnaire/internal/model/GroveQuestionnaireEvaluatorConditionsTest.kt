//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

import com.google.common.truth.Truth.assertThat
import org.grovealliance.questionnaire.internal.fhir.FhirMapperFixtures
import org.grovealliance.questionnaire.internal.fhir.QuestionnaireExamples
import org.junit.Test

/**
 * The enable conditions of the `conditions` example questionnaire, evaluated as the participant answers.
 */
class GroveQuestionnaireEvaluatorConditionsTest {
    private val evaluator = GroveQuestionnaireEvaluatorImpl(
        comparator = GroveAnswerComparator(),
        validator = GroveAnswerValidator(),
    )
    private val expressions = FakeGroveExpressionEvaluator()
    private val questionnaire = FhirMapperFixtures.createQuestionnaireMapper()
        .map(QuestionnaireExamples.example("conditions+en-US"))
        .getOrThrow()
    private val generalQuestions = listOf("traveled", "moved", "new-job").map(::task)
    private val tellMore = task("tell-more")
    private val tellMoreDetail = task("tell-more-detail")
    private val allClear = task("all-clear")
    private val hobby = task("hobby")
    private val sportsKind = task("sports-kind")
    private val hobbyWeekly = task("hobby-weekly")
    private val yes = GroveAnswerValueFixtures.createYesNo(value = true)
    private val no = GroveAnswerValueFixtures.createYesNo(value = false)

    @Test
    fun `a follow-up question is asked once any general question is answered yes`() {
        // given
        val answers = GroveQuestionnaireAnswers.Empty.withAnswer(generalQuestions.first().id, yes)

        // when
        val evaluation = evaluator.evaluate(questionnaire, expressions, answers)

        // then
        assertThat(evaluation.isEnabled(tellMore)).isTrue()
        assertThat(evaluation.isEnabled(tellMoreDetail)).isFalse()
        assertThat(evaluation.isEnabled(allClear)).isFalse()
    }

    @Test
    fun `a follow-up chain is dropped when its general answers turn to no`() {
        // given
        val answers = allNo().withAnswer(tellMore.id, yes)

        // when
        val evaluation = evaluator.evaluate(questionnaire, expressions, answers)

        // then
        assertThat(evaluation.isEnabled(allClear)).isTrue()
        assertThat(evaluation.isEnabled(tellMore)).isFalse()
        assertThat(evaluation.isEnabled(tellMoreDetail)).isFalse()
        assertThat(evaluation.isSettled(tellMoreDetail)).isTrue()
        assertThat(evaluation.submittedAnswers().value(tellMore.id)).isNull()
    }

    @Test
    fun `follow-up questions stay in the progress until they are ruled out`() {
        // given
        val page = questionnaire.sections.first()

        // when
        val open = evaluator.evaluate(questionnaire, expressions, GroveQuestionnaireAnswers.Empty).progress(page)
        val ruledOut = evaluator.evaluate(questionnaire, expressions, allNo()).progress(page)

        // then
        assertThat(open.completed).isEqualTo(0)
        assertThat(ruledOut.completed).isEqualTo(generalQuestions.size)
        assertThat(open.remaining - ruledOut.remaining).isEqualTo(generalQuestions.size + listOf(tellMore, tellMoreDetail).size)
    }

    @Test
    fun `picking an option asks the questions of that option`() {
        // when
        val sports = evaluator.evaluate(questionnaire, expressions, GroveQuestionnaireAnswers.Empty.withAnswer(hobby.id, pick("sports")))
        val reading = evaluator.evaluate(questionnaire, expressions, GroveQuestionnaireAnswers.Empty.withAnswer(hobby.id, pick("reading")))

        // then
        assertThat(sports.isEnabled(sportsKind)).isTrue()
        assertThat(reading.isEnabled(sportsKind)).isFalse()
    }

    @Test
    fun `a not-equal question is asked only once an option other than the excluded one is picked`() {
        // when
        val unanswered = evaluator.evaluate(questionnaire, expressions, GroveQuestionnaireAnswers.Empty)
        val reading = evaluator.evaluate(questionnaire, expressions, GroveQuestionnaireAnswers.Empty.withAnswer(hobby.id, pick("reading")))
        val none = evaluator.evaluate(questionnaire, expressions, GroveQuestionnaireAnswers.Empty.withAnswer(hobby.id, pick("none")))

        // then
        assertThat(unanswered.isEnabled(hobbyWeekly)).isFalse()
        assertThat(reading.isEnabled(hobbyWeekly)).isTrue()
        assertThat(none.isEnabled(hobbyWeekly)).isFalse()
    }

    private fun allNo(): GroveQuestionnaireAnswers =
        generalQuestions.fold(GroveQuestionnaireAnswers.Empty) { answers, task -> answers.withAnswer(task.id, no) }

    private fun pick(code: String) = GroveAnswerValueFixtures.createChoice(selected = setOf("urn:grove:sample|$code"))

    private fun task(id: String): GroveQuestionnaireTask = requireNotNull(questionnaire.task(id)) { "No task $id" }
}
