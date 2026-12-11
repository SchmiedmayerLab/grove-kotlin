//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset

class FhirPathExpressionTest {

    @Test
    fun `evaluates integer arithmetic`() {
        // when / then
        assertThat(evaluate(source = "1 + 2")).containsExactly("Integer 3")
        assertThat(evaluate(source = "7 - 10")).containsExactly("Integer -3")
        assertThat(evaluate(source = "6 * 7")).containsExactly("Integer 42")
        assertThat(evaluate(source = "7 div 2")).containsExactly("Integer 3")
        assertThat(evaluate(source = "7 mod 2")).containsExactly("Integer 1")
        assertThat(evaluate(source = "10 / 4")).containsExactly("Decimal 2.5")
        assertThat(evaluate(source = "1 / 0")).isEmpty()
    }

    @Test
    fun `evaluates decimal arithmetic`() {
        // when / then
        assertThat(evaluate(source = "1.5 + 2.5")).containsExactly("Decimal 4")
        assertThat(evaluate(source = "0.1 + 0.2")).containsExactly("Decimal 0.3")
        assertThat(evaluate(source = "-(3.5)")).containsExactly("Decimal -3.5")
        assertThat(evaluate(source = "-7.5 div 2")).containsExactly("Decimal -3")
        assertThat(evaluate(source = "-7.5 mod 2")).containsExactly("Decimal -1.5")
    }

    @Test
    fun `fails when an integer result leaves the long range`() {
        // when
        val result = expression(source = "9223372036854775807 + 1").evaluate(context = FhirPathEvaluationContextFixtures.create())

        // then
        assertThat(result.exceptionOrNull()).isInstanceOf(FhirPathEvaluationError.TypeMismatch::class.java)
    }

    @Test
    fun `evaluates string operators`() {
        // when / then
        assertThat(evaluate(source = "'a' + 'b'")).containsExactly("String ab")
        assertThat(evaluate(source = "'a' & 'b'")).containsExactly("String ab")
        assertThat(evaluate(source = "{} & 'b'")).containsExactly("String b")
        assertThat(evaluate(source = """'it\'s'""")).containsExactly("String it's")
    }

    @Test
    fun `resolves string escapes`() {
        // when / then
        assertThat(evaluate(source = """'a\nb'""")).containsExactly("String a\nb")
        assertThat(evaluate(source = """'a\\nb'""")).containsExactly("""String a\nb""")
        assertThat(evaluate(source = """'a\\\nb'""")).containsExactly("String a\\\nb")
        assertThat(evaluate(source = """'a\\\\b'""")).containsExactly("""String a\\b""")
        assertThat(evaluate(source = """'\\'""")).containsExactly("String \\")
        assertThat(evaluate(source = """'a\tb\rc\/d\`e'""")).containsExactly("String a\tb\rc/d`e")
    }

    @Test
    fun `evaluates three-valued logic`() {
        // when / then
        assertThat(evaluate(source = "true and false")).containsExactly("Boolean false")
        assertThat(evaluate(source = "{} and false")).containsExactly("Boolean false")
        assertThat(evaluate(source = "{} and true")).isEmpty()
        assertThat(evaluate(source = "true or {}")).containsExactly("Boolean true")
        assertThat(evaluate(source = "false or {}")).isEmpty()
        assertThat(evaluate(source = "true xor true")).containsExactly("Boolean false")
        assertThat(evaluate(source = "false implies false")).containsExactly("Boolean true")
        assertThat(evaluate(source = "{} implies true")).containsExactly("Boolean true")
        assertThat(evaluate(source = "true implies {}")).isEmpty()
        assertThat(evaluate(source = "(1 > 2) or (1 < 2)")).containsExactly("Boolean true")
    }

    @Test
    fun `evaluates comparisons and equality`() {
        // when / then
        assertThat(evaluate(source = "3 > 2")).containsExactly("Boolean true")
        assertThat(evaluate(source = "3 >= 3")).containsExactly("Boolean true")
        assertThat(evaluate(source = "2.5 < 2")).containsExactly("Boolean false")
        assertThat(evaluate(source = "'abc' < 'abd'")).containsExactly("Boolean true")
        assertThat(evaluate(source = "1 = 1.0")).containsExactly("Boolean true")
        assertThat(evaluate(source = "1 != 2")).containsExactly("Boolean true")
        assertThat(evaluate(source = "'A' ~ 'a'")).containsExactly("Boolean true")
        assertThat(evaluate(source = "{} = 1")).isEmpty()
        assertThat(evaluate(source = "{} ~ {}")).containsExactly("Boolean true")
        assertThat(evaluate(source = "{} !~ 1")).containsExactly("Boolean true")
    }

