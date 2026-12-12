//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.fhir

import dev.ohs.fhir.model.r4.CodeableConcept
import dev.ohs.fhir.model.r4.Decimal
import dev.ohs.fhir.model.r4.Expression
import dev.ohs.fhir.model.r4.Extension
import dev.ohs.fhir.model.r4.Integer
import org.grovealliance.foundation.orFailure
import java.math.BigDecimal
import dev.ohs.fhir.model.r4.Boolean as FhirBoolean
import dev.ohs.fhir.model.r4.String as FhirString

/**
 * Looks up FHIR extensions by URL and reads their plain values.
 */
internal class FhirExtensionReader {

    /**
     * The extensions among [extensions] with [url], in order.
     */
    fun all(
        extensions: List<Extension>,
        url: String,
    ): List<Extension> = extensions.filter { it.url == url }

    /**
     * The first extension among [extensions] with [url], or `null`.
     */
    fun first(
        extensions: List<Extension>,
        url: String,
    ): Extension? = extensions.firstOrNull { it.url == url }

    /**
     * The only extension among [extensions] with [url], or `null`; a failure when it is repeated.
     */
    fun unique(
        extensions: List<Extension>,
        url: String,
    ): Result<Extension?> {
        val matches = all(extensions, url)
        return if (matches.size > 1) {
            FhirMappingError.failure("Extension '$url' is repeated ${matches.size} times")
        } else {
            Result.success(matches.firstOrNull())
        }
    }

    /**
     * The sub-extension of [extension] with [url], or `null`.
     */
    fun sub(
        extension: Extension,
        url: String,
    ): Extension? = first(extension.extension, url)

    /**
     * The value of the first extension among [extensions] with [url], or `null`.
     */
    fun value(
        extensions: List<Extension>,
        url: String,
    ): Any? = valueOf(first(extensions, url))

    /**
     * The value [extension] carries, such as a [Coding][dev.ohs.fhir.model.r4.Coding], or `null`.
     */
    fun valueOf(extension: Extension?): Any? = extension?.value?.value

    /**
     * The string or code value of the first extension with [url], or `null`.
     */
    fun string(
        extensions: List<Extension>,
        url: String,
    ): String? = stringOf(value(extensions, url))

    /**
     * The boolean value of the first extension with [url], or `null`.
     */
    fun boolean(
        extensions: List<Extension>,
        url: String,
    ): Boolean? = (value(extensions, url) as? FhirBoolean)?.value

    /**
     * The whole-number value of the first extension with [url], or `null`.
     */
    fun int(
        extensions: List<Extension>,
        url: String,
    ): Int? = when (val value = value(extensions, url)) {
        is Integer -> value.value
        is Decimal -> decimalOf(value)
            ?.takeIf { it.stripTrailingZeros().scale() <= 0 && it.abs() <= BigDecimal.valueOf(Int.MAX_VALUE.toLong()) }
            ?.toInt()
        else -> null
    }

    /**
     * The first code of the first extension with [url], or `null`.
     */
    fun conceptCode(
        extensions: List<Extension>,
        url: String,
    ): String? = (value(extensions, url) as? CodeableConcept)?.coding?.firstOrNull()?.code?.value

    /**
     * The text of a string, code or markdown value, or `null` for other values.
     */
    fun stringOf(value: Any?): String? = (value as? FhirString)?.value

    /**
     * The number [value] holds, or `null` without one.
     */
    fun decimalOf(value: Decimal?): BigDecimal? = value?.value?.let { BigDecimal(it.toString()) }

    /**
     * The FHIRPath expression of the first extension with [url], or `null`; a failure when it holds
     * another kind of expression.
     */
    fun expression(
        extensions: List<Extension>,
        url: String,
    ): Result<String?> {
        val extension = first(extensions, url) ?: return Result.success(null)
        val expression = valueOf(extension) as? Expression
            ?: return FhirMappingError.failure("Extension '$url' must carry a valueExpression")
        return fhirPath(expression)
    }

    /**
     * The text of [expression]; a failure for another language than FHIRPath or without text.
     */
    fun fhirPath(expression: Expression): Result<String> = when {
        expression.language.code != FhirUrls.FHIRPATH ->
            FhirMappingError.failure("Unsupported expression language '${expression.language.code}', only text/fhirpath is supported")
        else -> expression.expression?.value.orFailure { FhirMappingError("Expression without text") }
    }
}
