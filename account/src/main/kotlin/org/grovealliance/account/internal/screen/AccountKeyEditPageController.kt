//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.account.internal.screen

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import org.grovealliance.account.AccountDetails
import org.grovealliance.account.AccountKey
import org.grovealliance.account.AccountKeyType
import org.grovealliance.account.AccountModifications
import org.grovealliance.account.AccountService
import org.grovealliance.account.AnyAccountKey
import org.grovealliance.account.fieldValidationRules
import org.grovealliance.resources.Strings
import org.grovealliance.ui.AsyncTextButton
import org.grovealliance.ui.ImageResource
import org.grovealliance.ui.MutableGroveScaffoldState
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.account.AccountEditLayout
import org.grovealliance.ui.showErrorToast

/**
 * Builds the account sheet page editing a single account key.
 *
 * Handles field validation, change detection, and submitting the updated value through
 * [AccountModificationController]. Used by [AccountSheetController] when the user taps an
 * editable row in the account overview or in one of its pages.
 */
@Suppress("UNCHECKED_CAST")
internal class AccountKeyEditPageController(
    private val accountService: AccountService,
    private val modificationController: AccountModificationController,
) {

    /**
     * The title of the page editing [key].
     */
    fun title(key: AnyAccountKey): StringResource = accountService.displayName(key)

    /**
     * Builds the page editing [key], starting from [currentValue].
     *
     * @param scaffoldState The sheet's scaffold, showing dialogs and toasts for the page.
     * @param onSaved Called once the new value is stored.
     */
    fun buildPage(
        key: AnyAccountKey,
        currentValue: Any,
        scaffoldState: MutableGroveScaffoldState,
        onSaved: () -> Unit,
    ): AccountSheet.Page {
        val requiresCurrentPassword = modificationController.requiresCurrentPassword(key = key)
        val editValueState = MutableStateFlow(
            EditValueState(
                initialValue = currentValue,
                currentValue = currentValue,
                error = null,
                currentPassword = if (requiresCurrentPassword) "" else null,
                currentPasswordError = null,
            )
        )
        val typedKey = key as AccountKey<Any>
        return AccountSheet.Page(
            key = "$EDIT_PAGE_KEY_PREFIX${key.identifier}",
            layout = editValueState.map { state ->
                AccountEditLayout(
                    icon = ImageResource(Icons.Default.Edit),
                    title = title(key = key),
                    entryComposable = accountService.requireEntryComposable(typedKey),
                    value = state.currentValue,
                    validationMessage = state.error,
                    onValueChange = { newValue ->
                        editValueState.update { it.copy(currentValue = newValue, error = null) }
                    },
                    saveButton = AsyncTextButton(
                        title = StringResource(Strings.account_edit_save_button),
                        enabled = state.canSave,
                        action = {
                            submitEdit(
                                key = typedKey,
                                editValueState = editValueState,
                                scaffoldState = scaffoldState,
                                onSaved = onSaved,
                            )
                        },
                    ),
                    currentPassword = state.currentPassword?.let { password ->
                        modificationController.currentPasswordField(
                            value = password,
                            validationMessage = state.currentPasswordError,
                            onValueChange = { value ->
                                editValueState.update { it.copy(currentPassword = value, currentPasswordError = null) }
                            },
                        )
                    },
                )
            },
        )
    }

    private suspend fun submitEdit(
        key: AnyAccountKey,
        editValueState: MutableStateFlow<EditValueState>,
        scaffoldState: MutableGroveScaffoldState,
        onSaved: () -> Unit,
    ) {
        val value = editValueState.value.currentValue

        if (key.valueType == String::class && value is String) {
            val stringKeyType = key::class as AccountKeyType<String>
            val error = accountService.configuration
                .fieldValidationRules(stringKeyType)
                ?.firstNotNullOfOrNull { it.validate(value)?.message }
            if (error != null) {
                editValueState.update { it.copy(error = error) }
                return
            }
        }

        val modifiedDetails = AccountDetails()
        modifiedDetails.setAny(key::class, value)

        val modifications = AccountModifications(modifiedDetails = modifiedDetails).getOrNull() ?: run {
            scaffoldState.showErrorToast(message = StringResource(Strings.account_edit_failed))
            return
        }
        val outcome = modificationController.apply(
            modifications = modifications,
            currentPassword = editValueState.value.currentPassword,
            scaffoldState = scaffoldState,
            failureMessage = StringResource(Strings.account_edit_failed),
        )
        when (outcome) {
            AccountModificationController.Outcome.Applied -> onSaved()
            AccountModificationController.Outcome.Failed -> Unit
            is AccountModificationController.Outcome.CurrentPasswordRejected ->
                editValueState.update { it.copy(currentPasswordError = outcome.message) }
        }
    }

    /**
     * The edit in progress; [currentPassword] is `null` when the key needs no confirmation.
     */
    private data class EditValueState(
        val initialValue: Any,
        val currentValue: Any,
        val error: StringResource?,
        val currentPassword: String?,
        val currentPasswordError: StringResource?,
    ) {
        val canSave: Boolean get() = currentValue != initialValue && currentPassword?.isNotEmpty() != false
    }

    private companion object {
        const val EDIT_PAGE_KEY_PREFIX = "edit-"
    }
}