    @Test
    fun `fails to order values of unrelated types`() {
        // when
        val result = expression(source = "1 < 'a'").evaluate(context = FhirPathEvaluationContextFixtures.create())

        // then
        assertThat(result.exceptionOrNull()).isInstanceOf(FhirPathEvaluationError.TypeMismatch::class.java)
    }

    @Test
    fun `compares quantities in the same unit only`() {
        // when / then
        assertThat(evaluate(source = "5 'kg' > 3 'kg'")).containsExactly("Boolean true")
        assertThat(evaluate(source = "5 'kg' = 5.0 'kg'")).containsExactly("Boolean true")
        assertThat(evaluate(source = "5 'kg' > 3 'lb'")).isEmpty()
        assertThat(evaluate(source = "5 'kg' + 2 'kg' = 7 'kg'")).containsExactly("Boolean true")
        assertThat(evaluate(source = "5 'kg' ~ 5 'lb'")).containsExactly("Boolean false")
    }

    @Test
    fun `compares dates and times`() {
        // when / then
        assertThat(evaluate(source = "@2026-01-01 < @2026-02-01")).containsExactly("Boolean true")
        assertThat(evaluate(source = "@2026-03-14 = @2026-03-14")).containsExactly("Boolean true")
        assertThat(evaluate(source = "@2026-01 = @2026-01-15")).isEmpty()
        assertThat(evaluate(source = "@T10:30 < @T11:00")).containsExactly("Boolean true")
        assertThat(evaluate(source = "'2026-01-15' = @2026-01-15")).containsExactly("Boolean true")
        assertThat(evaluate(source = "@2026-01-15 = @T10:00")).isEmpty()
    }

    @Test
    fun `compares date-times with offsets as instants`() {
        // when / then
        assertThat(evaluate(source = "@2024-01-01T00:30:00+02:00 > @2024-01-01T00:00:00Z")).containsExactly("Boolean false")
        assertThat(evaluate(source = "@2024-01-01T00:30:00+02:00 < @2024-01-01T00:00:00Z")).containsExactly("Boolean true")
        assertThat(evaluate(source = "@2024-01-01T12:00:00+02:00 = @2024-01-01T10:00:00Z")).containsExactly("Boolean true")
        assertThat(evaluate(source = "@2024-01-01T09:00:00-05:00 > @2024-01-01T13:00:00Z")).containsExactly("Boolean true")
        assertThat(evaluate(source = "@2024-01-01T00:30:00 > @2024-01-01T00:00:00")).containsExactly("Boolean true")
    }

    @Test
    fun `adds calendar durations`() {
        // given
        val context = FhirPathEvaluationContextFixtures.create(
            clock = FhirPathClockFixtures.create(
                instant = Instant.parse("2026-08-15T06:00:00Z"),
                zone = ZoneOffset.ofHours(-7),
            ),
        )

        // when / then
        assertThat(evaluate(source = "@2020-01-31 + 1 month")).containsExactly("Date 2020-02-29")
        assertThat(evaluate(source = "@2026-08-14 - 18 years")).containsExactly("Date 2008-08-14")
        assertThat(evaluate(source = "@2026-01-01 + 2 'wk'")).containsExactly("Date 2026-01-15")
        assertThat(evaluate(source = "@T23:00 + 2 hours")).containsExactly("Time 01:00:00")
        assertThat(evaluate(source = "@2026-01-01T23:30:00+01:00 + 1 hour")).containsExactly("DateTime 2026-01-02T00:30:00 +01:00")
        assertThat(evaluate(source = "today()", context = context)).containsExactly("Date 2026-08-14")
        assertThat(evaluate(source = "today() + 1 month", context = context)).containsExactly("Date 2026-09-14")
        assertThat(evaluate(source = "today() - 18 years < @2010-01-01", context = context)).containsExactly("Boolean true")
    }

    @Test
    fun `fails on durations that are not whole calendar units`() {
        // given
        val context = FhirPathEvaluationContextFixtures.create()

        // when
        val fraction = expression(source = "@2026-01-01 + 1.5 days").evaluate(context = context)
        val unit = expression(source = "@2026-01-01 + 1 'kg'").evaluate(context = context)
        val number = expression(source = "@2026-01-01 + 1").evaluate(context = context)

        // then
        assertThat(fraction.exceptionOrNull()).isInstanceOf(FhirPathEvaluationError.TypeMismatch::class.java)
        assertThat(unit.exceptionOrNull()).isInstanceOf(FhirPathEvaluationError.TypeMismatch::class.java)
        assertThat(number.exceptionOrNull()).isInstanceOf(FhirPathEvaluationError.TypeMismatch::class.java)
    }

