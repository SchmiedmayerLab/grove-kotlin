//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.screen

import com.google.common.truth.Truth.assertThat
import dev.ohs.fhir.model.r4.Questionnaire
import dev.ohs.fhir.model.r4.terminologies.QuestionnaireItemType
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.grovealliance.questionnaire.FakeQuestionnaireConfigSource
import org.grovealliance.questionnaire.fixtures.ExtensionFixtures
import org.grovealliance.questionnaire.fixtures.FhirBooleanFixtures
import org.grovealliance.questionnaire.fixtures.QuestionnaireFixtures
import org.grovealliance.questionnaire.fixtures.QuestionnaireItemFixtures
import org.grovealliance.questionnaire.fixtures.QuestionnaireItemInitialFixtures
import org.grovealliance.questionnaire.internal.fhir.FhirMapperFixtures
import org.grovealliance.questionnaire.internal.fhir.FhirUrls
import org.grovealliance.questionnaire.internal.model.GroveAnswerComparator
import org.grovealliance.questionnaire.internal.model.GroveAnswerValidator
import org.grovealliance.questionnaire.internal.model.GroveAnswerValueFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireEvaluatorImpl
import org.junit.Test

class QuestionnaireSessionFactoryTest {
    private val factory = QuestionnaireSessionFactoryImpl(
        configSource = FakeQuestionnaireConfigSource(),
        mapper = FhirMapperFixtures.createQuestionnaireMapper(),
        expressionEvaluators = FhirMapperFixtures.createExpressionEvaluatorFactory(),
        evaluator = GroveQuestionnaireEvaluatorImpl(comparator = GroveAnswerComparator(), validator = GroveAnswerValidator()),
        defaultDispatcher = UnconfinedTestDispatcher(),
    )

    @Test
    fun `a session opens on the first page with content, its initial answers seeded`() = runTest {
        // given
        val resource = QuestionnaireFixtures.create(
            items = listOf(
                group(linkId = "hidden", items = listOf(hidden(linkId = "calculated"))),
                group(
                    linkId = "first",
                    items = listOf(
                        QuestionnaireItemFixtures.create(
                            linkId = "question",
                            text = "Question",
                            initial = listOf(QuestionnaireItemInitialFixtures.create(value = FhirBooleanFixtures.create(value = true))),
                        ),
                    ),
                ),
            ),
        )

        // when
        val session = factory.create(resource).getOrThrow()

        // then
        val yes = GroveAnswerValueFixtures.createYesNo(value = true)
        assertThat(session?.section?.id).isEqualTo("first")
        assertThat(session?.initialAnswers?.value("question")).isEqualTo(yes)
        assertThat(session?.evaluation?.value?.answers?.value("question")).isEqualTo(yes)
        assertThat(session?.continueAttempted?.value).isFalse()
        assertThat(session?.isSubmitting?.value).isFalse()
    }

    @Test
    fun `a questionnaire without a page with content has no session`() = runTest {
        // given
        val resource = QuestionnaireFixtures.create(items = listOf(hidden(linkId = "calculated")))

        // when
        val session = factory.create(resource)

        // then
        assertThat(session.getOrThrow()).isNull()
    }

    private fun group(
        linkId: String,
        items: List<Questionnaire.Item>,
    ) = QuestionnaireItemFixtures.create(linkId = linkId, type = QuestionnaireItemType.Group, items = items)

    private fun hidden(linkId: String) = QuestionnaireItemFixtures.create(
        linkId = linkId,
        extensions = listOf(ExtensionFixtures.create(url = FhirUrls.HIDDEN, value = FhirBooleanFixtures.create())),
    )
}
