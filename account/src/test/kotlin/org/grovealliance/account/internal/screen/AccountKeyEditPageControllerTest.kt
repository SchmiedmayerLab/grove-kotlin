//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.account.internal.screen

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.grovealliance.account.AccountKeys
import org.grovealliance.account.FakeAccountService
import org.grovealliance.account.LocalizedAccountError
import org.grovealliance.account.PersonName
import org.grovealliance.ui.FakeMutableGroveScaffoldState
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.account.AccountEditLayout
import org.junit.Test

class AccountKeyEditPageControllerTest {
    private val accountService = FakeAccountService()
    private val scaffoldState = FakeMutableGroveScaffoldState()
    private val controller = AccountKeyEditPageController(
        accountService = accountService,
        modificationController = AccountModificationController(accountService = accountService),
    )
    private var savedCount = 0

    @Test
    fun `offers saving only once the value changed`() = runTest {
        // given
        val page = page()
        val initial = page.layout()

        // when
        initial.onValueChange(NEW_NAME)

        // then
        assertThat(initial.saveButton.enabled).isFalse()
        assertThat(page.layout().saveButton.enabled).isTrue()
    }

    @Test
    fun `stores the new value and reports it saved`() = runTest {
        // given
        val page = page()
        page.layout().onValueChange(NEW_NAME)

        // when
        page.layout().saveButton.action()

        // then
        assertThat(accountService.updates.single().modifiedDetails[AccountKeys.name::class]).isEqualTo(NEW_NAME)
        assertThat(savedCount).isEqualTo(1)
    }

    @Test
    fun `stays on the page when storing the value fails`() = runTest {
        // given
        accountService.setUpdateResult(result = Result.failure(IllegalStateException("offline")))
        val page = page()
        page.layout().onValueChange(NEW_NAME)

        // when
        page.layout().saveButton.action()

        // then
        assertThat(savedCount).isEqualTo(0)
        assertThat(scaffoldState.toasts).hasSize(1)
    }

    @Test
    fun `shows no current password field for a key the service does not guard`() = runTest {
        // when
        val layout = page().layout()

        // then
        assertThat(layout.currentPassword).isNull()
    }

    @Test
    fun `asks for the current password before saving a guarded key`() = runTest {
        // given
        accountService.setRequiresReauthentication(required = true)
        val page = page()
        page.layout().onValueChange(NEW_NAME)
        val withoutPassword = page.layout()

        // when
        withoutPassword.currentPassword?.onValueChange?.invoke(PASSWORD)

        // then
        assertThat(withoutPassword.currentPassword).isNotNull()
        assertThat(withoutPassword.saveButton.enabled).isFalse()
        assertThat(page.layout().saveButton.enabled).isTrue()
    }

    @Test
    fun `confirms the user with the typed current password, then saves`() = runTest {
        // given
        accountService.setRequiresReauthentication(required = true)
        val page = page()
        page.layout().onValueChange(NEW_NAME)
        page.layout().currentPassword?.onValueChange?.invoke(PASSWORD)

        // when
        page.layout().saveButton.action()

        // then
        assertThat(accountService.reauthentications).containsExactly(PASSWORD)
        assertThat(savedCount).isEqualTo(1)
    }

    @Test
    fun `shows a rejected current password below its field and keeps the page`() = runTest {
        // given
        accountService.setRequiresReauthentication(required = true)
        accountService.setReauthenticationResult(result = Result.failure(WrongPassword()))
        val page = page()
        page.layout().onValueChange(NEW_NAME)
        page.layout().currentPassword?.onValueChange?.invoke(PASSWORD)

        // when
        page.layout().saveButton.action()

        // then
        assertThat(page.layout().currentPassword?.validationMessage).isEqualTo(WRONG_PASSWORD_MESSAGE)
        assertThat(accountService.updates).isEmpty()
        assertThat(savedCount).isEqualTo(0)
    }

    private fun page() = controller.buildPage(
        key = AccountKeys.name,
        currentValue = PersonName(fullName = "Jane Doe"),
        scaffoldState = scaffoldState,
        onSaved = { savedCount++ },
    )

    @Suppress("UNCHECKED_CAST")
    private suspend fun AccountSheet.Page.layout() = layout.first() as AccountEditLayout<Any>

    private class WrongPassword : Exception(), LocalizedAccountError {
        override val failureMessage = WRONG_PASSWORD_MESSAGE
    }

    private companion object {
        const val PASSWORD = "current-password"
        val NEW_NAME = PersonName(fullName = "Jane Roe")
        val WRONG_PASSWORD_MESSAGE = StringResource("Please verify that your email and password are correct.")
    }
}
