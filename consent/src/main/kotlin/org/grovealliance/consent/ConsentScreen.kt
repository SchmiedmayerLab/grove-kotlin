//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.consent

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import org.grovealliance.consent.internal.ConsentAction
import org.grovealliance.consent.internal.ConsentViewModel
import org.grovealliance.core.viewmodel.groveViewModel

/**
 * Displays the consent document that was configured via [consent] configuration and collects the signer's name and signature.
 *
 * [onConsent] is invoked with the completed [ConsentResponses] once the user submits the form.
 * It is a suspending callback, allowing callers to perform async work (e.g. persisting the
 * responses) before the screen considers consent finalised.
 *
 * [onFormChanged], when set, receives the form's [ConsentFormState] whenever the signer changes a
 * response, for example to offer sharing the form once it is complete. It is no longer called once
 * the screen leaves the composition.
 *
 * [form], when set, is shown instead of the configured document, signed with its own button.
 */
@Composable
fun ConsentScreen(
    onConsent: suspend (ConsentResponses) -> Unit,
    onFormChanged: ((ConsentFormState) -> Unit)? = null,
    form: ConsentForm? = null,
) {
    val viewModel = groveViewModel<ConsentViewModel>(
        key = form?.let { "${ConsentViewModel.FORM_KEY_PREFIX}${it.markdown.hashCode()}" },
    )
    val layout = viewModel.layout
    val currentOnConsent by rememberUpdatedState(onConsent)
    layout.Content(modifier = Modifier.fillMaxSize())

    LaunchedEffect(form) {
        layout.actionSink.push(ConsentAction.FormUpdated(form = form))
    }

    LaunchedEffect(onConsent) {
        layout.actionSink.push(ConsentAction.OnConsentGivenCallbackUpdated(currentOnConsent))
    }

    DisposableEffect(onFormChanged) {
        layout.actionSink.push(ConsentAction.OnFormChangedCallbackUpdated(onFormChanged))
        onDispose { layout.actionSink.push(ConsentAction.OnFormChangedCallbackUpdated(callback = null)) }
    }
}
