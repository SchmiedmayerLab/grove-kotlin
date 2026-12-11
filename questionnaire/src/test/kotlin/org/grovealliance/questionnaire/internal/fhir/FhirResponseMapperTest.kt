//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.fhir

import com.google.common.truth.Truth.assertThat
import dev.ohs.fhir.model.r4.QuestionnaireResponse
import dev.ohs.fhir.model.r4.terminologies.QuestionnaireResponseStatus
import org.grovealliance.questionnaire.internal.model.GroveAnswerValue
import org.grovealliance.questionnaire.internal.model.GroveAnswerValueFixtures
import org.grovealliance.questionnaire.internal.model.GroveLocalizedTextFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaire
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireAnswersFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireSectionFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireTask
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireTaskFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireTaskGroupFixtures
import org.grovealliance.questionnaire.internal.model.GroveTaskKind
import org.grovealliance.questionnaire.internal.model.GroveTaskKindFixtures
import org.junit.Test

class FhirResponseMapperTest {
    private val mapper = FhirMapperFixtures.createResponseMapper()
    private val yes = GroveAnswerValueFixtures.createYesNo(value = true)

    @Test
    fun `answers are wrapped in their page's group and their nested groups, in task order`() {
        // given
        val outer = GroveQuestionnaireTaskGroupFixtures.create(id = "outer", title = GroveLocalizedTextFixtures.create(base = "Outer"))
        val inner = GroveQuestionnaireTaskGroupFixtures.create(id = "inner")
        val section = GroveQuestionnaireSectionFixtures.create(
            id = "page",
            title = GroveLocalizedTextFixtures.create(base = "Page"),
            fhirGroupId = "page",
            tasks = listOf(
                task("a", groupPath = listOf(outer)),
                task("b", groupPath = listOf(outer, inner)),
                task("c"),
            ),
        )

        // when
        val response = mapper.mapDraft(questionnaireOf(section), answers("a" to yes, "b" to yes, "c" to yes))

        // then
        assertThat(response.status.value).isEqualTo(QuestionnaireResponseStatus.In_Progress)
        assertThat(response.item.map(::tree)).containsExactly("page[outer[a, inner[b]], c]")
        assertThat(response.item.single().text?.value).isEqualTo("Page")
        assertThat(response.item.single().item.first().text?.value).isEqualTo("Outer")
    }

    @Test
    fun `nested questions go beneath their parent's first answer, or beneath an unanswered parent`() {
        // given
        val questionnaire = questionnaireOf(
            GroveQuestionnaireSectionFixtures.create(
                tasks = listOf(
                    task("parent"),
                    task("child", parentTaskId = "parent"),
                    task("skipped"),
                    task("orphan", parentTaskId = "skipped"),
                ),
            ),
        )

        // when
        val response = mapper.mapDraft(questionnaire, answers("parent" to yes, "child" to yes, "orphan" to yes))

        // then
        val (parent, skipped) = response.item
        assertThat(parent.answer.single().item.map { it.linkId.value }).containsExactly("child")
        assertThat(skipped.answer).isEmpty()
        assertThat(skipped.item.map { it.linkId.value }).containsExactly("orphan")
    }

    @Test
    fun `unanswered tasks and pages leave no items`() {
        // given
        val questionnaire = questionnaireOf(
            GroveQuestionnaireSectionFixtures.create(id = "first", fhirGroupId = "first", tasks = listOf(task("a"))),
            GroveQuestionnaireSectionFixtures.create(id = "second", tasks = listOf(task("b"), task("c"))),
        )

        // when
        val response = mapper.mapDraft(questionnaire, answers("c" to yes))

        // then
        assertThat(response.item.map(::tree)).containsExactly("c")
    }

    @Test
    fun `the draft leaves out an answer without a FHIR form, which fails the items otherwise`() {
        // given
        val integer = GroveTaskKindFixtures.createNumeric(valueKind = GroveTaskKind.Numeric.ValueKind.Integer)
        val questionnaire = questionnaireOf(
            GroveQuestionnaireSectionFixtures.create(
                tasks = listOf(GroveQuestionnaireTaskFixtures.create(id = "count", kind = integer), task("a")),
            ),
        )
        val given = answers("count" to GroveAnswerValueFixtures.createNumber(value = 2.5), "a" to yes)

        // when
        val draft = mapper.mapDraft(questionnaire, given)
        val items = mapper.mapItems(questionnaire, given, inBaseLanguage = true, dropsUnconvertible = false)

        // then
        assertThat(draft.item.map(::tree)).containsExactly("a")
        assertThat(items.isFailure).isTrue()
    }

    @Test
    fun `texts are carried only in the base language`() {
        // given
        val task = GroveQuestionnaireTaskFixtures.create(id = "a", title = GroveLocalizedTextFixtures.create(base = "Question"))
        val questionnaire = questionnaireOf(GroveQuestionnaireSectionFixtures.create(tasks = listOf(task)))

        // when
        val base = mapper.mapItems(questionnaire, answers("a" to yes), inBaseLanguage = true, dropsUnconvertible = false)
        val translated = mapper.mapItems(questionnaire, answers("a" to yes), inBaseLanguage = false, dropsUnconvertible = false)

        // then
        assertThat(base.getOrThrow().single().text?.value).isEqualTo("Question")
        assertThat(translated.getOrThrow().single().text).isNull()
    }

    private fun task(
        id: String,
        groupPath: List<GroveQuestionnaireTask.Group> = emptyList(),
        parentTaskId: String? = null,
    ): GroveQuestionnaireTask = GroveQuestionnaireTaskFixtures.create(id = id, groupPath = groupPath, parentTaskId = parentTaskId)

    private fun questionnaireOf(vararg sections: GroveQuestionnaire.Section): GroveQuestionnaire =
        GroveQuestionnaireFixtures.create(sections = sections.toList())

    private fun answers(vararg values: Pair<String, GroveAnswerValue>) = GroveQuestionnaireAnswersFixtures.create(values = values.toMap())

    /**
     * The item and its nested items as `linkId[children]`.
     */
    private fun tree(item: QuestionnaireResponse.Item): String {
        val children = item.item + item.answer.flatMap { it.item }
        return if (children.isEmpty()) item.linkId.value.orEmpty() else "${item.linkId.value}[${children.joinToString(transform = ::tree)}]"
    }
}
