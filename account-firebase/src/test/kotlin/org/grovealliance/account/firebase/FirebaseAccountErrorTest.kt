//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.account.firebase

import com.google.common.truth.Truth.assertThat
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import org.grovealliance.resources.Strings
import org.grovealliance.ui.StringResource
import org.junit.Test

class FirebaseAccountErrorTest {

    @Test
    fun `maps the recent-sign-in refusal to its own error`() {
        // when
        val error = FirebaseAccountError.from(throwable = authException(code = "ERROR_REQUIRES_RECENT_LOGIN"))

        // then
        assertThat(error).isInstanceOf(FirebaseAccountError.RequiresRecentLogin::class.java)
        assertThat(error.failureMessage).isEqualTo(StringResource(Strings.firebase_account_error_requires_recent_login))
    }

    @Test
    fun `explains an email address already in use`() {
        // when
        val error = FirebaseAccountError.from(throwable = authException(code = "ERROR_EMAIL_ALREADY_IN_USE"))

        // then
        assertThat(error).isInstanceOf(FirebaseAccountError.EmailAlreadyInUse::class.java)
        assertThat(error.failureMessage).isEqualTo(StringResource(Strings.firebase_account_error_email_already_in_use))
    }

    @Test
    fun `explains a wrong password`() {
        // when
        val error = FirebaseAccountError.from(throwable = authException(code = "ERROR_WRONG_PASSWORD"))

        // then
        assertThat(error).isInstanceOf(FirebaseAccountError.InvalidCredentials::class.java)
        assertThat(error.failureMessage).isEqualTo(StringResource(Strings.firebase_account_error_invalid_credentials))
    }

    @Test
    fun `recognises a lost connection`() {
        // when
        val error = FirebaseAccountError.from(throwable = FirebaseNetworkException("Unreachable host."))

        // then
        assertThat(error).isInstanceOf(FirebaseAccountError.NetworkError::class.java)
        assertThat(error.failureMessage).isEqualTo(StringResource(Strings.firebase_account_error_network))
    }

    @Test
    fun `explains a failure it cannot classify`() {
        // when
        val error = FirebaseAccountError.from(throwable = IllegalStateException("offline"))

        // then
        assertThat(error).isInstanceOf(FirebaseAccountError.Unknown::class.java)
        assertThat(error.failureMessage).isEqualTo(StringResource(Strings.firebase_account_error_unknown))
    }

    private fun authException(code: String) = FirebaseAuthException(code, "Refused by Firebase.")
}
