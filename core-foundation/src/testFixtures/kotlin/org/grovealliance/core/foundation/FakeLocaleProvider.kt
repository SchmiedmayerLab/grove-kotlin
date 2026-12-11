//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.core.foundation

import java.util.Locale

/**
 * A [LocaleProvider] answering with the locales set, US English until then.
 */
class FakeLocaleProvider : LocaleProvider {
    private var systemLocale: Locale = Locale.US
    private var currentLocale: Locale = Locale.US

    /**
     * Makes [locale] the device's locale.
     */
    fun setSystemLocale(locale: Locale) {
        systemLocale = locale
    }

    /**
     * Makes [locale] the locale content is presented in.
     */
    fun setCurrentLocale(locale: Locale) {
        currentLocale = locale
    }

    override fun getSystemLocale(): Locale = systemLocale
    override fun getCurrentLocale(): Locale = currentLocale
}
