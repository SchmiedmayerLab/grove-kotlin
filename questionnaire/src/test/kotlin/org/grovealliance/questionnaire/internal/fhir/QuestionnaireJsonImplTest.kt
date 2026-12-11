//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.fhir

import com.google.common.truth.Truth.assertThat
import org.grovealliance.questionnaire.fixtures.FhirBooleanFixtures
import org.grovealliance.questionnaire.fixtures.QuestionnaireResponseFixtures
import org.grovealliance.questionnaire.fixtures.QuestionnaireResponseItemFixtures
import org.junit.Test

class QuestionnaireJsonImplTest {
    private val json = QuestionnaireJsonImpl()

    @Test
    fun `an example questionnaire decodes`() {
        // given
        val text = requireNotNull(javaClass.getResourceAsStream("/questionnaires/showcase+en-US.json")).reader().readText()

        // when
        val questionnaire = json.decodeQuestionnaire(json = text)

        // then
        assertThat(questionnaire.getOrNull()).isEqualTo(QuestionnaireExamples.example("showcase+en-US"))
    }

    @Test
    fun `a questionnaire with an unknown element fails`() {
        // when
        val questionnaire = json.decodeQuestionnaire(json = """{"resourceType":"Questionnaire","status":"active","colour":"red"}""")

        // then
        assertThat(questionnaire.isFailure).isTrue()
    }

    @Test
    fun `an encoded response decodes to the same response`() {
        // given
        val response = QuestionnaireResponseFixtures.create(
            items = listOf(QuestionnaireResponseItemFixtures.create(linkId = "consent", answers = listOf(FhirBooleanFixtures.create()))),
        )

        // when
        val decoded = json.encodeResponse(response = response).mapCatching { json.decodeResponse(json = it).getOrThrow() }

        // then
        assertThat(decoded.getOrNull()).isEqualTo(response)
    }
}
