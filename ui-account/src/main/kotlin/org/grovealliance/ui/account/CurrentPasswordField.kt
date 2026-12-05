//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.ui.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.theme.Colors
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.TextStyles
import org.grovealliance.ui.theme.ThemePreviews
import org.grovealliance.ui.theme.bold

/**
 * A field asking for the user's current password, which confirms their identity before a
 * security-sensitive change such as a new email address or password.
 *
 * @param label Title shown above the field.
 * @param value The password typed so far.
 * @param onValueChange Called when the user changes the password.
 * @param validationMessage Inline error shown below the field, such as for a wrong password, or
 *   `null` when there is none.
 */
data class CurrentPasswordField(
    val label: StringResource,
    val value: String,
    val onValueChange: (String) -> Unit,
    val validationMessage: StringResource?,
) : ComposableContent {

    private val entry = StringDataEntry(
        placeholder = label,
        hideContent = true,
    )

    @Composable
    override fun Content(modifier: Modifier) {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(Spacings.small),
        ) {
            Text(
                modifier = Modifier.padding(top = Spacings.small),
                text = label.text(),
                style = TextStyles.bodyMedium.bold(),
            )
            entry.Content(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth(),
            )
            validationMessage?.let {
                Text(
                    text = it.text(),
                    color = Colors.error,
                    style = TextStyles.bodySmall,
                )
            }
        }
    }
}

private class CurrentPasswordFieldPreviewProvider : PreviewParameterProvider<CurrentPasswordField> {
    private val base = CurrentPasswordField(
        label = StringResource("Current Password"),
        value = "",
        onValueChange = {},
        validationMessage = null,
    )

    override val values = sequenceOf(
        base,
        base.copy(
            value = "password",
            validationMessage = StringResource("Please verify that your email and password are correct."),
        ),
    )
}

@ThemePreviews
@Composable
private fun Preview(@PreviewParameter(CurrentPasswordFieldPreviewProvider::class) field: CurrentPasswordField) {
    GroveTheme { field.Content(modifier = Modifier.fillMaxWidth().padding(Spacings.medium)) }
}
