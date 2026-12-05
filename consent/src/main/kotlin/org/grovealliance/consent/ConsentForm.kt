//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.consent

import org.grovealliance.ui.StringResource

/**
 * A form that [ConsentScreen] shows instead of the configured consent document, such as a form
 * recording a withdrawal.
 *
 * @property markdown the form, in the consent document format
 * @property submitTitle the title of the button that signs the form
 * @property isSubmitDestructive whether signing ends something, which draws the button in the
 *   error colour
 */
data class ConsentForm(
    val markdown: String,
    val submitTitle: StringResource,
    val isSubmitDestructive: Boolean,
)
