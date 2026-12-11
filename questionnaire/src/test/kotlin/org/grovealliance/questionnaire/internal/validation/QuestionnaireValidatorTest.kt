//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.validation

import com.google.common.truth.Truth.assertThat
import dev.ohs.fhir.model.r4.Quantity
import dev.ohs.fhir.model.r4.QuestionnaireResponse
import dev.ohs.fhir.model.r4.terminologies.PublicationStatus
import dev.ohs.fhir.model.r4.terminologies.QuestionnaireItemOperator
import dev.ohs.fhir.model.r4.terminologies.QuestionnaireItemType
import org.grovealliance.questionnaire.FakeQuestionKind
import org.grovealliance.questionnaire.QuestionnaireIssue
import org.grovealliance.questionnaire.QuestionnaireValidator
import org.grovealliance.questionnaire.fixtures.ExpressionFixtures
import org.grovealliance.questionnaire.fixtures.ExtensionFixtures
import org.grovealliance.questionnaire.fixtures.FhirBooleanFixtures
import org.grovealliance.questionnaire.fixtures.QuantityFixtures
import org.grovealliance.questionnaire.fixtures.QuestionnaireFixtures
import org.grovealliance.questionnaire.fixtures.QuestionnaireItemEnableWhenFixtures
import org.grovealliance.questionnaire.fixtures.QuestionnaireItemFixtures
import org.grovealliance.questionnaire.fixtures.QuestionnaireResponseFixtures
import org.grovealliance.questionnaire.fixtures.QuestionnaireResponseItemFixtures
import org.grovealliance.questionnaire.internal.fhir.FhirMapperFixtures
import org.grovealliance.questionnaire.internal.fhir.FhirNodeMapper
import org.grovealliance.questionnaire.internal.fhir.FhirResponseAnswerMapper
import org.grovealliance.questionnaire.internal.fhir.FhirUrls
import org.grovealliance.questionnaire.internal.fhir.QuestionnaireExamples
import org.grovealliance.questionnaire.internal.model.GroveAnswerComparator
import org.grovealliance.questionnaire.internal.model.GroveAnswerValidator
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireEvaluatorImpl
import org.junit.Test
import dev.ohs.fhir.model.r4.String as FhirString

class QuestionnaireValidatorTest {
    private val validator = QuestionnaireValidatorImpl(
        mapper = FhirMapperFixtures.createQuestionnaireMapper(),
        expressionEvaluators = FhirMapperFixtures.createExpressionEvaluatorFactory(),
        evaluator = GroveQuestionnaireEvaluatorImpl(comparator = GroveAnswerComparator(), validator = GroveAnswerValidator()),
        answers = FhirResponseAnswerMapper(nodes = FhirNodeMapper(), results = FhirMapperFixtures.createResultMapper()),
    )
    private val expressions = QuestionnaireExamples.example("expressions+en-US")
    private val questionKind = FakeQuestionKind()
    private val withQuestionKind = QuestionnaireValidator.create(questionKind)

    @Test
    fun `the example questionnaires have no issues, also with a standalone validator`() {
        // given
        val standalone = QuestionnaireValidator.create()

        // when
        val validations = QuestionnaireExamples.exampleFiles.map { file ->
            listOf(validator, standalone).map { it.validate(QuestionnaireExamples.example(file)) }
        }.flatten()

        // then
        assertThat(validations.flatMap { it.issues }).isEmpty()
        assertThat(validations.all { it.isValid }).isTrue()
    }

    @Test
    fun `an unsupported item stops the validation`() {
        // given
        val questionnaire = QuestionnaireFixtures.create(
            items = listOf(QuestionnaireItemFixtures.create(linkId = "pick", type = QuestionnaireItemType.Reference)),
        )

        // when
        val validation = validator.validate(questionnaire)

        // then
        assertThat(validation.isValid).isFalse()
        assertThat(validation.issues.map { it.severity to it.kind }).containsExactly(
            QuestionnaireIssue.Severity.ERROR to QuestionnaireIssue.Kind.UNSUPPORTED,
        )
    }

