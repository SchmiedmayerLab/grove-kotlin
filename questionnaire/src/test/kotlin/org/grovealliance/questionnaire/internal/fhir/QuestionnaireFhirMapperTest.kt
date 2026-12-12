//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.fhir

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import dev.ohs.fhir.model.r4.Element
import dev.ohs.fhir.model.r4.Extension
import dev.ohs.fhir.model.r4.Questionnaire
import dev.ohs.fhir.model.r4.terminologies.EnableWhenBehavior
import dev.ohs.fhir.model.r4.terminologies.PublicationStatus
import dev.ohs.fhir.model.r4.terminologies.QuestionnaireItemOperator
import dev.ohs.fhir.model.r4.terminologies.QuestionnaireItemType
import org.grovealliance.questionnaire.fixtures.CodeFixtures
import org.grovealliance.questionnaire.fixtures.CodeableConceptFixtures
import org.grovealliance.questionnaire.fixtures.CodingFixtures
import org.grovealliance.questionnaire.fixtures.DecimalFixtures
import org.grovealliance.questionnaire.fixtures.ExpressionFixtures
import org.grovealliance.questionnaire.fixtures.ExtensionFixtures
import org.grovealliance.questionnaire.fixtures.FhirBooleanFixtures
import org.grovealliance.questionnaire.fixtures.FhirStringFixtures
import org.grovealliance.questionnaire.fixtures.IdFixtures
import org.grovealliance.questionnaire.fixtures.IntegerFixtures
import org.grovealliance.questionnaire.fixtures.MarkdownFixtures
import org.grovealliance.questionnaire.fixtures.PeriodFixtures
import org.grovealliance.questionnaire.fixtures.QuestionnaireFixtures
import org.grovealliance.questionnaire.fixtures.QuestionnaireItemAnswerOptionFixtures
import org.grovealliance.questionnaire.fixtures.QuestionnaireItemEnableWhenFixtures
import org.grovealliance.questionnaire.fixtures.QuestionnaireItemFixtures
import org.grovealliance.questionnaire.fixtures.QuestionnaireItemInitialFixtures
import org.grovealliance.questionnaire.fixtures.UriFixtures
import org.grovealliance.questionnaire.internal.model.GroveAnswerValueFixtures
import org.grovealliance.questionnaire.internal.model.GroveEnableCondition
import org.grovealliance.questionnaire.internal.model.GroveEnableConditionFixtures
import org.grovealliance.questionnaire.internal.model.GroveEnableConditionValueFixtures
import org.grovealliance.questionnaire.internal.model.GroveLocalizedTextFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaire
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireTask
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireTaskCodeFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireTaskConstraintFixtures
import org.grovealliance.questionnaire.internal.model.GroveTaskKindFixtures
import org.junit.Test

class QuestionnaireFhirMapperTest {
    private val mapper = FhirMapperFixtures.createQuestionnaireMapper()
    private val yesNo = QuestionnaireItemFixtures.create(linkId = "q", text = "Smoker?")

    @Test
    fun `top-level groups are sections and runs of loose items get synthesized ones`() {
        // given
        val items = listOf(
            display(linkId = "intro", text = "Welcome"),
            QuestionnaireItemFixtures.create(linkId = "g", type = QuestionnaireItemType.Group, text = "Habits", items = listOf(yesNo)),
            display(linkId = "outro", text = "Thanks"),
            display(linkId = "more", text = "Bye"),
        )

        // when
        val model = map(items).getOrThrow()

        // then
        assertThat(model.sections.map { it.id }).containsExactly("___0", "g", "___1").inOrder()
        assertThat(model.sections.map { it.fhirGroupId }).containsExactly(null, "g", null).inOrder()
        assertThat(model.sections[1].title).isEqualTo(GroveLocalizedTextFixtures.create(base = "Habits"))
        assertThat(model.sections[2].tasks.map { it.id }).containsExactly("outro", "more").inOrder()
        assertThat(model.task("intro")?.kind)
            .isEqualTo(GroveTaskKindFixtures.createInstructional(text = GroveLocalizedTextFixtures.create(base = "Welcome")))
        assertThat(model.task("intro")?.title).isEqualTo(GroveLocalizedTextFixtures.create())
    }

