//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path.internal

import org.grovealliance.fhir.path.FhirPathEvaluationError
import org.grovealliance.fhir.path.FhirPathValue
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * `abs`, `round`, `sum`, `min`, `max` and `avg`. The sum of an empty collection is `0`, so an unanswered scored
 * questionnaire totals zero.
 */
internal class MathFunctions(
    private val coercion: Coercion,
) : FunctionGroup {

    private val range = DecimalRange()

    override fun evaluate(call: FunctionCall): List<FhirPathValue>? = when (call.name) {
        "abs" -> listOfNotNull(abs(value = coercion.singleton(values = call.input)))
        "round" -> round(call = call)
        in AGGREGATES -> aggregate(call = call)
        else -> null
    }

    private fun abs(value: FhirPathValue?): FhirPathValue? = when (value) {
        is FhirPathValue.IntegerValue -> FhirPathValue.IntegerValue(
            value = runCatching { Math.absExact(value.value) }.getOrElse {
                throw FhirPathEvaluationError.TypeMismatch(detail = "Integer result out of range")
            },
        )
        is FhirPathValue.DecimalValue -> FhirPathValue.DecimalValue(value = value.value.abs())
        is FhirPathValue.Quantity -> value.copy(value = value.value.abs())
        else -> null
    }

    /**
     * The number rounded half away from zero to the given number of decimal places, `0` unless given, as a decimal.
     */
    private fun round(call: FunctionCall): List<FhirPathValue> {
        call.requireArguments(counts = 0..1)
        val value = coercion.singleton(values = call.input)?.decimalValue?.stripTrailingZeros() ?: return emptyList()
        val precision = if (call.argumentCount == 1) {
            (coercion.singleton(values = call.argument(index = 0)) as? FhirPathValue.IntegerValue)?.value
        } else {
            null
        } ?: 0
        return when {
            !range.contains(value = value) -> emptyList()
            precision >= value.scale() -> listOf(decimal(value = value))
            else -> listOf(decimal(value = value.setScale(precision.coerceAtLeast(-ROUNDING_LIMIT).toInt(), RoundingMode.HALF_UP)))
        }
    }

    /**
     * `sum`, `min`, `max` or `avg` of numbers: an integer when every input is an integer and the result is whole,
     * except for `avg`, which is always a decimal.
     */
    private fun aggregate(call: FunctionCall): List<FhirPathValue> {
        val numbers = call.input.map {
            it.decimalValue ?: throw FhirPathEvaluationError.TypeMismatch(detail = "${call.name}() over non-numeric value $it")
        }
        if (numbers.isEmpty()) {
            return if (call.name == SUM) listOf(FhirPathValue.IntegerValue(value = 0)) else emptyList()
        }
        if (call.name in SUMMING && !numbers.all { range.contains(value = it) }) return emptyList()
        val result = when (call.name) {
            SUM -> numbers.fold(BigDecimal.ZERO, BigDecimal::add)
            "min" -> numbers.min()
            "max" -> numbers.max()
            else -> numbers.fold(BigDecimal.ZERO, BigDecimal::add).divide(BigDecimal(numbers.size), MathContext.DECIMAL128)
        }
        val integer = result.takeIf { call.name != AVG && call.input.all { it is FhirPathValue.IntegerValue } }
            ?.let { runCatching { it.longValueExact() }.getOrNull() }
        return listOf(integer?.let { FhirPathValue.IntegerValue(value = it) } ?: decimal(value = result))
    }

    private fun decimal(value: BigDecimal) = FhirPathValue.DecimalValue(value = value.stripTrailingZeros())

    private companion object {
        const val SUM = "sum"
        const val AVG = "avg"
        val AGGREGATES = setOf(SUM, "min", "max", AVG)
        val SUMMING = setOf(SUM, AVG)
        const val ROUNDING_LIMIT = DecimalRange.MAX_EXPONENT + 2
    }
}
