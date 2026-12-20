//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.account.firebase

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import org.grovealliance.account.LocalizedAccountError
import org.grovealliance.resources.Strings
import org.grovealliance.ui.StringResource

/**
 * Errors that can occur during Firebase account operations.
 *
 * Each error carries a [failureMessage] that account screens show to the user.
 */
sealed class FirebaseAccountError : Exception(), LocalizedAccountError {

    /**
     * No user is currently signed in, but an operation requiring authentication was attempted.
     */
    class NotSignedIn : FirebaseAccountError() {
        override val failureMessage = StringResource(Strings.firebase_account_error_not_signed_in)
    }

    /**
     * The provided credentials are invalid, such as an incorrect password or malformed email address.
     */
    class InvalidCredentials : FirebaseAccountError() {
        override val failureMessage = StringResource(Strings.firebase_account_error_invalid_credentials)
    }

    /**
     * The provided password does not meet the security requirements defined by Firebase, such as minimum length or complexity.
     */
    class WeakPassword : FirebaseAccountError() {
        override val failureMessage = StringResource(Strings.firebase_account_error_weak_password)
    }

    /**
     * The email address provided is already associated with an existing account,
     * preventing the creation of a new account with the same email.
     */
    class EmailAlreadyInUse : FirebaseAccountError() {
        override val failureMessage = StringResource(Strings.firebase_account_error_email_already_in_use)
    }

    /**
     * No account exists corresponding to the provided credentials,
     * such as an email address that is not registered or a user ID that does not exist.
     */
    class UserNotFound : FirebaseAccountError() {
        override val failureMessage = StringResource(Strings.firebase_account_error_user_not_found)
    }

    /**
     * A network error occurred while attempting to communicate with Firebase, such as loss of connectivity or timeout.
     */
    class NetworkError : FirebaseAccountError() {
        override val failureMessage = StringResource(Strings.firebase_account_error_network)
    }

    /**
     * The attempted authentication method is not allowed or supported by the Firebase configuration.
     */
    class AuthenticationMethodNotAllowed : FirebaseAccountError() {
        override val failureMessage = StringResource(Strings.firebase_account_error_authentication_method_not_allowed)
    }

    /**
     * Authentication failed for an unspecified reason, such as an invalid token or expired session.
     */
    class AuthenticationFailed : FirebaseAccountError() {
        override val failureMessage = StringResource(Strings.firebase_account_error_authentication_failed)
    }

    /**
     * The operation changes security-sensitive details, such as the email address or password, and
     * Firebase requires the user to have signed in recently for it.
     */
    class RequiresRecentLogin : FirebaseAccountError() {
        override val failureMessage = StringResource(Strings.firebase_account_error_requires_recent_login)
    }

    /**
     * An unknown error occurred during a Firebase account operation that does not fit into the other defined categories.
     */
    data class Unknown(override val cause: Throwable) : FirebaseAccountError() {
        override val failureMessage = StringResource(Strings.firebase_account_error_unknown)
    }

    internal companion object {

        /**
         * Maps a generic [Throwable] to a specific [FirebaseAccountError] based on its type and properties.
         */
        fun from(throwable: Throwable): FirebaseAccountError = when (throwable) {
            is FirebaseAccountError -> throwable
            is FirebaseNetworkException -> NetworkError()
            is FirebaseAuthException -> from(exception = throwable)
            else -> Unknown(throwable)
        }

        private fun from(exception: FirebaseAuthException): FirebaseAccountError = when (exception.errorCode) {
            "ERROR_INVALID_CREDENTIAL",
            "ERROR_WRONG_PASSWORD",
            "ERROR_INVALID_EMAIL",
            -> InvalidCredentials()

            "ERROR_WEAK_PASSWORD" -> WeakPassword()
            "ERROR_EMAIL_ALREADY_IN_USE" -> EmailAlreadyInUse()
            "ERROR_USER_NOT_FOUND" -> UserNotFound()
            "ERROR_REQUIRES_RECENT_LOGIN" -> RequiresRecentLogin()
            "ERROR_NETWORK_REQUEST_FAILED" -> NetworkError()
            else -> Unknown(exception)
        }
    }
}