    @Test
    fun `reads the questionnaire metadata`() {
        // given
        val questionnaire = QuestionnaireFixtures.create(
            version = "0.2.0",
            language = "en-US",
            title = "Heart Risk",
            purpose = "Your risk",
            extensions = listOf(extension(FhirUrls.ENTRY_MODE, CodeFixtures.create(value = "sequential"))),
            items = listOf(yesNo),
        )

        // when
        val metadata = mapper.map(questionnaire).getOrThrow().metadata

        // then
        assertThat(metadata.id).isEqualTo("https://example.org/questionnaire")
        assertThat(metadata.version).isEqualTo("0.2.0")
        assertThat(metadata.language).isEqualTo("en-US")
        assertThat(metadata.title).isEqualTo(GroveLocalizedTextFixtures.create(base = "Heart Risk"))
        assertThat(metadata.purpose).isEqualTo(GroveLocalizedTextFixtures.create(base = "Your risk"))
        assertThat(metadata.entryMode).isEqualTo(GroveQuestionnaire.EntryMode.Sequential)
        assertThat(metadata.administrationWarnings).isEmpty()
    }

    @Test
    fun `warns about drafts and questionnaires past their effective period`() {
        // given
        val questionnaire = QuestionnaireFixtures.create(
            status = PublicationStatus.Draft,
            effectivePeriod = PeriodFixtures.create(end = "2025-12-31"),
            items = listOf(yesNo),
        )

        // when
        val draft = mapper.map(questionnaire).getOrThrow()

        // then
        assertThat(draft.metadata.lifecycle).isEqualTo(GroveQuestionnaire.Lifecycle.Draft)
        assertThat(draft.metadata.administrationWarnings).hasSize(2)
    }

    @Test
    fun `nested groups are flattened and kept in the group path with their own condition`() {
        // given
        val inner = QuestionnaireItemFixtures.create(
            linkId = "inner",
            type = QuestionnaireItemType.Group,
            text = "Inner",
            enableWhen = listOf(
                QuestionnaireItemEnableWhenFixtures.create(
                    question = "y",
                    operator = QuestionnaireItemOperator.EqualTo,
                    answer = FhirBooleanFixtures.create(value = true),
                ),
            ),
            items = listOf(yesNo),
        )
        val page = QuestionnaireItemFixtures.create(
            linkId = "page",
            type = QuestionnaireItemType.Group,
            enableWhen = listOf(QuestionnaireItemEnableWhenFixtures.create(question = "x")),
            items = listOf(inner),
        )

        // when
        val task = map(listOf(page)).getOrThrow().task("q")

        // then
        assertThat(task?.enabledCondition).isEqualTo(GroveEnableConditionFixtures.createHasAnswer(taskId = "x"))
        val group = task?.groupPath?.single()
        assertThat(group?.id).isEqualTo("inner")
        assertThat(group?.title).isEqualTo(GroveLocalizedTextFixtures.create(base = "Inner"))
        assertThat(group?.condition).isEqualTo(
            GroveEnableConditionFixtures.createComparison(
                taskId = "y",
                operator = GroveEnableCondition.Operator.Equal,
                value = GroveEnableConditionValueFixtures.createYesNo(value = true),
            ),
        )
    }

    @Test
    fun `enableWhen becomes conditions joined by its behaviour`() {
        // given
        val item = QuestionnaireItemFixtures.create(
            linkId = "q",
            enableBehavior = EnableWhenBehavior.Any,
            enableWhen = listOf(
                QuestionnaireItemEnableWhenFixtures.create(
                    question = "a",
                    operator = QuestionnaireItemOperator.NotEqualTo,
                    answer = CodingFixtures.create(system = "urn:s", code = "no"),
                ),
                QuestionnaireItemEnableWhenFixtures.create(
                    question = "b",
                    operator = QuestionnaireItemOperator.EqualTo,
                    answer = CodingFixtures.create(system = null, code = "yes"),
                ),
                QuestionnaireItemEnableWhenFixtures.create(question = "c", answer = FhirBooleanFixtures.create(value = false)),
                QuestionnaireItemEnableWhenFixtures.create(
                    question = "d",
                    operator = QuestionnaireItemOperator.GreaterThanOrEqualTo,
                    answer = IntegerFixtures.create(value = 3),
                ),
            ),
        )

        // when
        val condition = map(listOf(item)).getOrThrow().task("q")?.enabledCondition

        // then
        assertThat(condition).isEqualTo(
            GroveEnableConditionFixtures.createAny(
                conditions = setOf(
                    GroveEnableConditionFixtures.createComparison(
                        taskId = "a",
                        operator = GroveEnableCondition.Operator.NotEqual,
                        value = GroveEnableConditionValueFixtures.createOption(id = "urn:s|no"),
                    ),
                    GroveEnableConditionFixtures.createComparison(
                        taskId = "b",
                        operator = GroveEnableCondition.Operator.Equal,
                        value = GroveEnableConditionValueFixtures.createOption(id = "yes"),
                    ),
                    GroveEnableConditionFixtures.createNot(condition = GroveEnableConditionFixtures.createHasAnswer(taskId = "c")),
                    GroveEnableConditionFixtures.createComparison(
                        taskId = "d",
                        operator = GroveEnableCondition.Operator.GreaterThanOrEqual,
                        value = GroveEnableConditionValueFixtures.createInteger(value = 3),
                    ),
                ),
            ),
        )
    }