    @Test
    fun `fails on a date that does not exist`() {
        // when
        val result = expression(source = "@2026-02-30").evaluate(context = FhirPathEvaluationContextFixtures.create())

        // then
        assertThat(result.exceptionOrNull()).isInstanceOf(FhirPathEvaluationError.MalformedExpression::class.java)
    }

    @Test
    fun `writes dates and times as strings`() {
        // when / then
        assertThat(evaluate(source = "@2026-01.toString()")).containsExactly("String 2026-01")
        assertThat(evaluate(source = "@2026-01-15T10:30+01:00.toString()")).containsExactly("String 2026-01-15T10:30:00")
        assertThat(evaluate(source = "@T10.toString()")).containsExactly("String 10:00:00")
        assertThat(evaluate(source = "@2026-01-15 is Date")).containsExactly("Boolean true")
        assertThat(evaluate(source = "@2026-01-15T is DateTime")).containsExactly("Boolean true")
        assertThat(evaluate(source = "@T10 is Time")).containsExactly("Boolean true")
    }

    @Test
    fun `evaluates collection operators`() {
        // when / then
        assertThat(evaluate(source = "1 | 2 | 2")).containsExactly("Integer 1", "Integer 2").inOrder()
        assertThat(evaluate(source = "(10 | 20 | 30)[1]")).containsExactly("Integer 20")
        assertThat(evaluate(source = "(10 | 20 | 30)[3]")).isEmpty()
        assertThat(evaluate(source = "2 in (1 | 2 | 3)")).containsExactly("Boolean true")
        assertThat(evaluate(source = "(1 | 2 | 3) contains 4")).containsExactly("Boolean false")
        assertThat(evaluate(source = "{} in (1 | 2)")).isEmpty()
        assertThat(evaluate(source = "(1 | 2) contains {}")).containsExactly("Boolean false")
        assertThat(evaluate(source = "(1 | 2 | 3).count()")).containsExactly("Integer 3")
        assertThat(evaluate(source = "(1 | 2 | 2).count()")).containsExactly("Integer 2")
        assertThat(evaluate(source = "(1 | 2 | 3).first()")).containsExactly("Integer 1")
        assertThat(evaluate(source = "(1 | 2 | 3).tail()")).containsExactly("Integer 2", "Integer 3").inOrder()
        assertThat(evaluate(source = "(1 | 2 | 3).skip(1).take(1)")).containsExactly("Integer 2")
        assertThat(evaluate(source = "{}.empty()")).containsExactly("Boolean true")
        assertThat(evaluate(source = "(1 | 2).exists()")).containsExactly("Boolean true")
    }

    @Test
    fun `filters and projects collections`() {
        // when / then
        assertThat(evaluate(source = "(1 | 2 | 3 | 4).where(\$this > 2)")).containsExactly("Integer 3", "Integer 4").inOrder()
        assertThat(evaluate(source = "(1 | 2 | 3).select(\$this * 2)"))
            .containsExactly("Integer 2", "Integer 4", "Integer 6").inOrder()
        assertThat(evaluate(source = "(1 | 2 | 3).all(\$this > 0)")).containsExactly("Boolean true")
        assertThat(evaluate(source = "(1 | 2 | 3).exists(\$this > 2)")).containsExactly("Boolean true")
        assertThat(evaluate(source = "(1 | 2 | 3).select(\$index)"))
            .containsExactly("Integer 0", "Integer 1", "Integer 2").inOrder()
    }

    @Test
    fun `aggregates numbers`() {
        // when / then
        assertThat(evaluate(source = "(1 | 2 | 3).sum()")).containsExactly("Integer 6")
        assertThat(evaluate(source = "{}.sum()")).containsExactly("Integer 0")
        assertThat(evaluate(source = "(1 | 2 | 3).min()")).containsExactly("Integer 1")
        assertThat(evaluate(source = "(1 | 2 | 3).max()")).containsExactly("Integer 3")
        assertThat(evaluate(source = "(1 | 2 | 3 | 4).avg()")).containsExactly("Decimal 2.5")
        assertThat(evaluate(source = "(1.5 | 2.5).sum()")).containsExactly("Decimal 4")
    }

