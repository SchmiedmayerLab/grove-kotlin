//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path.internal

import com.google.common.truth.Truth.assertThat
import org.grovealliance.fhir.path.FhirPathEvaluationError
import org.junit.Test

class ExpressionParserTest {
    private val parser = ExpressionParser()

    @Test
    fun `parses calculated and enable-when expressions`() {
        // given
        val sources = listOf(
            "%resource.item.where(linkId = 'heart-risk').item.where(linkId = 'glucose').answer.value.value * 18.0156",
            "%resource.item.where(linkId = 'blood-pressure-panel').item.where(linkId = 'systolic').answer.exists()",
        )

        // when
        val results = sources.map { parser.parse(source = it) }

        // then
        assertThat(results.filter { it.isFailure }).isEmpty()
    }

    @Test
    fun `parses every kind of term and operator`() {
        // given
        val sources = listOf(
            "true and false or true xor false implies true",
            "-(1 + 2) * 3 / 4 div 5 mod 6 - 7",
            "'a' & 'b' | 'c'",
            "1 < 2 and 2 <= 3 and 4 > 3 and 4 >= 4",
            "1 = 1 and 1 != 2 and 'a' ~ 'A' and 'a' !~ 'b'",
            "1 in (1 | 2) and (1 | 2) contains 1",
            "item[0].answer.value is Quantity",
            "item.answer.value as FHIR.Quantity",
            "@2026-01-01 + 3 months",
            "@2026-01-01T09:30:00.000+01:00 < now()",
            "@T09:30 < timeOfDay()",
            "today() - 1 'a'",
            "4.5 'mg' + 2 days",
            "%ucum.exists() and %`vs-name`.empty()",
            "item.where(\$this.linkId = 'a').select(\$index)",
            "{ }.empty()",
            "`div`.exists()",
        )

        // when
        val results = sources.map { parser.parse(source = it) }

        // then
        assertThat(results.filter { it.isFailure }).isEmpty()
    }

    @Test
    fun `fails on an incomplete expression`() {
        // when
        val result = parser.parse(source = "item.where(")

        // then
        assertThat(result.exceptionOrNull()).isInstanceOf(FhirPathEvaluationError.SyntaxError::class.java)
    }

    @Test
    fun `ignores input after a complete expression`() {
        // when
        val result = parser.parse(source = "1 2")

        // then
        assertThat(result.getOrThrow().text).isEqualTo("1")
    }

    @Test
    fun `fails on a character outside the grammar`() {
        // when
        val result = parser.parse(source = "item # 1")

        // then
        val error = result.exceptionOrNull() as FhirPathEvaluationError.SyntaxError
        assertThat(error.detail).startsWith("line 1:5 ")
    }

    @Test
    fun `fails on a deeply chained expression`() {
        // when
        val result = parser.parse(source = "true" + ".not()".repeat(n = 10_000))

        // then
        assertThat(result.exceptionOrNull()).isInstanceOf(FhirPathEvaluationError.SyntaxError::class.java)
    }

    @Test
    fun `fails on deeply nested parentheses`() {
        // when
        val result = parser.parse(source = "(".repeat(n = 10_000) + "1" + ")".repeat(n = 10_000))

        // then
        assertThat(result.exceptionOrNull()).isInstanceOf(FhirPathEvaluationError.SyntaxError::class.java)
    }

    @Test
    fun `parses a chain of a hundred calls`() {
        // when
        val result = parser.parse(source = "true" + ".not()".repeat(n = 100))

        // then
        assertThat(result.isSuccess).isTrue()
    }

    @Test
    fun `fails on an empty expression`() {
        // when
        val result = parser.parse(source = "")

        // then
        assertThat(result.exceptionOrNull()).isInstanceOf(FhirPathEvaluationError.SyntaxError::class.java)
    }
}
