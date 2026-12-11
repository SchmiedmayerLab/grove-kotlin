//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path.internal

import org.grovealliance.fhir.path.FhirPathEvaluationError
import org.grovealliance.fhir.path.FhirPathValue
import org.grovealliance.fhir.path.internal.grammar.FHIRPathParser
import java.math.BigDecimal

/**
 * Reads literals and quoted names as written in an expression.
 */
internal class Literals {

    private val temporals = TemporalParser()

    fun values(literal: FHIRPathParser.LiteralContext): List<FhirPathValue> = when (literal) {
        is FHIRPathParser.NullLiteralContext -> emptyList()
        is FHIRPathParser.BooleanLiteralContext -> listOf(FhirPathValue.BooleanValue(value = literal.text == "true"))
        is FHIRPathParser.StringLiteralContext -> listOf(FhirPathValue.StringValue(value = unquote(text = literal.text)))
        is FHIRPathParser.NumberLiteralContext -> listOf(number(text = literal.text))
        is FHIRPathParser.QuantityLiteralContext -> listOf(quantity(quantity = literal.quantity()))
        is FHIRPathParser.DateTimeLiteralContext, is FHIRPathParser.TimeLiteralContext -> listOf(
            temporals.parse(text = literal.text)
                ?: throw FhirPathEvaluationError.MalformedExpression(detail = "invalid date or time literal '${literal.text}'"),
        )
        else -> throw FhirPathEvaluationError.Unsupported(feature = "literal '${literal.text}'")
    }

    /**
     * [text] without its surrounding single quotes, backticks or double quotes, and with its escapes resolved. An
     * escape the language does not define is kept as written.
     */
    fun unquote(text: String): String {
        val quoted = text.length >= 2 && QUOTES.any { text.startsWith(it) && text.endsWith(it) }
        val inner = if (quoted) text.substring(1, text.length - 1) else text
        if ('\\' !in inner) return inner
        val unescaped = StringBuilder()
        val characters = inner.iterator()
        while (characters.hasNext()) {
            val character = characters.next()
            if (character != '\\' || !characters.hasNext()) {
                unescaped.append(character)
                continue
            }
            val escaped = characters.next()
            unescaped.append(ESCAPES[escaped] ?: "$character$escaped")
        }
        return unescaped.toString()
    }

    /**
     * A number literal: an [FhirPathValue.IntegerValue] when written without a decimal point and within a [Long],
     * otherwise a [FhirPathValue.DecimalValue].
     */
    private fun number(text: String): FhirPathValue = text.takeIf { '.' !in it }?.toLongOrNull()
        ?.let { FhirPathValue.IntegerValue(value = it) }
        ?: FhirPathValue.DecimalValue(value = BigDecimal(text).stripTrailingZeros())

    private fun quantity(quantity: FHIRPathParser.QuantityContext): FhirPathValue = FhirPathValue.Quantity(
        value = BigDecimal(quantity.NUMBER().text).stripTrailingZeros(),
        unit = quantity.unit()?.text?.let { unquote(text = it) } ?: "1",
    )

    private companion object {
        val QUOTES = listOf("'", "`", "\"")
        val ESCAPES = mapOf(
            '\'' to "'",
            '"' to "\"",
            '`' to "`",
            '/' to "/",
            '\\' to "\\",
            'r' to "\r",
            'n' to "\n",
            't' to "\t",
            'f' to "\u000C",
        )
    }
}
