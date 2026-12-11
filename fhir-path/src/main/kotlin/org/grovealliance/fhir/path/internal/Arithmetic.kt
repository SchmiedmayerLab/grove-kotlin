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
 * The arithmetic operators: sign, `+`, `-`, `&`, `*`, `/`, `div` and `mod`. Integer results that leave the [Long]
 * range fail with [FhirPathEvaluationError.TypeMismatch]; division by zero yields an empty collection.
 */
internal class Arithmetic(
    private val coercion: Coercion,
) {

    private val calendar = CalendarArithmetic()
    private val range = DecimalRange()

    fun polarity(
        operator: String,
        values: List<FhirPathValue>,
    ): List<FhirPathValue> {
        if (operator != MINUS) return values
        return when (val value = coercion.singleton(values = values)) {
            null -> emptyList()
            is FhirPathValue.IntegerValue -> listOf(FhirPathValue.IntegerValue(value = exact { Math.negateExact(value.value) }))
            is FhirPathValue.DecimalValue -> listOf(decimal(value = value.value.negate()))
            is FhirPathValue.Quantity -> listOf(value.copy(value = value.value.negate()))
            else -> throw FhirPathEvaluationError.TypeMismatch(detail = "Cannot negate $value")
        }
    }

    fun additive(
        operator: String,
        lhs: List<FhirPathValue>,
        rhs: List<FhirPathValue>,
    ): List<FhirPathValue> {
        if (operator == AMPERSAND) {
            val lhsString = coercion.singleton(values = lhs)?.stringValue.orEmpty()
            val rhsString = coercion.singleton(values = rhs)?.stringValue.orEmpty()
            return listOf(FhirPathValue.StringValue(value = lhsString + rhsString))
        }
        val lhsValue = coercion.singleton(values = lhs)
        val rhsValue = coercion.singleton(values = rhs)
        return if (lhsValue == null || rhsValue == null || !range.containsAll(lhsValue, rhsValue)) {
            emptyList()
        } else {
            add(
                lhs = lhsValue,
                rhs = rhsValue,
                subtract = operator == MINUS,
                operator = operator,
            )
        }
    }

    /**
     * Applies `*`, `/`, `div` or `mod` to two single values.
     */
    fun multiplicative(
        operator: String,
        lhs: FhirPathValue,
        rhs: FhirPathValue,
    ): List<FhirPathValue> {
        if (lhs is FhirPathValue.IntegerValue && rhs is FhirPathValue.IntegerValue) {
            return multiplyIntegers(
                operator = operator,
                lhs = lhs.value,
                rhs = rhs.value,
            )
        }
        val lhsDecimal = lhs.decimalValue
        val rhsDecimal = rhs.decimalValue
        if (lhsDecimal == null || rhsDecimal == null) {
            throw FhirPathEvaluationError.TypeMismatch(detail = "Cannot apply '$operator' to $lhs and $rhs")
        }
        if (!range.containsAll(lhs, rhs)) return emptyList()
        return multiplyDecimals(
            operator = operator,
            lhs = lhsDecimal,
            rhs = rhsDecimal,
        )
    }

    private fun add(
        lhs: FhirPathValue,
        rhs: FhirPathValue,
        subtract: Boolean,
        operator: String,
    ): List<FhirPathValue> = when {
        lhs is FhirPathValue.StringValue && rhs is FhirPathValue.StringValue && !subtract ->
            listOf(FhirPathValue.StringValue(value = lhs.value + rhs.value))
        lhs is FhirPathValue.IntegerValue && rhs is FhirPathValue.IntegerValue -> listOf(
            FhirPathValue.IntegerValue(
                value = exact { if (subtract) Math.subtractExact(lhs.value, rhs.value) else Math.addExact(lhs.value, rhs.value) },
            ),
        )
        lhs.systemTypeName in TEMPORAL_TYPES -> listOf(
            calendar.add(
                temporal = lhs,
                duration = rhs,
                subtract = subtract,
                operator = operator,
            ),
        )
        lhs is FhirPathValue.Quantity && rhs is FhirPathValue.Quantity -> addQuantities(
            lhs = lhs,
            rhs = rhs,
            subtract = subtract,
        )
        else -> addDecimals(
            lhs = lhs,
            rhs = rhs,
            subtract = subtract,
            operator = operator,
        )
    }

    /**
     * The sum or difference of quantities in the same unit; an empty collection for different units.
     */
    private fun addQuantities(
        lhs: FhirPathValue.Quantity,
        rhs: FhirPathValue.Quantity,
        subtract: Boolean,
    ): List<FhirPathValue> = if (lhs.unit == rhs.unit) {
        listOf(lhs.copy(value = if (subtract) lhs.value - rhs.value else lhs.value + rhs.value))
    } else {
        emptyList()
    }

    private fun addDecimals(
        lhs: FhirPathValue,
        rhs: FhirPathValue,
        subtract: Boolean,
        operator: String,
    ): List<FhirPathValue> {
        val lhsDecimal = lhs.decimalValue
        val rhsDecimal = rhs.decimalValue
        if (lhsDecimal == null || rhsDecimal == null) {
            throw FhirPathEvaluationError.TypeMismatch(detail = "Cannot apply '$operator' to $lhs and $rhs")
        }
        return listOf(decimal(value = if (subtract) lhsDecimal - rhsDecimal else lhsDecimal + rhsDecimal))
    }

    private fun multiplyIntegers(
        operator: String,
        lhs: Long,
        rhs: Long,
    ): List<FhirPathValue> = when {
        operator == TIMES -> listOf(FhirPathValue.IntegerValue(value = exact { Math.multiplyExact(lhs, rhs) }))
        operator !in DIVISIONS -> throw FhirPathEvaluationError.Unsupported(feature = "operator '$operator'")
        rhs == 0L -> emptyList()
        operator == DIV -> listOf(FhirPathValue.IntegerValue(value = lhs / rhs))
        operator == MOD -> listOf(FhirPathValue.IntegerValue(value = lhs % rhs))
        else -> listOf(decimal(value = BigDecimal.valueOf(lhs).divide(BigDecimal.valueOf(rhs), MathContext.DECIMAL128)))
    }

    private fun multiplyDecimals(
        operator: String,
        lhs: BigDecimal,
        rhs: BigDecimal,
    ): List<FhirPathValue> = when {
        operator == TIMES -> listOf(decimal(value = lhs * rhs))
        operator !in DIVISIONS -> throw FhirPathEvaluationError.Unsupported(feature = "operator '$operator'")
        rhs.signum() == 0 -> emptyList()
        operator == DIV -> listOf(decimal(value = truncatedQuotient(lhs = lhs, rhs = rhs)))
        operator == MOD -> listOf(decimal(value = lhs - truncatedQuotient(lhs = lhs, rhs = rhs) * rhs))
        else -> listOf(decimal(value = lhs.divide(rhs, MathContext.DECIMAL128)))
    }

    /**
     * The quotient truncated toward zero, as `div` and `mod` define it.
     */
    private fun truncatedQuotient(
        lhs: BigDecimal,
        rhs: BigDecimal,
    ): BigDecimal = lhs.divide(rhs, 0, RoundingMode.DOWN)

    private fun decimal(value: BigDecimal) = FhirPathValue.DecimalValue(value = value.stripTrailingZeros())

    private fun exact(operation: () -> Long): Long = runCatching(operation).getOrElse {
        throw FhirPathEvaluationError.TypeMismatch(detail = "Integer result out of range")
    }

    private companion object {
        val TEMPORAL_TYPES = setOf("Date", "DateTime", "Time")
        const val MINUS = "-"
        const val AMPERSAND = "&"
        const val TIMES = "*"
        const val DIV = "div"
        const val MOD = "mod"
        val DIVISIONS = setOf("/", DIV, MOD)
    }
}
