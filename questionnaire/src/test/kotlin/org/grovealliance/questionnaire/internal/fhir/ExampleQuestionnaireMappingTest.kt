//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.fhir

import com.google.common.truth.Truth.assertThat
import org.grovealliance.questionnaire.internal.model.GroveEnableCondition
import org.grovealliance.questionnaire.internal.model.GroveEnableConditionFixtures
import org.grovealliance.questionnaire.internal.model.GroveEnableConditionValueFixtures
import org.grovealliance.questionnaire.internal.model.GroveLocalizedTextFixtures
import org.grovealliance.questionnaire.internal.model.GroveNumericInputModeFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaire
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireTaskCodeFixtures
import org.grovealliance.questionnaire.internal.model.GroveTaskKind
import org.junit.Test

/**
 * The example questionnaires in test resources, converted as a whole.
 */
class ExampleQuestionnaireMappingTest {
    private val mapper = FhirMapperFixtures.createQuestionnaireMapper()

    @Test
    fun `every example questionnaire maps into its pages`() {
        // when
        val pages = QuestionnaireExamples.exampleFiles.associateWith { model(it).sections.map { section -> section.id } }

        // then
        assertThat(pages).containsExactly(
            "conditions+en-US", listOf("___0", "hobbies"),
            "expressions+en-US", listOf("week"),
            "showcase+en-US", listOf("welcome", "choices", "numbers", "text", "dates", "follow-up"),
        )
    }

    @Test
    fun `top-level questions outside groups share one page with their conditional questions in place`() {
        // when
        val page = model("conditions+en-US").sections.first()

        // then
        assertThat(page.tasks.map { it.id }).containsExactly(
            "intro", "traveled", "moved", "new-job", "tell-more", "tell-more-detail", "all-clear",
        ).inOrder()
        assertThat(page.tasks.count { it.enabledCondition != GroveEnableCondition.Always }).isEqualTo(3)
    }

    @Test
    fun `a check-box choice without repeats stays a single choice in a list`() {
        // when
        val hobby = model("conditions+en-US").task("hobby")?.kind as GroveTaskKind.Choice

        // then
        assertThat(hobby.allowsMultipleSelection).isFalse()
        assertThat(hobby.presentation).isEqualTo(GroveTaskKind.Choice.Presentation.List)
    }

    @Test
    fun `required questions are the ones marked required`() {
        // when
        val required = model("showcase+en-US").tasks.filterNot { it.isOptional }.map { it.id }

        // then
        assertThat(required).containsExactly(
            "name", "feeling-good", "activities", "energy", "stress", "birth-date", "has-pet", "pet-kind",
        ).inOrder()
    }

    @Test
    fun `a not-equal condition, an open choice and a group with constraints and extraction are kept`() {
        // when
        val conditions = model("conditions+en-US")
        val showcase = model("showcase+en-US")
        val expressions = model("expressions+en-US")

        // then
        assertThat(conditions.task("hobby-weekly")?.enabledCondition).isEqualTo(
            GroveEnableConditionFixtures.createComparison(
                taskId = "hobby",
                operator = GroveEnableCondition.Operator.NotEqual,
                value = GroveEnableConditionValueFixtures.createOption(id = "urn:grove:sample|none"),
            ),
        )
        val openChoice = showcase.task("favorite-season")?.kind as GroveTaskKind.Choice
        assertThat(openChoice.hasOtherOption).isTrue()
        assertThat(openChoice.options.map { it.id }).containsExactly(
            "urn:grove:sample|spring", "urn:grove:sample|summer", "urn:grove:sample|autumn", "urn:grove:sample|winter",
        ).inOrder()
        val sleep = expressions.tasks.filter { task -> task.groupPath.any { it.id == "sleep-range" } }
        assertThat(sleep.map { it.id }).containsExactly("shortest-sleep", "longest-sleep").inOrder()
        assertThat(sleep.all { it.constraints.size == 1 }).isTrue()
        assertThat(sleep.first().groupPath.last().observationExtraction?.categories).isNotEmpty()
    }

    @Test
    fun `a quantity with one unit option is answered in that fixed unit within its bounds`() {
        // when
        val numeric = model("expressions+en-US").task("shortest-sleep")?.kind as GroveTaskKind.Numeric

        // then
        assertThat(numeric.valueKind).isEqualTo(GroveTaskKind.Numeric.ValueKind.Quantity)
        assertThat(numeric.inputMode).isEqualTo(GroveNumericInputModeFixtures.createNumberPad(integer = false))
        assertThat(numeric.unit).isEqualTo(GroveLocalizedTextFixtures.create(base = "hours"))
        assertThat(numeric.unitCode).isEqualTo("h")
        assertThat(numeric.unitSystem).isEqualTo("http://unitsofmeasure.org")
        assertThat(numeric.minimum).isEqualTo(0.0)
        assertThat(numeric.maximum).isEqualTo(24.0)
    }

    @Test
    fun `a calculated answer is hidden and read-only`() {
        // when
        val task = model("expressions+en-US").task("distance-km")

        // then
        assertThat(task?.isHidden).isTrue()
        assertThat(task?.isReadOnly).isTrue()
        assertThat(task?.calculatedExpression).endsWith("answer.value.value * 1.609344")
        assertThat((task?.kind as GroveTaskKind.Numeric).unitCode).isEqualTo("km")
        assertThat(task.codes).containsExactly(
            GroveQuestionnaireTaskCodeFixtures.create(system = "urn:grove:sample", code = "distance-walked", display = null),
        )
    }

    private fun model(name: String): GroveQuestionnaire = mapper.map(QuestionnaireExamples.example(name)).getOrThrow()
}