    @Test
    fun `enableWhenExpression replaces enableWhen`() {
        // given
        val item = QuestionnaireItemFixtures.create(
            linkId = "q",
            extensions = listOf(extension(FhirUrls.ENABLE_WHEN_EXPRESSION, ExpressionFixtures.create(expression = "%age > 18"))),
        )

        // when
        val condition = map(listOf(item)).getOrThrow().task("q")?.enabledCondition

        // then
        assertThat(condition).isEqualTo(GroveEnableConditionFixtures.createExpression(expression = "%age > 18"))
    }

    @Test
    fun `items under a question follow it once it is answered and help items become its footer`() {
        // given
        val help = display(linkId = "help", text = "Any tobacco.", extensions = listOf(itemControl(code = "help")))
        val child = QuestionnaireItemFixtures.create(linkId = "child", type = QuestionnaireItemType.Integer, text = "How many a day?")
        val parent = QuestionnaireItemFixtures.create(linkId = "parent", text = "Smoker?", items = listOf(help, child))

        // when
        val model = map(listOf(parent)).getOrThrow()

        // then
        assertThat(model.tasks.map { it.id }).containsExactly("parent", "child").inOrder()
        assertThat(model.task("parent")?.footer).isEqualTo(GroveLocalizedTextFixtures.create(base = "Any tobacco."))
        val task = model.task("child")
        assertThat(task?.parentTaskId).isEqualTo("parent")
        assertThat(task?.enabledCondition).isEqualTo(GroveEnableConditionFixtures.createHasAnswer(taskId = "parent"))
    }

    @Test
    fun `reads task flags, codes, markdown and the support link`() {
        // given
        val item = QuestionnaireItemFixtures.create(
            linkId = "q",
            text = "Smoker?",
            textExtensions = listOf(extension(FhirUrls.RENDERING_MARKDOWN, MarkdownFixtures.create(value = "**Smoker?**"))),
            prefix = "1.",
            codes = listOf(CodingFixtures.create(system = "http://loinc.org", code = "72166-2")),
            required = true,
            readOnly = true,
            extensions = listOf(
                extension(FhirUrls.HIDDEN, FhirBooleanFixtures.create(value = true)),
                extension(FhirUrls.SUPPORT_LINK, UriFixtures.create(value = "https://example.org/help")),
            ),
        )

        // when
        val task = map(listOf(item)).getOrThrow().task("q")

        // then
        assertThat(task?.isOptional).isFalse()
        assertThat(task?.isReadOnly).isTrue()
        assertThat(task?.isHidden).isTrue()
        assertThat(task?.prefix).isEqualTo(GroveLocalizedTextFixtures.create(base = "1."))
        assertThat(task?.markdownText).isEqualTo(GroveLocalizedTextFixtures.create(base = "**Smoker?**"))
        assertThat(task?.codes).containsExactly(GroveQuestionnaireTaskCodeFixtures.create(system = "http://loinc.org", code = "72166-2"))
        assertThat(task?.footer).isEqualTo(GroveLocalizedTextFixtures.create(base = "[More Information](https://example.org/help)"))
    }

    @Test
    fun `reads translations of texts`() {
        // given
        val translation = ExtensionFixtures.create(
            url = FhirUrls.TRANSLATION,
            value = null,
            extensions = listOf(
                extension("lang", CodeFixtures.create(value = "es")),
                extension("content", FhirStringFixtures.create(value = "¿Fuma?")),
            ),
        )
        val item = QuestionnaireItemFixtures.create(linkId = "q", text = "Smoker?", textExtensions = listOf(translation))

        // when
        val title = map(listOf(item)).getOrThrow().task("q")?.title

        // then
        assertThat(title?.resolved("es")).isEqualTo("¿Fuma?")
        assertThat(title?.resolved("de")).isEqualTo("Smoker?")
    }

