//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.fhir

import com.google.common.truth.Truth.assertThat
import org.grovealliance.questionnaire.internal.model.GroveAnswerComparator
import org.grovealliance.questionnaire.internal.model.GroveAnswerValidation
import org.grovealliance.questionnaire.internal.model.GroveAnswerValidationFixtures
import org.grovealliance.questionnaire.internal.model.GroveAnswerValidator
import org.grovealliance.questionnaire.internal.model.GroveAnswerValue
import org.grovealliance.questionnaire.internal.model.GroveAnswerValueFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireAnswersFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireEvaluation
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireEvaluatorImpl
import org.grovealliance.questionnaire.internal.model.GroveValidationIssueFixtures
import org.junit.Test

/**
 * The expressions of the `expressions` example questionnaire, evaluated by HAPI's engine as the
 * participant answers.
 */
class FhirExpressionEvaluatorExamplesTest {
    private val factory = FhirMapperFixtures.createExpressionEvaluatorFactory()
    private val evaluator = GroveQuestionnaireEvaluatorImpl(
        comparator = GroveAnswerComparator(),
        validator = GroveAnswerValidator(),
    )

    @Test
    fun `a calculated answer converts another answer`() {
        // when
        val evaluation = evaluate(DISTANCE_MILES to GroveAnswerValueFixtures.createNumber(value = 5.0))

        // then
        assertThat(evaluation.answers.value(DISTANCE_KM)).isEqualTo(GroveAnswerValueFixtures.createNumber(value = 8.04672))
        assertThat(evaluation.expressionFailures).isEmpty()
    }

    @Test
    fun `a pair of questions is answered both or neither`() {
        // given
        val shortest = GroveAnswerValueFixtures.createNumber(value = 6.0)
        val longest = GroveAnswerValueFixtures.createNumber(value = 9.0)

        // when
        val onlyShortest = evaluate(SHORTEST_SLEEP to shortest)
        val both = evaluate(SHORTEST_SLEEP to shortest, LONGEST_SLEEP to longest)

        // then
        val task = requireNotNull(onlyShortest.questionnaire.task(SHORTEST_SLEEP))
        assertThat(onlyShortest.validation(task)).isEqualTo(
            GroveAnswerValidationFixtures.createInvalid(
                issue = GroveValidationIssueFixtures.createConstraint(message = task.constraints.single().message),
            ),
        )
        assertThat(both.validations).isEmpty()
        assertThat(both.validation(requireNotNull(both.questionnaire.task(LONGEST_SLEEP)))).isEqualTo(GroveAnswerValidation.Valid)
        assertThat(both.expressionFailures).isEmpty()
    }

    private fun evaluate(vararg answers: Pair<String, GroveAnswerValue>): GroveQuestionnaireEvaluation {
        val resource = QuestionnaireExamples.example("expressions+en-US")
        val questionnaire = FhirMapperFixtures.createQuestionnaireMapper().map(resource).getOrThrow()
        val expressions = factory.create(resource, questionnaire).getOrThrow()
        return evaluator.evaluate(questionnaire, expressions, GroveQuestionnaireAnswersFixtures.create(values = answers.toMap()))
    }

    private companion object {
        const val DISTANCE_MILES = "distance-miles"
        const val DISTANCE_KM = "distance-km"
        const val SHORTEST_SLEEP = "shortest-sleep"
        const val LONGEST_SLEEP = "longest-sleep"
    }
}
