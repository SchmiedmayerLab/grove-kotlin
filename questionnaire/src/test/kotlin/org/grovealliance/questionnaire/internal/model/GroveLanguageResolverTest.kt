//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

import com.google.common.truth.Truth.assertThat
import org.grovealliance.core.foundation.FakeLocaleProvider
import org.junit.Test
import java.util.Locale

class GroveLanguageResolverTest {
    private val localeProvider = FakeLocaleProvider()
    private val resolver = GroveLanguageResolverImpl(localeProvider = localeProvider)
    private val questionnaire = GroveQuestionnaireFixtures.create(
        metadata = GroveQuestionnaireMetadataFixtures.create(
            language = "en-US",
            title = GroveLocalizedTextFixtures.create(base = "Title", translations = mapOf("es-US" to "Título", "EN-us" to "Title")),
        ),
        sections = listOf(
            GroveQuestionnaireSectionFixtures.create(
                tasks = listOf(
                    GroveQuestionnaireTaskFixtures.create(
                        kind = GroveTaskKindFixtures.createInstructional(
                            text = GroveLocalizedTextFixtures.create(base = "Text", translations = mapOf("de" to "Text")),
                        ),
                    ),
                ),
            ),
        ),
    )

    @Test
    fun `an exact tag wins, then the primary language, then the base language`() {
        // when
        val languages = listOf("es-US", "es-MX", "de-CH", "fr-FR", "en-GB").map { tag ->
            localeProvider.setCurrentLocale(Locale.forLanguageTag(tag))
            resolver.renderingLanguage(questionnaire)
        }

        // then
        assertThat(languages).containsExactly("es-US", "es-US", "de", "en-US", "en-US").inOrder()
    }

    @Test
    fun `the rendering language follows the locale the app provides at the time`() {
        // given
        localeProvider.setCurrentLocale(Locale.forLanguageTag("de-DE"))
        val before = resolver.renderingLanguage(questionnaire)

        // when
        localeProvider.setCurrentLocale(Locale.forLanguageTag("es-US"))
        val after = resolver.renderingLanguage(questionnaire)

        // then
        assertThat(listOf(before, after)).containsExactly("de", "es-US").inOrder()
    }

    @Test
    fun `the base language is recognized ignoring case, and never when the questionnaire states none`() {
        // given
        val unstated = GroveQuestionnaireFixtures.create(metadata = GroveQuestionnaireMetadataFixtures.create(language = null))

        // when
        val results = listOf(
            resolver.isBaseLanguage(questionnaire, "EN-us"),
            resolver.isBaseLanguage(questionnaire, "es-US"),
            resolver.isBaseLanguage(unstated, "en-US"),
        )

        // then
        assertThat(results).containsExactly(true, false, false).inOrder()
    }

    @Test
    fun `without a base language or matching translation there is no rendering language`() {
        // given
        localeProvider.setCurrentLocale(Locale.forLanguageTag("fr-FR"))
        val unstated = GroveQuestionnaireFixtures.create(metadata = GroveQuestionnaireMetadataFixtures.create(language = null))

        // when
        val language = resolver.renderingLanguage(unstated)

        // then
        assertThat(language).isNull()
    }
}
