//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path.internal

import org.grovealliance.fhir.path.FhirPathValue
import java.math.BigDecimal

/**
 * `toInteger`, `toDecimal`, `toBoolean` and `toString`: a value that does not convert yields an empty collection.
 */
internal class ConversionFunctions(
    private val coercion: Coercion,
) : FunctionGroup {

    private val range = DecimalRange()

    override fun evaluate(call: FunctionCall): List<FhirPathValue>? = when (call.name) {
        "toInteger" -> listOfNotNull(integer(value = coercion.singleton(values = call.input)))
        "toDecimal" -> listOfNotNull(decimal(value = coercion.singleton(values = call.input)))
        "toBoolean" -> listOfNotNull(boolean(value = coercion.singleton(values = call.input)))
        "toString" -> listOfNotNull(
            coercion.singleton(values = call.input)?.let { FhirPathValue.StringValue(value = text(value = it)) },
        )
        else -> null
    }

    private fun integer(value: FhirPathValue?): FhirPathValue? = when (value) {
        is FhirPathValue.IntegerValue -> value
        is FhirPathValue.StringValue -> value.value.toLongOrNull()?.let { FhirPathValue.IntegerValue(value = it) }
        is FhirPathValue.BooleanValue -> FhirPathValue.IntegerValue(value = if (value.value) 1 else 0)
        is FhirPathValue.DecimalValue -> value.value
            .takeIf { it.stripTrailingZeros().scale() <= 0 }
            ?.let { runCatching { it.longValueExact() }.getOrNull() }
            ?.let { FhirPathValue.IntegerValue(value = it) }
        else -> null
    }

    private fun decimal(value: FhirPathValue?): FhirPathValue? = when (value) {
        is FhirPathValue.IntegerValue -> FhirPathValue.DecimalValue(value = BigDecimal.valueOf(value.value))
        is FhirPathValue.DecimalValue -> value
        is FhirPathValue.StringValue -> value.value.toBigDecimalOrNull()
            ?.let { FhirPathValue.DecimalValue(value = it.stripTrailingZeros()) }
        is FhirPathValue.BooleanValue -> FhirPathValue.DecimalValue(value = if (value.value) BigDecimal.ONE else BigDecimal.ZERO)
        else -> null
    }

    private fun boolean(value: FhirPathValue?): FhirPathValue? = when {
        value is FhirPathValue.BooleanValue -> value
        value is FhirPathValue.StringValue && value.value.lowercase() in TRUE_STRINGS -> FhirPathValue.BooleanValue(value = true)
        value is FhirPathValue.StringValue && value.value.lowercase() in FALSE_STRINGS -> FhirPathValue.BooleanValue(value = false)
        value is FhirPathValue.IntegerValue && value.value == 1L -> FhirPathValue.BooleanValue(value = true)
        value is FhirPathValue.IntegerValue && value.value == 0L -> FhirPathValue.BooleanValue(value = false)
        else -> null
    }

    /**
     * The value as `toString()` writes it: numbers without trailing zeros, quantities with their quoted unit, dates
     * and times in the FHIR format without a zone, an unstated time part as zero.
     */
    private fun text(value: FhirPathValue): String = when (value) {
        is FhirPathValue.BooleanValue -> value.value.toString()
        is FhirPathValue.IntegerValue -> value.value.toString()
        is FhirPathValue.DecimalValue -> number(value = value.value)
        is FhirPathValue.StringValue -> value.value
        is FhirPathValue.Quantity -> "${number(value = value.value)} '${value.unit}'"
        is FhirPathValue.DateValue -> date(
            year = value.year,
            month = value.month,
            day = value.day,
        )
        is FhirPathValue.DateTimeValue -> date(
            year = value.year,
            month = value.month,
            day = value.day,
        ) + (value.hour?.let { "T" + time(hour = it, minute = value.minute, second = value.second) } ?: "")
        is FhirPathValue.TimeValue -> time(
            hour = value.hour,
            minute = value.minute,
            second = value.second,
        )
        is FhirPathValue.ObjectValue -> "[object]"
    }

    /**
     * Plain digits, or with an exponent beyond the [DecimalRange].
     */
    private fun number(value: BigDecimal): String = value.stripTrailingZeros().let {
        if (range.contains(value = it)) it.toPlainString() else it.toString()
    }

    private fun date(
        year: Int,
        month: Int?,
        day: Int?,
    ): String = "%04d".format(year) +
        (month?.let { "-%02d".format(it) + (day?.let { "-%02d".format(it) } ?: "") } ?: "")

    private fun time(
        hour: Int,
        minute: Int?,
        second: Int?,
    ): String = "%02d:%02d:%02d".format(hour, minute ?: 0, second ?: 0)

    private companion object {
        val TRUE_STRINGS = setOf("true", "t", "yes", "1")
        val FALSE_STRINGS = setOf("false", "f", "no", "0")
    }
}
