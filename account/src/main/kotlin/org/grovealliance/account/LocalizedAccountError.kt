//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.account

import org.grovealliance.ui.StringResource

/**
 * A failed account operation that can explain itself to the user.
 *
 * Account screens show [failureMessage] instead of a generic failure text whenever an
 * [AccountService] operation fails with an error implementing this interface.
 */
interface LocalizedAccountError {

    /**
     * What went wrong, and what the user can do about it, as a sentence ready to show.
     */
    val failureMessage: StringResource
}
