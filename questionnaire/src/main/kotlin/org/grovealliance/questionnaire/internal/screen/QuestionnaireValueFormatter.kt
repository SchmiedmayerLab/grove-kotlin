//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.screen

import org.grovealliance.core.foundation.LocaleProvider
import org.grovealliance.questionnaire.internal.model.GroveTemporalValue
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * Formats and reads the values a questionnaire shows, for the current locale.
 */
internal interface QuestionnaireValueFormatter {

    /**
     * [value] for reading, with grouping and up to ten decimal places.
     */
    fun number(value: Double): String

    /**
     * [value] for editing in a field: without grouping, with up to ten decimal places.
     */
    fun editableNumber(value: Double): String

    /**
     * The number typed as [text], with the locale's decimal separator or a dot; `null` when [text]
     * is not a number.
     */
    fun parseNumber(text: String): Double?

    /**
     * [value] as a medium date, a short time, or both.
     */
    fun temporal(value: GroveTemporalValue): String

    /**
     * [bytes] in B, kB or MB.
     */
    fun fileSize(bytes: Long): String
}

/**
 * Formats for the locale of [localeProvider], read each time a value is formatted.
 */
internal class QuestionnaireValueFormatterImpl(
    private val localeProvider: LocaleProvider,
) : QuestionnaireValueFormatter {

    override fun number(value: Double): String = numberFormat(grouping = true).format(value)

    override fun editableNumber(value: Double): String = numberFormat(grouping = false).format(value)

    override fun parseNumber(text: String): Double? {
        val separator = DecimalFormatSymbols.getInstance(localeProvider.getCurrentLocale()).decimalSeparator
        return text.trim()
            .replace(separator, '.')
            .takeIf(NUMBER::matches)
            ?.toDoubleOrNull()
            ?.takeIf(Double::isFinite)
    }

    override fun temporal(value: GroveTemporalValue): String {
        val locale = localeProvider.getCurrentLocale()
        return when (value) {
            is GroveTemporalValue.Date -> DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(value.date)
            is GroveTemporalValue.Time -> DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale).format(value.time)
            is GroveTemporalValue.DateTime -> DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
                .withLocale(locale)
                .format(value.dateTime)
        }
    }

    override fun fileSize(bytes: Long): String {
        val format = NumberFormat.getNumberInstance(localeProvider.getCurrentLocale()).apply { maximumFractionDigits = 1 }
        return when {
            bytes >= BYTES_PER_MB -> "${format.format(bytes.toDouble() / BYTES_PER_MB)} MB"
            bytes >= BYTES_PER_KB -> "${format.format(bytes.toDouble() / BYTES_PER_KB)} kB"
            else -> "${format.format(bytes)} B"
        }
    }

    private fun numberFormat(grouping: Boolean): NumberFormat = NumberFormat.getNumberInstance(localeProvider.getCurrentLocale()).apply {
        maximumFractionDigits = MAX_FRACTION_DIGITS
        isGroupingUsed = grouping
    }

    private companion object {
        const val MAX_FRACTION_DIGITS = 10
        val NUMBER = Regex("[+-]?(\\d+\\.?\\d*|\\.\\d+)")
        const val BYTES_PER_KB = 1_000L
        const val BYTES_PER_MB = 1_000_000L
    }
}
