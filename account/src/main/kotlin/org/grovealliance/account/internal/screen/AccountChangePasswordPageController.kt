//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.account.internal.screen

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import org.grovealliance.account.AccountDetails
import org.grovealliance.account.AccountKeys
import org.grovealliance.account.AccountModifications
import org.grovealliance.account.AccountService
import org.grovealliance.account.PasswordKey
import org.grovealliance.account.fieldValidationRules
import org.grovealliance.resources.Strings
import org.grovealliance.ui.AsyncTextButton
import org.grovealliance.ui.ImageResource
import org.grovealliance.ui.MutableGroveScaffoldState
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.account.AccountChangePasswordLayout
import org.grovealliance.ui.showErrorToast

/**
 * Builds the account sheet page changing the user's password.
 *
 * Checks the new password against the configured rules and its confirmation, then submits it
 * through [AccountModificationController].
 */
internal class AccountChangePasswordPageController(
    private val accountService: AccountService,
    private val modificationController: AccountModificationController,
) {

    /**
     * The title of the page.
     */
    val title = StringResource(Strings.account_overview_change_password)

    /**
     * Builds the page.
     *
     * @param scaffoldState The sheet's scaffold, showing dialogs and toasts for the page.
     * @param onSaved Called once the new password is set.
     */
    fun buildPage(
        scaffoldState: MutableGroveScaffoldState,
        onSaved: () -> Unit,
    ): AccountSheet.Page {
        val requiresCurrentPassword = modificationController.requiresCurrentPassword(key = AccountKeys.password)
        val formState = MutableStateFlow(ChangePasswordFormState(currentPassword = if (requiresCurrentPassword) "" else null))
        return AccountSheet.Page(
            key = PAGE_KEY,
            layout = formState.map { state ->
                AccountChangePasswordLayout(
                    newPassword = state.newPassword,
                    confirmPassword = state.confirmPassword,
                    onNewPasswordChange = { value ->
                        formState.update { it.copy(newPassword = value, confirmError = null) }
                    },
                    onConfirmPasswordChange = { value ->
                        formState.update { it.copy(confirmPassword = value, confirmError = null) }
                    },
                    validationMessage = state.confirmError,
                    saveButton = AsyncTextButton(
                        title = StringResource(Strings.account_edit_save_button),
                        enabled = state.canSave,
                        action = {
                            submit(
                                formState = formState,
                                scaffoldState = scaffoldState,
                                onSaved = onSaved,
                            )
                        },
                    ),
                    icon = ImageResource(Icons.Default.Lock),
                    currentPassword = state.currentPassword?.let { password ->
                        modificationController.currentPasswordField(
                            value = password,
                            validationMessage = state.currentPasswordError,
                            onValueChange = { value ->
                                formState.update { it.copy(currentPassword = value, currentPasswordError = null) }
                            },
                        )
                    },
                )
            },
        )
    }

    private suspend fun submit(
        formState: MutableStateFlow<ChangePasswordFormState>,
        scaffoldState: MutableGroveScaffoldState,
        onSaved: () -> Unit,
    ) {
        val state = formState.value
        val newPassword = state.newPassword

        val ruleError = accountService.configuration
            .fieldValidationRules(PasswordKey::class)
            ?.firstNotNullOfOrNull { it.validate(newPassword)?.message }

        if (ruleError != null) {
            formState.update { it.copy(confirmError = ruleError) }
            return
        }

        if (newPassword != state.confirmPassword) {
            formState.update {
                it.copy(confirmError = StringResource(Strings.account_change_password_no_match))
            }
            return
        }

        val modifiedDetails = AccountDetails()
        modifiedDetails[AccountKeys.password::class] = newPassword

        val failureMessage = StringResource(Strings.account_change_password_failed)
        val modifications = AccountModifications(modifiedDetails = modifiedDetails).getOrNull() ?: run {
            scaffoldState.showErrorToast(message = failureMessage)
            return
        }
        val outcome = modificationController.apply(
            modifications = modifications,
            currentPassword = state.currentPassword,
            scaffoldState = scaffoldState,
            failureMessage = failureMessage,
        )
        when (outcome) {
            AccountModificationController.Outcome.Applied -> onSaved()
            AccountModificationController.Outcome.Failed -> Unit
            is AccountModificationController.Outcome.CurrentPasswordRejected ->
                formState.update { it.copy(currentPasswordError = outcome.message) }
        }
    }

    /**
     * The form in progress; [currentPassword] is `null` when the change needs no confirmation.
     */
    private data class ChangePasswordFormState(
        val currentPassword: String?,
        val newPassword: String = "",
        val confirmPassword: String = "",
        val confirmError: StringResource? = null,
        val currentPasswordError: StringResource? = null,
    ) {
        val canSave: Boolean
            get() = newPassword.isNotEmpty() && confirmPassword.isNotEmpty() && currentPassword?.isNotEmpty() != false
    }

    private companion object {
        const val PAGE_KEY = "change-password"
    }
}