    @Test
    fun `converts values and evaluates utility functions`() {
        // when / then
        assertThat(evaluate(source = "iif(2 > 1, 'yes', 'no')")).containsExactly("String yes")
        assertThat(evaluate(source = "iif(1 > 2, 'yes')")).isEmpty()
        assertThat(evaluate(source = "(2 > 1).not()")).containsExactly("Boolean false")
        assertThat(evaluate(source = "'42'.toInteger()")).containsExactly("Integer 42")
        assertThat(evaluate(source = "'2.5'.toDecimal()")).containsExactly("Decimal 2.5")
        assertThat(evaluate(source = "42.toString()")).containsExactly("String 42")
        assertThat(evaluate(source = "(3.7).round()")).containsExactly("Decimal 4")
        assertThat(evaluate(source = "(-5).abs()")).containsExactly("Integer 5")
    }

    @Test
    fun `evaluates string functions`() {
        // when / then
        assertThat(evaluate(source = "'hello'.length()")).containsExactly("Integer 5")
        assertThat(evaluate(source = "'hello'.upper()")).containsExactly("String HELLO")
        assertThat(evaluate(source = "'HELLO'.lower()")).containsExactly("String hello")
        assertThat(evaluate(source = "'hello'.substring(1, 3)")).containsExactly("String ell")
        assertThat(evaluate(source = "'hello'.startsWith('he')")).containsExactly("Boolean true")
        assertThat(evaluate(source = "'hello'.endsWith('lo')")).containsExactly("Boolean true")
        assertThat(evaluate(source = "'hello'.contains('ell')")).containsExactly("Boolean true")
        assertThat(evaluate(source = "'hello'.indexOf('l')")).containsExactly("Integer 2")
        assertThat(evaluate(source = "'a,b'.replace(',', '-')")).containsExactly("String a-b")
        assertThat(evaluate(source = "'12345'.matches('^[0-9]+\$')")).containsExactly("Boolean true")
        assertThat(evaluate(source = "('a' | 'b' | 'c').join('-')")).containsExactly("String a-b-c")
    }

    @Test
    fun `navigates response items`() {
        // given
        val context = responseContext()

        // when / then
        assertThat(evaluate(source = "item.count()", context = context)).containsExactly("Integer 4")
        assertThat(evaluate(source = "item.where(linkId = 'age').answer.value", context = context)).containsExactly("Integer 42")
        assertThat(evaluate(source = "item.where(linkId = 'name').answer.value", context = context))
            .containsExactly("String Grove")
        assertThat(evaluate(source = "QuestionnaireResponse.item.count()", context = context)).containsExactly("Integer 4")
        assertThat(evaluate(source = "Patient.item", context = context)).isEmpty()
        assertThat(evaluate(source = "status = 'in-progress'", context = context)).containsExactly("Boolean true")
    }

    @Test
    fun `reads external constants`() {
        // given
        val context = responseContext()

        // when / then
        assertThat(evaluate(source = "%resource.item.count()", context = context)).containsExactly("Integer 4")
        assertThat(evaluate(source = "%context.item.count()", context = context)).containsExactly("Integer 4")
        assertThat(evaluate(source = "%ucum = 'http://unitsofmeasure.org'", context = context))
            .containsExactly("Boolean true")
        assertThat(expression(source = "%undefined").evaluate(context = context).exceptionOrNull())
            .isInstanceOf(FhirPathEvaluationError.UnknownConstant::class.java)
    }

    @Test
    fun `computes scores from the selected options' weights`() {
        // given
        val context = responseContext()

        // when / then
        assertThat(evaluate(source = "item.where(linkId = 'q1' or linkId = 'q2').answer.weight().sum()", context = context))
            .containsExactly("Decimal 4")
        assertThat(evaluate(source = "item.answer.valueCoding.weight().sum()", context = context)).containsExactly("Decimal 4")
    }

    @Test
    fun `scores by ordinal value without an item weight`() {
        // given
        val context = codingContext(extensions = mapOf("ordinalValue" to 3))

        // when
        val weights = evaluate(source = "item.answer.weight()", context = context)

        // then
        assertThat(weights).containsExactly("Decimal 3")
    }

    @Test
    fun `prefers the item weight over the ordinal value`() {
        // given
        val context = codingContext(extensions = mapOf("ordinalValue" to 3, "itemWeight" to 2))

        // when
        val weights = evaluate(source = "item.answer.weight()", context = context)

        // then
        assertThat(weights).containsExactly("Decimal 2")
    }