    @Test
    fun `a failing expression is reported for its item`() {
        // given
        val questionnaire = QuestionnaireFixtures.create(
            items = listOf(
                QuestionnaireItemFixtures.create(linkId = "first"),
                QuestionnaireItemFixtures.create(
                    linkId = "calculated",
                    readOnly = true,
                    extensions = listOf(
                        ExtensionFixtures.create(
                            url = FhirUrls.CALCULATED_EXPRESSION,
                            value = ExpressionFixtures.create(expression = "%resource.item.unknownFunction()"),
                        ),
                    ),
                ),
            ),
        )

        // when
        val validation = validator.validate(questionnaire)

        // then
        assertThat(validation.isValid).isFalse()
        assertThat(validation.issues.map { it.kind }).containsExactly(QuestionnaireIssue.Kind.EXPRESSION)
    }

    @Test
    fun `a questionnaire with nothing to show is invalid`() {
        // given
        val questionnaire = QuestionnaireFixtures.create(
            items = listOf(
                QuestionnaireItemFixtures.create(
                    extensions = listOf(ExtensionFixtures.create(url = FhirUrls.HIDDEN, value = FhirBooleanFixtures.create())),
                ),
            ),
        )

        // when
        val validation = validator.validate(questionnaire)

        // then
        assertThat(validation.issues.map { it.kind }).containsExactly(QuestionnaireIssue.Kind.NOTHING_TO_SHOW)
    }

    @Test
    fun `a questionnaire without a semantic version can be shown, but no response to it can be written`() {
        // when
        val validation = validator.validate(QuestionnaireFixtures.create(version = "first"))

        // then
        assertThat(validation.isValid).isFalse()
        assertThat(validation.issues.single().kind).isEqualTo(QuestionnaireIssue.Kind.RESPONSE)
        assertThat(validation.issues.single().message).contains("semantic version")
    }

    @Test
    fun `a draft is valid with a warning`() {
        // when
        val validation = validator.validate(QuestionnaireFixtures.create(status = PublicationStatus.Draft))

        // then
        assertThat(validation.isValid).isTrue()
        assertThat(validation.issues).containsExactly(
            QuestionnaireIssue(
                severity = QuestionnaireIssue.Severity.WARNING,
                kind = QuestionnaireIssue.Kind.ADMINISTRATION,
                linkId = null,
                message = "The questionnaire is a draft.",
            ),
        )
    }

    @Test
    fun `the answers of a response are evaluated, and its calculated values are in the response written`() {
        // given
        val response = weekResponse(
            miles = 10.0,
            shortestSleep = hours(value = 5.0),
            longestSleep = hours(value = 9.0),
        )

        // when
        val validation = validator.validate(expressions, response)

        // then
        assertThat(validation.issues).isEmpty()
        val kilometers = validation.response?.let { answerOf(it.item, linkId = "distance-km") } as Quantity
        assertThat(kilometers.value?.value.toString().toDouble()).isWithin(1e-6).of(16.09344)
    }

    @Test
    fun `an answer the questionnaire doesn't accept is reported for its item`() {
        // given
        val response = weekResponse(miles = 10.0, shortestSleep = hours(value = 5.0), longestSleep = null)

        // when
        val validation = validator.validate(expressions, response)

        // then
        assertThat(validation.isValid).isFalse()
        assertThat(validation.issues).containsExactly(
            QuestionnaireIssue(
                severity = QuestionnaireIssue.Severity.ERROR,
                kind = QuestionnaireIssue.Kind.ANSWER,
                linkId = "shortest-sleep",
                message = "Enter both the shortest and the longest night, or leave both blank.",
            ),
        )
    }

    @Test
    fun `a shown required question without an answer is reported`() {
        // given
        val questionnaire = QuestionnaireFixtures.create(
            items = listOf(QuestionnaireItemFixtures.create(linkId = "consent", required = true)),
        )

        // when
        val validation = validator.validate(questionnaire, QuestionnaireResponseFixtures.create())

        // then
        assertThat(validation.issues.map { it.kind to it.linkId }).containsExactly(QuestionnaireIssue.Kind.ANSWER to "consent")
        assertThat(validation.response).isNotNull()
    }

    @Test
    fun `an answer to an item the questionnaire doesn't ask stops the validation`() {
        // given
        val response = QuestionnaireResponseFixtures.create(
            items = listOf(QuestionnaireResponseItemFixtures.create(linkId = "unknown", answers = listOf(FhirBooleanFixtures.create()))),
        )

        // when
        val validation = validator.validate(QuestionnaireFixtures.create(), response)

        // then
        assertThat(validation.issues.map { it.kind to it.linkId }).containsExactly(QuestionnaireIssue.Kind.ANSWER to null)
        assertThat(validation.response).isNull()
    }

