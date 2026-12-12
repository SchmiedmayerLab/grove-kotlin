//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path

import org.grovealliance.fhir.path.internal.TemporalParser
import java.math.BigDecimal
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.sign

/**
 * One item of a FHIRPath collection: a value of a FHIRPath system type, or a complex element kept as its node.
 */
sealed class FhirPathValue {

    /**
     * A `Boolean`.
     */
    data class BooleanValue(val value: Boolean) : FhirPathValue()

    /**
     * An `Integer`.
     */
    data class IntegerValue(val value: Long) : FhirPathValue()

    /**
     * A `Decimal`.
     */
    data class DecimalValue(val value: BigDecimal) : FhirPathValue()

    /**
     * A `String`.
     */
    data class StringValue(val value: String) : FhirPathValue()

    /**
     * A `Quantity`.
     *
     * @param unit the UCUM code, or the calendar duration such as `days`
     */
    data class Quantity(
        val value: BigDecimal,
        val unit: String,
    ) : FhirPathValue()

    /**
     * A `Date`, to the precision it states: a year, a month or a day.
     */
    data class DateValue(
        val year: Int,
        val month: Int? = null,
        val day: Int? = null,
    ) : FhirPathValue()

    /**
     * A `DateTime`, to the precision it states, from a year down to a second.
     *
     * @param zone the zone or offset the time is stated in; `null` when it states none
     */
    data class DateTimeValue(
        val year: Int,
        val month: Int? = null,
        val day: Int? = null,
        val hour: Int? = null,
        val minute: Int? = null,
        val second: Int? = null,
        val zone: ZoneId? = null,
    ) : FhirPathValue() {

        /**
         * The instant the value denotes, when it states a zone; unstated parts count from their start.
         */
        internal val instant: Instant?
            get() = zone?.let {
                runCatching {
                    ZonedDateTime.of(year, month ?: 1, day ?: 1, hour ?: 0, minute ?: 0, second ?: 0, 0, it).toInstant()
                }.getOrNull()
            }
    }

    /**
     * A `Time` of day, to the precision it states: an hour, a minute or a second.
     */
    data class TimeValue(
        val hour: Int,
        val minute: Int? = null,
        val second: Int? = null,
    ) : FhirPathValue()

    /**
     * A complex element, such as a `Coding` or a whole resource.
     */
    data class ObjectValue(val node: FhirPathNode) : FhirPathValue()

    /**
     * The value as a number: integers and decimals as themselves, quantities as their value.
     */
    internal val decimalValue: BigDecimal?
        get() = when (this) {
            is IntegerValue -> BigDecimal.valueOf(value)
            is DecimalValue -> value
            is Quantity -> value
            is BooleanValue, is StringValue, is DateValue, is DateTimeValue, is TimeValue, is ObjectValue -> null
        }

    internal val stringValue: String?
        get() = (this as? StringValue)?.value

    /**
     * The name of the FHIRPath system type the value belongs to; `null` for a complex element.
     */
    internal val systemTypeName: String?
        get() = when (this) {
            is BooleanValue -> "Boolean"
            is IntegerValue -> "Integer"
            is DecimalValue -> "Decimal"
            is StringValue -> "String"
            is Quantity -> "Quantity"
            is DateValue -> "Date"
            is DateTimeValue -> "DateTime"
            is TimeValue -> "Time"
            is ObjectValue -> null
        }

    /**
     * The value as a quantity: quantities as themselves, and `Quantity`-shaped elements (a numeric `value` with a
     * `code` or `unit`, otherwise the unit `1`) unwrapped.
     */
    internal val quantityValue: Quantity?
        get() = when (this) {
            is Quantity -> this
            is ObjectValue -> (node.children(name = "value").firstOrNull() as? FhirPathNode.NumberNode)?.let {
                Quantity(
                    value = it.value,
                    unit = node.stringMember(name = "code") ?: node.stringMember(name = "unit") ?: "1",
                )
            }
            is BooleanValue, is IntegerValue, is DecimalValue, is StringValue -> null
            is DateValue, is DateTimeValue, is TimeValue -> null
        }

    /**
     * The value as a date, date and time or time: those as themselves, and strings in the FHIR format of one parsed.
     */
    internal val temporalValue: FhirPathValue?
        get() = when (this) {
            is DateValue, is DateTimeValue, is TimeValue -> this
            is StringValue -> TemporalParser().parse(text = value)
            is BooleanValue, is IntegerValue, is DecimalValue, is Quantity, is ObjectValue -> null
        }

    /**
     * The element's member [name], when it is a single string.
     */
    internal fun singleStringMember(name: String): String? =
        ((this as? ObjectValue)?.node?.children(name = name)?.singleOrNull() as? FhirPathNode.StringNode)?.value