    @Test
    fun `navigates choice elements by their typed keys`() {
        // when
        val count = evaluate(source = "item.answer.value.count()", context = responseContext())

        // then
        assertThat(count).containsExactly("Integer 4")
    }

    @Test
    fun `evaluates the heart risk questionnaire's expressions`() {
        // given
        val response = FhirPathValue.from(node = FhirPathNode.parse(json = HEART_RISK_RESPONSE).getOrThrow())
        val context = FhirPathEvaluationContextFixtures.create(constants = mapOf("resource" to listOf(response)))
        val panel = "%resource.item.where(linkId = 'heart-risk').item.where(linkId = 'blood-pressure-panel')"

        // when
        val systolic = expression(source = "$panel.item.where(linkId = 'systolic').answer.exists()").evaluateBoolean(context = context)
        val diastolic = expression(source = "$panel.item.where(linkId = 'diastolic').answer.exists()").evaluateBoolean(context = context)
        val glucose = evaluate(
            source = "%resource.item.where(linkId = 'heart-risk').item.where(linkId = 'glucose').answer.value.value * 18.0156",
            context = context,
        )

        // then
        assertThat(systolic.getOrThrow()).isEqualTo(FhirPathBoolean.TRUE)
        assertThat(diastolic.getOrThrow()).isEqualTo(FhirPathBoolean.FALSE)
        assertThat(glucose).containsExactly("Decimal 99.0858")
    }

    @Test
    fun `fails on constructs the engine does not support`() {
        // given
        val context = FhirPathEvaluationContextFixtures.create()

        // when
        val total = expression(source = "(1 | 2).aggregate(\$this + \$total)").evaluate(context = context)
        val unknown = expression(source = "unknownFunction(1)").evaluate(context = context)
        val index = expression(source = "\$index").evaluate(context = context)
        val incomplete = FhirPathExpression.parse(source = "1 +")

        // then
        assertThat(total.exceptionOrNull()).isInstanceOf(FhirPathEvaluationError::class.java)
        assertThat(unknown.exceptionOrNull()).isInstanceOf(FhirPathEvaluationError.UnsupportedFunction::class.java)
        assertThat(index.exceptionOrNull()).isInstanceOf(FhirPathEvaluationError.Unsupported::class.java)
        assertThat(incomplete.exceptionOrNull()).isInstanceOf(FhirPathEvaluationError.SyntaxError::class.java)
    }

    @Test
    fun `evaluates type operators`() {
        // when / then
        assertThat(evaluate(source = "1 is Integer")).containsExactly("Boolean true")
        assertThat(evaluate(source = "1 is String")).containsExactly("Boolean false")
        assertThat(evaluate(source = "1 is System.Integer")).containsExactly("Boolean true")
        assertThat(evaluate(source = "'x' as String")).containsExactly("String x")
        assertThat(evaluate(source = "'x' as Integer")).isEmpty()
        assertThat(evaluate(source = "5 'kg' is Quantity")).containsExactly("Boolean true")
        assertThat(evaluate(source = "(1 | 'a' | 2.5).ofType(Integer)")).containsExactly("Integer 1")
        assertThat(expression(source = "1 is Foo").evaluate(context = FhirPathEvaluationContextFixtures.create()).exceptionOrNull())
            .isInstanceOf(FhirPathEvaluationError.Unsupported::class.java)
    }

    @Test
    fun `reads results as conditions`() {
        // given
        val context = responseContext()

        // when
        val present = expression(source = "item.where(linkId = 'age')").evaluateBoolean(context = context)
        val absent = expression(source = "item.where(linkId = 'nope')").evaluateBoolean(context = context)
        val comparison = expression(source = "1 > 2").evaluateBoolean(context = context)
        val several = expression(source = "item").evaluateBoolean(context = context)

        // then
        assertThat(present.getOrThrow()).isEqualTo(FhirPathBoolean.TRUE)
        assertThat(absent.getOrThrow()).isEqualTo(FhirPathBoolean.EMPTY)
        assertThat(comparison.getOrThrow()).isEqualTo(FhirPathBoolean.FALSE)
        assertThat(several.exceptionOrNull()).isInstanceOf(FhirPathEvaluationError.TypeMismatch::class.java)
    }

    private fun expression(source: String) = FhirPathExpression.parse(source = source).getOrThrow()

