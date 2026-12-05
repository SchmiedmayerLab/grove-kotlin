//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.account.internal.screen

import org.grovealliance.account.AccountModifications
import org.grovealliance.account.AccountReauthentication
import org.grovealliance.account.AccountService
import org.grovealliance.account.AnyAccountKey
import org.grovealliance.account.LocalizedAccountError
import org.grovealliance.resources.Strings
import org.grovealliance.ui.MutableGroveScaffoldState
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.account.CurrentPasswordField
import org.grovealliance.ui.showErrorToast

/**
 * Applies the modifications made on an account sheet page.
 *
 * When the [AccountService] is an [AccountReauthentication] that guards a key, the page asks for
 * the current password next to it, and the user is confirmed with that password before the change
 * is applied. Failures are explained by a [LocalizedAccountError] when the service provides one: a
 * rejected password below the field, any other failure as an error toast.
 */
internal class AccountModificationController(
    private val accountService: AccountService,
) {

    /**
     * Whether changing [key] needs the user's current password.
     */
    fun requiresCurrentPassword(key: AnyAccountKey): Boolean =
        (accountService as? AccountReauthentication)?.requiresReauthentication(key = key) == true

    /**
     * The field asking for the current password, showing [value] and [validationMessage].
     */
    fun currentPasswordField(
        value: String,
        validationMessage: StringResource?,
        onValueChange: (String) -> Unit,
    ) = CurrentPasswordField(
        label = StringResource(Strings.account_current_password),
        value = value,
        onValueChange = onValueChange,
        validationMessage = validationMessage,
    )

    /**
     * Applies [modifications], first confirming the user with [currentPassword] when it is given,
     * and shows toasts on [scaffoldState].
     *
     * @param failureMessage Shown when the operation fails without explaining itself.
     */
    suspend fun apply(
        modifications: AccountModifications,
        currentPassword: String?,
        scaffoldState: MutableGroveScaffoldState,
        failureMessage: StringResource,
    ): Outcome {
        val reauthentication = accountService as? AccountReauthentication
        if (currentPassword != null && reauthentication != null) {
            reauthentication.reauthenticate(password = currentPassword).exceptionOrNull()?.let { error ->
                return Outcome.CurrentPasswordRejected(message = message(error = error, fallback = failureMessage))
            }
        }
        return accountService.updateAccountDetails(modifications = modifications).fold(
            onSuccess = { Outcome.Applied },
            onFailure = { error ->
                scaffoldState.showErrorToast(message = message(error = error, fallback = failureMessage))
                Outcome.Failed
            },
        )
    }

    private fun message(error: Throwable, fallback: StringResource) =
        (error as? LocalizedAccountError)?.failureMessage ?: fallback

    /**
     * How applying the modifications ended.
     */
    sealed interface Outcome {

        /**
         * The modifications were applied.
         */
        data object Applied : Outcome

        /**
         * The modifications failed; an error toast says why.
         */
        data object Failed : Outcome

        /**
         * The current password was not accepted, so nothing was changed; [message] belongs below
         * the password field.
         */
        data class CurrentPasswordRejected(val message: StringResource) : Outcome
    }
}
