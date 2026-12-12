//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.fhir

import com.google.common.truth.Truth.assertThat
import dev.ohs.fhir.model.r4.Questionnaire
import dev.ohs.fhir.model.r4.terminologies.QuestionnaireItemType
import org.grovealliance.questionnaire.fixtures.CodingFixtures
import org.grovealliance.questionnaire.fixtures.ExpressionFixtures
import org.grovealliance.questionnaire.fixtures.ExtensionFixtures
import org.grovealliance.questionnaire.fixtures.IntegerFixtures
import org.grovealliance.questionnaire.fixtures.QuestionnaireFixtures
import org.grovealliance.questionnaire.fixtures.QuestionnaireItemAnswerOptionFixtures
import org.grovealliance.questionnaire.fixtures.QuestionnaireItemFixtures
import org.grovealliance.questionnaire.internal.model.GroveAnswerValue
import org.grovealliance.questionnaire.internal.model.GroveAnswerValueFixtures
import org.grovealliance.questionnaire.internal.model.GroveExpressionEvaluator
import org.grovealliance.questionnaire.internal.model.GroveExpressionScopeFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaire
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireAnswers
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireAnswersFixtures
import org.grovealliance.questionnaire.internal.model.GroveTaskKind
import org.grovealliance.questionnaire.internal.model.GroveTemporalValueFixtures
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class FhirExpressionEvaluatorTest {
    private val factory = FhirMapperFixtures.createExpressionEvaluatorFactory()
    private val none = GroveQuestionnaireAnswersFixtures.create()

    @Test
    fun `an expression on a task sees its item, the questionnaire item and the questionnaire, answered or not`() {
        // given
        val (evaluator, _) = evaluator(QuestionnaireItemFixtures.create(linkId = "a", text = "A"))
        val expression = "%context.linkId = 'a' and linkId = 'a' and %qitem.text = 'A' and " +
            "%questionnaire.url = 'https://example.org/questionnaire'"

        // when
        val unanswered = evaluator.evaluateBoolean(expression, GroveExpressionScopeFixtures.createItem(taskId = "a"), none)
        val answered = evaluator.evaluateBoolean(expression, GroveExpressionScopeFixtures.createItem(taskId = "a"), answers("a" to yes()))

        // then
        assertThat(unanswered.getOrThrow()).isEqualTo(GroveExpressionEvaluator.Outcome.True)
        assertThat(answered.getOrThrow()).isEqualTo(GroveExpressionEvaluator.Outcome.True)
    }

    @Test
    fun `an expression reads the answers through the response, empty while unanswered`() {
        // given
        val (evaluator, _) = evaluator(QuestionnaireItemFixtures.create(linkId = "a"))
        val expression = "%resource.item.where(linkId = 'a').answer.value"

        // when
        val unanswered = evaluator.evaluateBoolean(expression, GroveExpressionEvaluator.Scope.Questionnaire, none)
        val no = evaluator.evaluateBoolean(expression, GroveExpressionEvaluator.Scope.Questionnaire, answers("a" to yes(false)))

        // then
        assertThat(unanswered.getOrThrow()).isEqualTo(GroveExpressionEvaluator.Outcome.Empty)
        assertThat(no.getOrThrow()).isEqualTo(GroveExpressionEvaluator.Outcome.False)
    }

    @Test
    fun `a rule about answers holds when it holds for every answer`() {
        // given
        val options = listOf(1, 3, 4).map { QuestionnaireItemAnswerOptionFixtures.create(value = IntegerFixtures.create(value = it)) }
        val (evaluator, model) = evaluator(
            QuestionnaireItemFixtures.create(linkId = "a", type = QuestionnaireItemType.Choice, repeats = true, answerOptions = options),
        )
        val ids = (requireNotNull(model.task("a")).kind as GroveTaskKind.Choice).options.map { it.id }
        val scope = GroveExpressionScopeFixtures.createAnswer(taskId = "a")

        // when
        val oneSmall = evaluator.evaluateBoolean("\$this > 2", scope, picked(ids[0], ids[1]))
        val allLarge = evaluator.evaluateBoolean("\$this > 2", scope, picked(ids[1], ids[2]))

        // then
        assertThat(oneSmall.getOrThrow()).isEqualTo(GroveExpressionEvaluator.Outcome.False)
        assertThat(allLarge.getOrThrow()).isEqualTo(GroveExpressionEvaluator.Outcome.True)
    }

    @Test
    fun `questionnaire variables are seen everywhere, item variables only within their item`() {
        // given
        val resource = QuestionnaireFixtures.create(
            extensions = listOf(variable("answered", "%resource.item.count()")),
            items = listOf(
                QuestionnaireItemFixtures.create(
                    linkId = "group",
                    type = QuestionnaireItemType.Group,
                    extensions = listOf(variable("groupId", "%qitem.linkId")),
                    items = listOf(QuestionnaireItemFixtures.create(linkId = "inside")),
                ),
                QuestionnaireItemFixtures.create(linkId = "outside"),
            ),
        )
        val (evaluator, _) = evaluator(resource)

        // when
        val inside = evaluator.evaluateBoolean(
            "%groupId = 'group' and %answered = 1",
            GroveExpressionScopeFixtures.createItem(taskId = "inside"),
            answers("outside" to yes()),
        )
        val outside = evaluator.evaluateBoolean("%groupId = 'group'", GroveExpressionScopeFixtures.createItem(taskId = "outside"), none)

        // then
        assertThat(inside.getOrThrow()).isEqualTo(GroveExpressionEvaluator.Outcome.True)
        assertThat(outside.isFailure).isTrue()
    }

    @Test
    fun `a malformed expression, an unknown constant or several values fail`() {
        // given
        val (evaluator, _) = evaluator(QuestionnaireItemFixtures.create(linkId = "a"))
        val scope = GroveExpressionEvaluator.Scope.Questionnaire

        // when
        val malformed = evaluator.evaluateBoolean("1 +", scope, none)
        val unknown = evaluator.evaluateBoolean("%unknown", scope, none)
        val several = evaluator.evaluateBoolean("true | false", scope, none)

        // then
        assertThat(listOf(malformed, unknown, several).map { it.isFailure }).containsExactly(true, true, true)
    }

    @Test
    fun `values are read as the answer of the task's kind`() {
        // given
        val (evaluator, model) = evaluator(
            QuestionnaireItemFixtures.create(linkId = "yesNo"),
            QuestionnaireItemFixtures.create(linkId = "number", type = QuestionnaireItemType.Decimal),
            QuestionnaireItemFixtures.create(linkId = "text", type = QuestionnaireItemType.String),
            QuestionnaireItemFixtures.create(linkId = "date", type = QuestionnaireItemType.Date),
            QuestionnaireItemFixtures.create(linkId = "time", type = QuestionnaireItemType.Time),
        )

        // when
        val values = listOf("yesNo" to "true", "number" to "2.5", "text" to "'Tea'", "date" to "@2026-01-01", "time" to "@T09:30:00")
            .map { (taskId, expression) -> evaluator.evaluateValue(expression, requireNotNull(model.task(taskId)), none).getOrThrow() }

        // then
        assertThat(values).containsExactly(
            GroveAnswerValueFixtures.createYesNo(value = true),
            GroveAnswerValueFixtures.createNumber(value = 2.5),
            GroveAnswerValueFixtures.createText(text = "Tea"),
            GroveAnswerValueFixtures.createTemporal(GroveTemporalValueFixtures.createDate(LocalDate.of(2026, 1, 1))),
            GroveAnswerValueFixtures.createTemporal(GroveTemporalValueFixtures.createTime(LocalTime.of(9, 30))),
        ).inOrder()
    }

    @Test
    fun `a choice is read from codings and codes, an empty result clears and a mismatch fails`() {
        // given
        val options = listOf("a", "b").map { code ->
            QuestionnaireItemAnswerOptionFixtures.create(CodingFixtures.create(system = "urn:s", code = code))
        }
        val (evaluator, model) = evaluator(
            QuestionnaireItemFixtures.create(linkId = "choice", type = QuestionnaireItemType.Choice, answerOptions = options),
            QuestionnaireItemFixtures.create(linkId = "yesNo"),
        )
        val choice = requireNotNull(model.task("choice"))

        // when
        val byCoding = evaluator.evaluateValue("%qitem.answerOption.value.where(code = 'b')", choice, none)
        val byCode = evaluator.evaluateValue("'a'", choice, none)
        val empty = evaluator.evaluateValue("{}", choice, none)
        val mismatch = evaluator.evaluateValue("'Tea'", requireNotNull(model.task("yesNo")), none)

        // then
        assertThat(byCoding.getOrThrow()).isEqualTo(GroveAnswerValueFixtures.createChoice(selected = setOf("urn:s|b")))
        assertThat(byCode.getOrThrow()).isEqualTo(GroveAnswerValueFixtures.createChoice(selected = setOf("urn:s|a")))
        assertThat(empty.getOrThrow()).isNull()
        assertThat(mismatch.isFailure).isTrue()
    }

    @Test
    fun `an initial value expression reads the questionnaire but has no response`() {
        // given
        val (evaluator, model) = evaluator(QuestionnaireItemFixtures.create(linkId = "text", type = QuestionnaireItemType.String))
        val task = requireNotNull(model.task("text"))

        // when
        val fromQuestionnaire = evaluator.evaluateInitialValue("%questionnaire.version", task)
        val fromResponse = evaluator.evaluateInitialValue("%resource.item.count().toString()", task)

        // then
        assertThat(fromQuestionnaire.getOrThrow()).isEqualTo(GroveAnswerValueFixtures.createText(text = "1.0.0"))
        assertThat(fromResponse.isFailure).isTrue()
    }

    private fun evaluator(vararg items: Questionnaire.Item): Pair<GroveExpressionEvaluator, GroveQuestionnaire> =
        evaluator(QuestionnaireFixtures.create(items = items.toList()))

    private fun evaluator(resource: Questionnaire): Pair<GroveExpressionEvaluator, GroveQuestionnaire> {
        val model = FhirMapperFixtures.createQuestionnaireMapper().map(resource).getOrThrow()
        return factory.create(resource, model).getOrThrow() to model
    }

    private fun variable(
        name: String,
        expression: String,
    ) = ExtensionFixtures.create(url = FhirUrls.VARIABLE, value = ExpressionFixtures.create(expression = expression, name = name))

    private fun picked(vararg optionIds: String): GroveQuestionnaireAnswers =
        answers("a" to GroveAnswerValueFixtures.createChoice(selected = optionIds.toSet()))

    private fun yes(value: Boolean = true): GroveAnswerValue = GroveAnswerValueFixtures.createYesNo(value = value)

    private fun answers(vararg values: Pair<String, GroveAnswerValue>): GroveQuestionnaireAnswers =
        GroveQuestionnaireAnswersFixtures.create(values = values.toMap())
}