    private fun evaluate(
        source: String,
        context: FhirPathEvaluationContext = FhirPathEvaluationContextFixtures.create(),
    ): List<String> = expression(source = source).evaluate(context = context).getOrThrow().map { render(value = it) }

    private fun render(value: FhirPathValue): String = when (value) {
        is FhirPathValue.BooleanValue -> "Boolean ${value.value}"
        is FhirPathValue.IntegerValue -> "Integer ${value.value}"
        is FhirPathValue.DecimalValue -> "Decimal ${value.value.toPlainString()}"
        is FhirPathValue.StringValue -> "String ${value.value}"
        is FhirPathValue.Quantity -> "Quantity ${value.value.toPlainString()} '${value.unit}'"
        is FhirPathValue.DateValue -> "Date " + listOfNotNull(value.year, value.month, value.day).joinToString(separator = "-") {
            it.toString().padStart(length = 2, padChar = '0')
        }
        is FhirPathValue.DateTimeValue -> "DateTime " +
            listOfNotNull(value.year, value.month, value.day).joinToString(separator = "-") { it.toString().padStart(2, '0') } + "T" +
            listOfNotNull(value.hour, value.minute, value.second).joinToString(separator = ":") { it.toString().padStart(2, '0') } +
            (value.zone?.let { " $it" } ?: "")
        is FhirPathValue.TimeValue -> "Time " +
            listOfNotNull(value.hour, value.minute, value.second).joinToString(separator = ":") { it.toString().padStart(2, '0') }
        is FhirPathValue.ObjectValue -> "Object"
    }

    private fun codingContext(extensions: Map<String, Int>): FhirPathEvaluationContext {
        val markers = extensions.entries.joinToString(separator = ", ") { (name, weight) ->
            """{ "url": "http://hl7.org/fhir/StructureDefinition/$name", "valueDecimal": $weight }"""
        }
        val json = """
            {
                "resourceType": "QuestionnaireResponse",
                "status": "completed",
                "item": [{
                    "linkId": "q1",
                    "answer": [{
                        "valueCoding": {
                            "system": "https://example.org/scale",
                            "code": "nearly-every-day",
                            "extension": [$markers]
                        }
                    }]
                }]
            }
        """.trimIndent()
        val response = FhirPathValue.from(node = FhirPathNode.parse(json = json).getOrThrow())
        return FhirPathEvaluationContextFixtures.create(
            focus = listOf(response),
            constants = mapOf("resource" to listOf(response)),
        )
    }

    private fun responseContext(): FhirPathEvaluationContext {
        val response = FhirPathValue.from(node = FhirPathNode.parse(json = RESPONSE).getOrThrow())
        return FhirPathEvaluationContextFixtures.create(
            focus = listOf(response),
            constants = mapOf("resource" to listOf(response)),
        )
    }

    private companion object {
        val HEART_RISK_RESPONSE = """
            {
                "resourceType": "QuestionnaireResponse",
                "item": [{
                    "linkId": "heart-risk",
                    "item": [
                        {
                            "linkId": "blood-pressure-panel",
                            "item": [
                                { "linkId": "systolic", "answer": [{ "valueQuantity": { "value": 120, "code": "mm[Hg]" } }] },
                                { "linkId": "diastolic" }
                            ]
                        },
                        { "linkId": "glucose", "answer": [{ "valueQuantity": { "value": 5.5, "code": "mmol/L" } }] }
                    ]
                }]
            }
        """.trimIndent()
        val RESPONSE = """
            {
                "resourceType": "QuestionnaireResponse",
                "status": "in-progress",
                "item": [
                    {
                        "linkId": "q1",
                        "answer": [{
                            "valueCoding": {
                                "system": "https://example.org/scale",
                                "code": "several-days",
                                "extension": [{
                                    "url": "http://hl7.org/fhir/StructureDefinition/itemWeight",
                                    "valueDecimal": 1
                                }]
                            }
                        }]
                    },
                    {
                        "linkId": "q2",
                        "answer": [{
                            "valueCoding": {
                                "system": "https://example.org/scale",
                                "code": "nearly-every-day",
                                "extension": [{
                                    "url": "http://hl7.org/fhir/StructureDefinition/itemWeight",
                                    "valueDecimal": 3
                                }]
                            }
                        }]
                    },
                    {
                        "linkId": "age",
                        "answer": [{ "valueInteger": 42 }]
                    },
                    {
                        "linkId": "name",
                        "answer": [{ "valueString": "Grove" }]
                    }
                ]
            }
        """.trimIndent()
    }
}