    @Test
    fun `an answer to a question that isn't shown is reported`() {
        // given
        val questionnaire = QuestionnaireFixtures.create(
            items = listOf(
                QuestionnaireItemFixtures.create(linkId = "smoker"),
                QuestionnaireItemFixtures.create(
                    linkId = "quit",
                    enableWhen = listOf(
                        QuestionnaireItemEnableWhenFixtures.create(
                            question = "smoker",
                            operator = QuestionnaireItemOperator.EqualTo,
                            answer = FhirBooleanFixtures.create(value = true),
                        ),
                    ),
                ),
            ),
        )
        val response = QuestionnaireResponseFixtures.create(
            items = listOf(
                QuestionnaireResponseItemFixtures.create(linkId = "smoker", answers = listOf(FhirBooleanFixtures.create(value = false))),
                QuestionnaireResponseItemFixtures.create(linkId = "quit", answers = listOf(FhirBooleanFixtures.create(value = true))),
            ),
        )

        // when
        val validation = validator.validate(questionnaire, response)

        // then
        assertThat(validation.issues).containsExactly(
            QuestionnaireIssue(
                severity = QuestionnaireIssue.Severity.ERROR,
                kind = QuestionnaireIssue.Kind.ANSWER,
                linkId = "quit",
                message = "Answered but not shown",
            ),
        )
    }

    @Test
    fun `item text other than the questionnaire's is reported, and text left out is not`() {
        // given
        val questionnaire = QuestionnaireFixtures.create(
            items = listOf(
                QuestionnaireItemFixtures.create(linkId = "smoker", text = "Do you smoke?"),
                QuestionnaireItemFixtures.create(linkId = "drinker", text = "Do you drink?"),
                QuestionnaireItemFixtures.create(linkId = "runner", text = "Do you run?"),
            ),
        )
        val response = QuestionnaireResponseFixtures.create(
            items = listOf(
                QuestionnaireResponseItemFixtures.create(linkId = "smoker").copy(text = FhirString(value = "Do you smoke?")),
                QuestionnaireResponseItemFixtures.create(linkId = "drinker").copy(text = FhirString(value = "¿Bebe usted?")),
                QuestionnaireResponseItemFixtures.create(linkId = "runner"),
            ),
        )

        // when
        val validation = validator.validate(questionnaire, response)

        // then
        assertThat(validation.issues.map { it.kind to it.linkId }).containsExactly(QuestionnaireIssue.Kind.ANSWER to "drinker")
    }

    @Test
    fun `an item an app-defined kind claims is answered in the kind's terms, and the others as before`() {
        // given
        questionKind.setClaimed(linkId = "height")
        val questionnaire = lengthQuestionnaire()
        val response = QuestionnaireResponseFixtures.create(
            items = listOf(
                lengthAnswer(inches = 64.0),
                QuestionnaireResponseItemFixtures.create(linkId = "smoker", answers = listOf(FhirBooleanFixtures.create(value = false))),
            ),
        )

        // when
        val validation = withQuestionKind.validate(questionnaire, response)

        // then
        assertThat(validation.issues).isEmpty()
        assertThat(validation.response?.let { answerOf(it.item, linkId = "height") }).isEqualTo(
            QuantityFixtures.create(value = 64.0, system = FakeQuestionKind.UCUM, code = FakeQuestionKind.INCHES),
        )
        assertThat(validation.response?.let { answerOf(it.item, linkId = "smoker") }).isEqualTo(FhirBooleanFixtures.create(value = false))
    }

    @Test
    fun `an answer an app-defined kind doesn't accept is reported for its item`() {
        // given
        questionKind.setClaimed(linkId = "height")
        val response = QuestionnaireResponseFixtures.create(items = listOf(lengthAnswer(inches = 0.0)))

        // when
        val validation = withQuestionKind.validate(lengthQuestionnaire(), response)

        // then
        assertThat(validation.isValid).isFalse()
        assertThat(validation.issues.map { it.kind to it.linkId }).containsExactly(QuestionnaireIssue.Kind.ANSWER to "height")
    }

    @Test
    fun `answers an app-defined kind can't read stop the validation`() {
        // given
        questionKind.setClaimed(linkId = "height")
        val response = QuestionnaireResponseFixtures.create(items = listOf(lengthAnswer(inches = 64.0, code = "cm")))

        // when
        val validation = withQuestionKind.validate(lengthQuestionnaire(), response)

        // then
        assertThat(validation.isValid).isFalse()
        assertThat(validation.response).isNull()
    }

