//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.core.foundation

import android.content.Context
import org.grovealliance.core.DefaultInitializer
import java.util.Locale

/**
 * Provides the locales content is presented in.
 *
 * Both default to the device's current default locale when none is registered.
 */
interface LocaleProvider {
    /**
     * Returns the device's locale.
     */
    fun getSystemLocale(): Locale

    /**
     * Returns the locale content is currently presented in, which may differ from the device's.
     */
    fun getCurrentLocale(): Locale

    /**
     * Creates the default [LocaleProvider], answering with the device's current default locale.
     */
    companion object : DefaultInitializer<LocaleProvider> {
        override fun create(context: Context): LocaleProvider = LocaleProviderImpl()
    }
}

internal class LocaleProviderImpl : LocaleProvider {
    override fun getSystemLocale(): Locale = Locale.getDefault()
    override fun getCurrentLocale(): Locale = Locale.getDefault()
}
