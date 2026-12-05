//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.account

/**
 * An [AccountService] capability guarding security-sensitive changes, such as a new user id or
 * password, behind the signed-in user confirming their current password.
 *
 * Account screens ask for the current password next to any key that [requiresReauthentication],
 * and call [reauthenticate] with it before [AccountService.updateAccountDetails].
 */
interface AccountReauthentication {

    /**
     * Whether changing [key] requires the signed-in user to confirm their identity first.
     */
    fun requiresReauthentication(key: AnyAccountKey): Boolean

    /**
     * Confirms the signed-in user's identity with their current [password], allowing a following
     * [AccountService.updateAccountDetails] call to change keys that [requiresReauthentication].
     *
     * @return A [Result] indicating whether the user was confirmed; a failure for a wrong password
     *   or when no user is signed in.
     */
    suspend fun reauthenticate(password: String): Result<Unit>
}
