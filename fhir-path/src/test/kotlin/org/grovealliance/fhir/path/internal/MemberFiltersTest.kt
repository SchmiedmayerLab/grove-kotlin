//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path.internal

import com.google.common.truth.Truth.assertThat
import org.grovealliance.fhir.path.FhirPathDescendantsCache
import org.grovealliance.fhir.path.FhirPathEvaluationContextFixtures
import org.grovealliance.fhir.path.FhirPathExpression
import org.grovealliance.fhir.path.FhirPathNode
import org.grovealliance.fhir.path.FhirPathValue
import org.junit.Test

class MemberFiltersTest {
    private val literals = Literals()
    private val memberFilters = MemberFilters(
        literals = literals,
        syntax = Syntax(),
    )
    private val parser = ExpressionParser()

    @Test
    fun `recognizes a member compared to string literals`() {
        // when
        val filter = filter(criteria = "linkId = 'a' or (linkId = 'b' or linkId = 'c')")

        // then
        assertThat(filter?.member).isEqualTo("linkId")
        assertThat(filter?.literals).containsExactly("a", "b", "c")
    }

    @Test
    fun `recognizes nothing else`() {
        // when
        val filters = listOf(
            "linkId = 'a' or code = 'b'",
            "linkId != 'a'",
            "linkId = %x",
            "Patient = 'a'",
            "linkId = 'a' and linkId = 'b'",
            "linkId = 'a' xor linkId = 'b'",
        ).map { filter(criteria = it) }

        // then
        assertThat(filters).containsExactly(null, null, null, null, null, null)
    }

    @Test
    fun `finds items by link id`() {
        // when / then
        assertThat(linkIds(source = "%resource.descendants().where(linkId = 'a')")).containsExactly("a")
        assertThat(linkIds(source = "%resource.descendants().where(linkId = 'b' or linkId = 'b.1')"))
            .containsExactly("b", "b.1").inOrder()
        assertThat(linkIds(source = "%resource.item.where(linkId = 'a' or linkId = 'nope')")).containsExactly("a")
    }

    @Test
    fun `finds kept descendants the same way`() {
        // given
        val cache = FhirPathDescendantsCache(
            constants = setOf("questionnaire"),
            parent = FhirPathDescendantsCache(constants = setOf("resource")),
        )

        // when / then
        repeat(2) {
            assertThat(linkIds(source = "%resource.descendants().where(linkId = 'a')", cache = cache)).containsExactly("a")
            assertThat(linkIds(source = "%resource.descendants().where(linkId = 'b.1' or linkId = 'b')", cache = cache))
                .containsExactly("b", "b.1").inOrder()
            assertThat(linkIds(source = "%resource.descendants().where(linkId = 'c')", cache = cache)).isEmpty()
            assertThat(linkIds(source = "%resource.descendants().where(text = 'no linkId')", cache = cache)).isEmpty()
            assertThat(linkIds(source = "%resource.descendants().where(linkId = 'nope')", cache = cache)).isEmpty()
            assertThat(linkIds(source = "%resource.descendants()", cache = cache)).containsExactly("a", "b", "b.1", "c").inOrder()
        }
    }

    @Test
    fun `never matches a member that is not one string`() {
        // when / then
        assertThat(linkIds(source = "%resource.item.where(linkId = 'c')")).isEmpty()
        assertThat(linkIds(source = "%resource.item.where(linkId = '7')")).isEmpty()
        assertThat(linkIds(source = "%resource.item.where(text = 'no linkId')")).isEmpty()
        assertThat(evaluate(source = "%resource.item.where(text = 'no linkId')")).hasSize(1)
    }

    @Test
    fun `reads choice-typed members and skips primitives`() {
        // when
        val codes = evaluate(source = "%resource.descendants().where(linkId = 'a').answer.value.where(code = 'yes')")
        val topLevel = evaluate(source = "%resource.item.answer.value.where(code = 'yes')")

        // then
        assertThat(codes).hasSize(1)
        assertThat(topLevel).hasSize(1)
    }

    private fun filter(criteria: String) = memberFilters.of(criteria = parser.parse(source = criteria).getOrThrow())

    private fun evaluate(
        source: String,
        cache: FhirPathDescendantsCache? = null,
    ): List<FhirPathValue> {
        val response = FhirPathValue.from(node = FhirPathNode.parse(json = RESPONSE).getOrThrow())
        val context = FhirPathEvaluationContextFixtures.create(
            focus = listOf(response),
            constants = mapOf("resource" to listOf(response)),
            descendants = cache,
        )
        return FhirPathExpression.parse(source = source).getOrThrow().evaluate(context = context).getOrThrow()
    }

    private fun linkIds(
        source: String,
        cache: FhirPathDescendantsCache? = null,
    ): List<String> = evaluate(
        source = source,
        cache = cache,
    ).mapNotNull { (it as? FhirPathValue.ObjectValue)?.node?.stringMember(name = "linkId") }

    private companion object {
        val RESPONSE = """
            {
                "resourceType": "QuestionnaireResponse",
                "item": [
                    { "linkId": "a", "answer": [{ "valueCoding": { "code": "yes" } }, { "valueString": "yes" }] },
                    { "linkId": "b", "answer": [{ "valueCoding": { "code": "no" } }],
                      "item": [{ "linkId": "b.1", "answer": [{ "valueCoding": { "code": "yes" } }] }] },
                    { "linkId": ["c", "d"] },
                    { "text": "no linkId" },
                    { "linkId": 7 }
                ]
            }
        """.trimIndent()
    }
}