    @Test
    fun `an item whose settings an app-defined kind can't read stops the validation`() {
        // given
        questionKind.setBroken(linkId = "height")

        // when
        val validation = withQuestionKind.validate(lengthQuestionnaire())

        // then
        assertThat(validation.isValid).isFalse()
        assertThat(validation.issues.map { it.severity }).containsExactly(QuestionnaireIssue.Severity.ERROR)
    }

    @Test
    fun `a condition on an app-defined kind compares the FHIR answers the kind writes`() {
        // given
        questionKind.setClaimed(linkId = "height")
        val questionnaire = QuestionnaireFixtures.create(
            items = listOf(
                QuestionnaireItemFixtures.create(linkId = "height", type = QuestionnaireItemType.Quantity),
                QuestionnaireItemFixtures.create(
                    linkId = "tall",
                    enableWhen = listOf(
                        QuestionnaireItemEnableWhenFixtures.create(
                            question = "height",
                            operator = QuestionnaireItemOperator.GreaterThan,
                            answer = QuantityFixtures.create(value = 70.0, system = FakeQuestionKind.UCUM, code = FakeQuestionKind.INCHES),
                        ),
                    ),
                ),
            ),
        )
        val tallAnswer = QuestionnaireResponseItemFixtures.create(linkId = "tall", answers = listOf(FhirBooleanFixtures.create()))

        // when
        val short = withQuestionKind.validate(
            questionnaire,
            QuestionnaireResponseFixtures.create(items = listOf(lengthAnswer(inches = 64.0), tallAnswer)),
        )
        val tall = withQuestionKind.validate(
            questionnaire,
            QuestionnaireResponseFixtures.create(items = listOf(lengthAnswer(inches = 74.0), tallAnswer)),
        )

        // then
        assertThat(short.issues.map { it.linkId to it.message }).containsExactly("tall" to "Answered but not shown")
        assertThat(tall.issues).isEmpty()
    }

    private fun weekResponse(
        miles: Double,
        shortestSleep: Quantity?,
        longestSleep: Quantity?,
    ): QuestionnaireResponse = QuestionnaireResponseFixtures.create(
        items = listOf(
            QuestionnaireResponseItemFixtures.create(
                linkId = "week",
                items = listOf(
                    QuestionnaireResponseItemFixtures.create(
                        linkId = "distance-miles",
                        answers = listOf(
                            QuantityFixtures.create(
                                value = miles,
                                unit = "miles",
                                system = "http://unitsofmeasure.org",
                                code = "[mi_i]",
                            ),
                        ),
                    ),
                    QuestionnaireResponseItemFixtures.create(
                        linkId = "sleep-range",
                        items = listOf(
                            QuestionnaireResponseItemFixtures.create(linkId = "shortest-sleep", answers = listOfNotNull(shortestSleep)),
                            QuestionnaireResponseItemFixtures.create(linkId = "longest-sleep", answers = listOfNotNull(longestSleep)),
                        ),
                    ),
                ),
            ),
        ),
    )

    private fun hours(value: Double): Quantity = QuantityFixtures.create(
        value = value,
        unit = "hours",
        system = "http://unitsofmeasure.org",
        code = "h",
    )

    private fun lengthQuestionnaire() = QuestionnaireFixtures.create(
        items = listOf(
            QuestionnaireItemFixtures.create(linkId = "height", type = QuestionnaireItemType.Quantity),
            QuestionnaireItemFixtures.create(linkId = "smoker"),
        ),
    )

    private fun lengthAnswer(
        inches: Double,
        code: String = FakeQuestionKind.INCHES,
    ): QuestionnaireResponse.Item = QuestionnaireResponseItemFixtures.create(
        linkId = "height",
        answers = listOf(QuantityFixtures.create(value = inches, system = FakeQuestionKind.UCUM, code = code)),
    )

    private fun answerOf(
        items: List<QuestionnaireResponse.Item>,
        linkId: String,
    ): Any? = items.firstNotNullOfOrNull { item ->
        if (item.linkId.value == linkId) {
            item.answer.firstOrNull()?.value?.value
        } else {
            answerOf(item.item + item.answer.flatMap { it.item }, linkId)
        }
    }
}
