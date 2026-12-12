//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

/**
 * A text of the questionnaire in its [base] language and its [translations], by language tag.
 */
internal data class GroveLocalizedText(
    val base: String,
    val translations: Map<String, String>,
) {

    /**
     * Whether the base text is empty.
     */
    val isEmpty: Boolean
        get() = base.isEmpty()

    /**
     * The text in [language], or the base text when there is no translation into it.
     */
    fun resolved(language: String?): String {
        if (language == null) return base
        return translations[language]
            ?: translations.entries.firstOrNull { it.key.equals(language, ignoreCase = true) }?.value
            ?: base
    }

    companion object {
        val Empty = GroveLocalizedText(base = "", translations = emptyMap())

        /**
         * The [texts] joined with [separator], in every language any of them is translated into.
         */
        fun joined(
            texts: List<GroveLocalizedText>,
            separator: String,
        ): GroveLocalizedText = GroveLocalizedText(
            base = texts.joinToString(separator) { it.base },
            translations = texts.flatMap { it.translations.keys }.toSet().associateWith { language ->
                texts.joinToString(separator) { it.resolved(language) }
            },
        )
    }
}
