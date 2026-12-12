//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class FhirPathEvaluationContextTest {

    @Test
    fun `defines ucum as the UCUM system even when given another`() {
        // given
        val context = FhirPathEvaluationContextFixtures.create(
            constants = mapOf("ucum" to listOf(FhirPathValue.StringValue(value = "other"))),
        )

        // when
        val ucum = context.constant(name = "ucum")

        // then
        assertThat(ucum).containsExactly(FhirPathValue.StringValue(value = "http://unitsofmeasure.org"))
    }

    @Test
    fun `stands context for the resource when no context is given`() {
        // given
        val resource = listOf(FhirPathValue.StringValue(value = "resource"))
        val context = FhirPathEvaluationContextFixtures.create(constants = mapOf("resource" to resource))

        // when
        val constant = context.constant(name = "context")

        // then
        assertThat(constant).isEqualTo(resource)
    }

    @Test
    fun `keeps a given context`() {
        // given
        val given = listOf(FhirPathValue.StringValue(value = "context"))
        val context = FhirPathEvaluationContextFixtures.create(
            constants = mapOf(
                "resource" to listOf(FhirPathValue.StringValue(value = "resource")),
                "context" to given,
            ),
        )

        // when
        val constant = context.constant(name = "context")

        // then
        assertThat(constant).isEqualTo(given)
    }

    @Test
    fun `defines no other constant than those given`() {
        // given
        val context = FhirPathEvaluationContextFixtures.create()

        // when
        val constants = listOf("context", "questionnaire").map { context.constant(name = it) }

        // then
        assertThat(constants).containsExactly(null, null)
    }
}
