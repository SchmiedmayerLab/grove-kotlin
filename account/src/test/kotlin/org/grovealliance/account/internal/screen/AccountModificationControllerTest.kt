//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.account.internal.screen

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.grovealliance.account.AccountDetails
import org.grovealliance.account.AccountKeys
import org.grovealliance.account.AccountModifications
import org.grovealliance.account.FakeAccountService
import org.grovealliance.account.LocalizedAccountError
import org.grovealliance.account.PersonName
import org.grovealliance.ui.FakeMutableGroveScaffoldState
import org.grovealliance.ui.StringResource
import org.junit.Test

class AccountModificationControllerTest {
    private val accountService = FakeAccountService()
    private val scaffoldState = FakeMutableGroveScaffoldState()
    private val controller = AccountModificationController(accountService = accountService)
    private val modifications = AccountModifications(
        modifiedDetails = AccountDetails().apply { this[AccountKeys.name::class] = PersonName(fullName = "Jane Doe") },
    ).getOrThrow()

    @Test
    fun `asks for the current password only for keys the service guards`() {
        // given
        val unguarded = controller.requiresCurrentPassword(key = AccountKeys.password)

        // when
        accountService.setRequiresReauthentication(required = true)

        // then
        assertThat(unguarded).isFalse()
        assertThat(controller.requiresCurrentPassword(key = AccountKeys.password)).isTrue()
    }

    @Test
    fun `applies the modifications without confirming the user when no password is given`() = runTest {
        // when
        val outcome = applyModifications(currentPassword = null)

        // then
        assertThat(outcome).isEqualTo(AccountModificationController.Outcome.Applied)
        assertThat(accountService.reauthentications).isEmpty()
        assertThat(accountService.updates).containsExactly(modifications)
    }

    @Test
    fun `confirms the user with the current password before applying the modifications`() = runTest {
        // when
        val outcome = applyModifications(currentPassword = PASSWORD)

        // then
        assertThat(outcome).isEqualTo(AccountModificationController.Outcome.Applied)
        assertThat(accountService.reauthentications).containsExactly(PASSWORD)
        assertThat(accountService.updates).containsExactly(modifications)
    }

    @Test
    fun `reports a rejected password for the field and applies nothing`() = runTest {
        // given
        accountService.setReauthenticationResult(result = Result.failure(LocalizedError()))

        // when
        val outcome = applyModifications(currentPassword = PASSWORD)

        // then
        assertThat(outcome).isEqualTo(AccountModificationController.Outcome.CurrentPasswordRejected(message = LOCALIZED_MESSAGE))
        assertThat(accountService.updates).isEmpty()
        assertThat(scaffoldState.toasts).isEmpty()
    }

    @Test
    fun `shows the message of a failure that explains itself`() = runTest {
        // given
        accountService.setUpdateResult(result = Result.failure(LocalizedError()))

        // when
        val outcome = applyModifications(currentPassword = null)

        // then
        assertThat(outcome).isEqualTo(AccountModificationController.Outcome.Failed)
        assertThat(scaffoldState.toasts).containsExactly(LOCALIZED_MESSAGE)
    }

    @Test
    fun `falls back to the generic message for any other failure`() = runTest {
        // given
        accountService.setUpdateResult(result = Result.failure(IllegalStateException("offline")))

        // when
        val outcome = applyModifications(currentPassword = null)

        // then
        assertThat(outcome).isEqualTo(AccountModificationController.Outcome.Failed)
        assertThat(scaffoldState.toasts).containsExactly(FAILURE_MESSAGE)
    }

    private suspend fun applyModifications(currentPassword: String?) = controller.apply(
        modifications = modifications,
        currentPassword = currentPassword,
        scaffoldState = scaffoldState,
        failureMessage = FAILURE_MESSAGE,
    )

    private class LocalizedError : Exception(), LocalizedAccountError {
        override val failureMessage = LOCALIZED_MESSAGE
    }

    private companion object {
        const val PASSWORD = "current-password"
        val FAILURE_MESSAGE = StringResource("Update failed.")
        val LOCALIZED_MESSAGE = StringResource("That password is not correct.")
    }
}