    /**
     * FHIRPath equality (`=`): [FhirPathBoolean.EMPTY] for quantities in different units, which are not converted,
     * and for dates and times that agree as far as both are stated but are stated to different precisions.
     */
    internal fun fhirEquals(other: FhirPathValue): FhirPathBoolean = when {
        this is BooleanValue && other is BooleanValue -> FhirPathBoolean.of(value = value == other.value)
        this is StringValue && other is StringValue -> FhirPathBoolean.of(value = value == other.value)
        this is ObjectValue && other is ObjectValue -> FhirPathBoolean.of(value = node == other.node)
        isTemporal || other.isTemporal -> temporalEquals(other = other)
        this is Quantity || other is Quantity -> quantityEquals(other = other)
        else -> {
            val lhs = decimalValue
            val rhs = other.decimalValue
            if (lhs != null && rhs != null) FhirPathBoolean.of(value = lhs.compareTo(rhs) == 0) else FhirPathBoolean.FALSE
        }
    }

    /**
     * FHIRPath ordering: negative, zero or positive as this value is below, equal to or above [other], or `null` for
     * quantities in different units and for dates and times stated to different precisions. Values of types that have
     * no order between them fail with [FhirPathEvaluationError.TypeMismatch].
     */
    internal fun fhirCompare(other: FhirPathValue): Int? {
        val lhsNumber = decimalValue.takeIf { quantityValue == null }
        val rhsNumber = other.decimalValue.takeIf { other.quantityValue == null }
        val lhsQuantity = quantityValue
        val rhsQuantity = other.quantityValue
        val lhsTemporal = temporalValue
        val rhsTemporal = other.temporalValue
        return when {
            lhsNumber != null && rhsNumber != null -> lhsNumber.compareTo(rhsNumber).sign
            this is StringValue && other is StringValue -> value.compareTo(other.value).sign
            lhsQuantity != null && rhsQuantity != null ->
                if (lhsQuantity.unit == rhsQuantity.unit) lhsQuantity.value.compareTo(rhsQuantity.value).sign else null
            lhsTemporal != null && rhsTemporal != null -> temporalCompare(lhs = lhsTemporal, rhs = rhsTemporal)
            else -> throw FhirPathEvaluationError.TypeMismatch(detail = "Cannot compare $this with $other")
        }
    }

    private val isTemporal: Boolean
        get() = this is DateValue || this is DateTimeValue || this is TimeValue

    private fun temporalEquals(other: FhirPathValue): FhirPathBoolean {
        val lhs = temporalValue
        val rhs = other.temporalValue
        if (lhs == null || rhs == null) return FhirPathBoolean.FALSE
        return temporalCompare(lhs = lhs, rhs = rhs)?.let { FhirPathBoolean.of(value = it == 0) } ?: FhirPathBoolean.EMPTY
    }

    /**
     * Two date-times that state a zone compare as instants; anything else compares part by part, from the most
     * significant, as far as both are stated, and is `null` when they agree that far but one states more.
     */
    private fun temporalCompare(
        lhs: FhirPathValue,
        rhs: FhirPathValue,
    ): Int? {
        val lhsInstant = (lhs as? DateTimeValue)?.instant
        val rhsInstant = (rhs as? DateTimeValue)?.instant
        if (lhsInstant != null && rhsInstant != null) return lhsInstant.compareTo(rhsInstant).sign
        val lhsParts = temporalParts(value = lhs)
        val rhsParts = temporalParts(value = rhs)
        if (lhsParts.isEmpty() || lhsParts.size != rhsParts.size) return null
        val differing = lhsParts.zip(rhsParts).firstOrNull { (lhsPart, rhsPart) -> lhsPart != rhsPart || lhsPart == null }
        return when {
            differing == null -> 0
            differing.first == null && differing.second == null -> 0
            differing.first == null || differing.second == null -> null
            else -> checkNotNull(differing.first).compareTo(checkNotNull(differing.second)).sign
        }
    }

    private fun temporalParts(value: FhirPathValue): List<Int?> = when (value) {
        is DateValue -> listOf(value.year, value.month, value.day, null, null, null)
        is DateTimeValue -> listOf(value.year, value.month, value.day, value.hour, value.minute, value.second)
        is TimeValue -> listOf(value.hour, value.minute, value.second)
        else -> emptyList()
    }

    private fun quantityEquals(other: FhirPathValue): FhirPathBoolean {
        val lhs = quantityValue
        val rhs = other.quantityValue
        return when {
            lhs == null || rhs == null -> FhirPathBoolean.FALSE
            lhs.unit != rhs.unit -> FhirPathBoolean.EMPTY
            else -> FhirPathBoolean.of(value = lhs.value.compareTo(rhs.value) == 0)
        }
    }

    companion object {

        /**
         * Promotes a node to a value: booleans, numbers and strings become system values, everything else stays a
         * node. A whole number that fits a [Long] is an [IntegerValue], any other number a [DecimalValue].
         */
        fun from(node: FhirPathNode): FhirPathValue = when (node) {
            is FhirPathNode.BooleanNode -> BooleanValue(value = node.value)
            is FhirPathNode.NumberNode -> node.value.integerOrNull()?.let { IntegerValue(value = it) }
                ?: DecimalValue(value = node.value)
            is FhirPathNode.StringNode -> StringValue(value = node.value)
            is FhirPathNode.ObjectNode, is FhirPathNode.ArrayNode, FhirPathNode.NullNode -> ObjectValue(node = node)
        }

        private fun BigDecimal.integerOrNull(): Long? =
            if (stripTrailingZeros().scale() <= 0) runCatching { longValueExact() }.getOrNull() else null
    }
}
