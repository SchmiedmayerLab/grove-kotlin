//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.math.BigDecimal

class FhirPathValueTest {

    @Test
    fun `promotes booleans and strings to system values`() {
        // when
        val boolean = value(json = "true")
        val string = value(json = "\"a\"")

        // then
        assertThat((boolean as FhirPathValue.BooleanValue).value).isTrue()
        assertThat((string as FhirPathValue.StringValue).value).isEqualTo("a")
    }

    @Test
    fun `promotes whole numbers to integers`() {
        // when
        val values = listOf("3", "1.0", "100", "-2").map { value(json = it) }

        // then
        assertThat(values.map { (it as FhirPathValue.IntegerValue).value }).containsExactly(3L, 1L, 100L, -2L).inOrder()
    }

    @Test
    fun `promotes fractions and numbers beyond a long to decimals`() {
        // when
        val values = listOf("1.5", "1e30").map { value(json = it) }

        // then
        assertThat((values[0] as FhirPathValue.DecimalValue).value.compareTo(BigDecimal("1.5"))).isEqualTo(0)
        assertThat((values[1] as FhirPathValue.DecimalValue).value.compareTo(BigDecimal("1e30"))).isEqualTo(0)
    }

    @Test
    fun `keeps objects as nodes`() {
        // when
        val value = value(json = """{"code": "a"}""")

        // then
        assertThat(value).isInstanceOf(FhirPathValue.ObjectValue::class.java)
        assertThat(value.systemTypeName).isNull()
    }

    @Test
    fun `reads numbers from integers and decimals but not strings`() {
        // when
        val numbers = listOf("2", "2.5", "\"2\"").map { value(json = it).decimalValue?.toPlainString() }

        // then
        assertThat(numbers).containsExactly("2", "2.5", null).inOrder()
    }

    @Test
    fun `reads a quantity's value as its number`() {
        // when
        val number = value(json = """{"value": 2.5, "code": "mg"}""").quantityValue?.decimalValue

        // then
        assertThat(number?.toPlainString()).isEqualTo("2.5")
    }

    @Test
    fun `reads a quantity element's code before its unit`() {
        // when
        val quantity = value(json = """{"value": 70, "unit": "kilogram", "code": "kg"}""").quantityValue

        // then
        assertThat(quantity?.unit).isEqualTo("kg")
        assertThat(quantity?.value?.toPlainString()).isEqualTo("70")
    }

    @Test
    fun `reads a quantity element's unit when it has no code`() {
        // when
        val quantity = value(json = """{"value": 70, "unit": "kilogram"}""").quantityValue

        // then
        assertThat(quantity?.unit).isEqualTo("kilogram")
    }

    @Test
    fun `reads a quantity element without a unit as unit 1`() {
        // when
        val quantity = value(json = """{"value": 3}""").quantityValue

        // then
        assertThat(quantity?.unit).isEqualTo("1")
    }

    @Test
    fun `reads no quantity from an element without a numeric value`() {
        // when
        val quantity = value(json = """{"value": "3", "code": "mg"}""").quantityValue

        // then
        assertThat(quantity).isNull()
    }

    @Test
    fun `names the system type of each system value`() {
        // when
        val names = listOf("true", "1", "1.5", "\"a\"").map { value(json = it).systemTypeName }

        // then
        assertThat(names).containsExactly("Boolean", "Integer", "Decimal", "String").inOrder()
    }

    private fun value(json: String) = FhirPathValue.from(node = FhirPathNode.parse(json = json).getOrThrow())
}
