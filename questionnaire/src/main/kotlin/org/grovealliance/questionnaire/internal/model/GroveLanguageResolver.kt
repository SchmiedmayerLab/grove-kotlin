//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

import org.grovealliance.core.foundation.LocaleProvider
import java.util.Locale

/**
 * Resolves the language a questionnaire is shown in for the current locale.
 */
internal interface GroveLanguageResolver {
    /**
     * The language to show [questionnaire] in: an exact match of the locale, then one sharing its
     * primary language, then the base language; `null` when nothing is known.
     */
    fun renderingLanguage(questionnaire: GroveQuestionnaire): String?

    /**
     * Whether [language] is the base language of [questionnaire].
     */
    fun isBaseLanguage(
        questionnaire: GroveQuestionnaire,
        language: String,
    ): Boolean
}

internal class GroveLanguageResolverImpl(
    private val localeProvider: LocaleProvider,
) : GroveLanguageResolver {

    override fun renderingLanguage(questionnaire: GroveQuestionnaire): String? {
        val locale = localeProvider.getCurrentLocale()
        val offered = listOfNotNull(questionnaire.metadata.language) + translationLanguages(questionnaire)
        return exactTags(locale).firstNotNullOfOrNull { tag -> offered.firstOrNull { it.equals(tag, ignoreCase = true) } }
            ?: offered.firstOrNull { primaryLanguage(it).equals(locale.language, ignoreCase = true) }
            ?: questionnaire.metadata.language
    }

    override fun isBaseLanguage(
        questionnaire: GroveQuestionnaire,
        language: String,
    ): Boolean = questionnaire.metadata.language?.equals(language, ignoreCase = true) == true

    private fun exactTags(locale: Locale): List<String> =
        listOfNotNull(locale.toLanguageTag(), locale.country.takeIf { it.isNotEmpty() }?.let { "${locale.language}-$it" })

    private fun primaryLanguage(tag: String): String = tag.substringBefore('-').substringBefore('_')

    private fun translationLanguages(questionnaire: GroveQuestionnaire): List<String> {
        val seen = listOfNotNull(questionnaire.metadata.language?.lowercase()).toMutableSet()
        return localizedTexts(questionnaire)
            .flatMap { it.translations.keys }
            .filter { seen.add(it.lowercase()) }
            .sorted()
    }

    private fun localizedTexts(questionnaire: GroveQuestionnaire): List<GroveLocalizedText> = with(questionnaire) {
        listOfNotNull(metadata.title, metadata.explainer, metadata.purpose) +
            sections.flatMap { section ->
                listOfNotNull(section.title, section.shortTitle) +
                    section.codes.mapNotNull { it.display } +
                    section.tasks.flatMap(::localizedTexts)
            }
    }

    private fun localizedTexts(task: GroveQuestionnaireTask): List<GroveLocalizedText> = with(task) {
        listOfNotNull(title, markdownText, prefix, shortTitle, subtitle, footer, media?.altText) +
            constraints.map { it.message } +
            codes.mapNotNull { it.display } +
            groupPath.flatMap { listOfNotNull(it.title, it.shortTitle) } +
            localizedTexts(kind)
    }

    private fun localizedTexts(kind: GroveTaskKind): List<GroveLocalizedText> = when (kind) {
        is GroveTaskKind.Instructional -> listOf(kind.text)
        is GroveTaskKind.Choice -> kind.options.flatMap { listOf(it.title, it.subtitle) } + listOfNotNull(kind.otherOptionLabel)
        is GroveTaskKind.Numeric -> listOf(kind.unit) + kind.unitOptions.map { it.display }
        is GroveTaskKind.YesNo, is GroveTaskKind.FreeText, is GroveTaskKind.DateTime, is GroveTaskKind.FileAttachment,
        is GroveTaskKind.Custom,
        -> emptyList()
    }
}