    @Test
    fun `seeds initial values and initially selected options`() {
        // given
        val decimal = QuestionnaireItemFixtures.create(
            linkId = "n",
            type = QuestionnaireItemType.Decimal,
            initial = listOf(QuestionnaireItemInitialFixtures.create(value = DecimalFixtures.create(value = 1.5))),
        )
        val choice = QuestionnaireItemFixtures.create(
            linkId = "c",
            type = QuestionnaireItemType.Choice,
            answerOptions = listOf(
                QuestionnaireItemAnswerOptionFixtures.create(value = CodingFixtures.create(system = "urn:s", code = "a")),
                QuestionnaireItemAnswerOptionFixtures.create(
                    value = CodingFixtures.create(system = "urn:s", code = "b"),
                    initialSelected = true,
                ),
            ),
        )

        // when
        val model = map(listOf(decimal, choice)).getOrThrow()

        // then
        assertThat(model.task("n")?.initialValue).isEqualTo(GroveAnswerValueFixtures.createNumber(value = 1.5))
        assertThat(model.task("c")?.initialValue).isEqualTo(GroveAnswerValueFixtures.createChoice(selected = setOf("urn:s|b")))
    }

    @Test
    fun `reads target constraints and calculated expressions`() {
        // given
        val constraint = ExtensionFixtures.create(
            url = FhirUrls.TARGET_CONSTRAINT,
            value = null,
            extensions = listOf(
                extension("key", IdFixtures.create(value = "bp")),
                extension("severity", CodeFixtures.create(value = "error")),
                extension("human", FhirStringFixtures.create(value = "Too low")),
                extension("expression", ExpressionFixtures.create(expression = "answer.value > 10")),
            ),
        )
        val item = QuestionnaireItemFixtures.create(
            linkId = "q",
            type = QuestionnaireItemType.Integer,
            extensions = listOf(constraint, extension(FhirUrls.CALCULATED_EXPRESSION, ExpressionFixtures.create(expression = "1 + 1"))),
        )

        // when
        val task = map(listOf(item)).getOrThrow().task("q")

        // then
        assertThat(task?.constraints).containsExactly(
            GroveQuestionnaireTaskConstraintFixtures.create(
                expression = "answer.value > 10",
                message = GroveLocalizedTextFixtures.create(base = "Too low"),
                severity = GroveQuestionnaireTask.Constraint.Severity.Error,
                key = "bp",
            ),
        )
        assertThat(task?.calculatedExpression).isEqualTo("1 + 1")
    }

    @Test
    fun `fails for what it cannot show instead of throwing`() {
        // given
        val cases = mapOf(
            "empty" to QuestionnaireFixtures.create(items = emptyList()),
            "duplicate" to QuestionnaireFixtures.create(items = listOf(yesNo, yesNo.copy())),
            "both conditions" to QuestionnaireFixtures.create(
                items = listOf(
                    QuestionnaireItemFixtures.create(
                        linkId = "q",
                        enableWhen = listOf(QuestionnaireItemEnableWhenFixtures.create(question = "a")),
                        extensions = listOf(extension(FhirUrls.ENABLE_WHEN_EXPRESSION, ExpressionFixtures.create())),
                    ),
                ),
            ),
            "unsupported language" to QuestionnaireFixtures.create(
                items = listOf(
                    QuestionnaireItemFixtures.create(
                        linkId = "q",
                        extensions = listOf(
                            extension(FhirUrls.CALCULATED_EXPRESSION, ExpressionFixtures.create(expression = "1", language = "text/cql")),
                        ),
                    ),
                ),
            ),
            "retired" to QuestionnaireFixtures.create(status = PublicationStatus.Retired, items = listOf(yesNo)),
            "empty group" to QuestionnaireFixtures.create(
                items = listOf(QuestionnaireItemFixtures.create(linkId = "g", type = QuestionnaireItemType.Group)),
            ),
        )

        // when
        val results = cases.mapValues { (_, questionnaire) -> mapper.map(questionnaire) }

        // then
        results.forEach { (case, result) ->
            assertWithMessage(case).that(result.exceptionOrNull()).isInstanceOf(FhirMappingError::class.java)
        }
    }

    private fun map(items: List<Questionnaire.Item>): Result<GroveQuestionnaire> =
        mapper.map(QuestionnaireFixtures.create(items = items))

    private fun display(
        linkId: String,
        text: String,
        extensions: List<Extension> = emptyList(),
    ): Questionnaire.Item = QuestionnaireItemFixtures.create(
        linkId = linkId,
        type = QuestionnaireItemType.Display,
        text = text,
        extensions = extensions,
    )

    private fun extension(
        url: String,
        value: Element,
    ): Extension = ExtensionFixtures.create(url = url, value = value)

    private fun itemControl(code: String): Extension = extension(
        FhirUrls.ITEM_CONTROL,
        CodeableConceptFixtures.create(codings = listOf(CodingFixtures.create(system = null, code = code))),
    )
}
