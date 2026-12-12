//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.ui.questionnaire

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import org.grovealliance.ui.AsyncTextButton
import org.grovealliance.ui.DialogComposableContent
import org.grovealliance.ui.GroveAlertDialog
import org.grovealliance.ui.GroveIconButtonComposable
import org.grovealliance.ui.ImageResource
import org.grovealliance.ui.LocalDialogDismiss
import org.grovealliance.ui.OnActionVoid
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.theme.Colors
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Sizes
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.TextStyles
import org.grovealliance.ui.theme.ThemePreviews
import org.grovealliance.ui.theme.medium

/**
 * A centered dialog offering a filled [primaryButton], if any, above the [secondaryButton], and a
 * close button in its corner that keeps the questionnaire open. Any button closes the dialog before
 * running its action; a destructive one is drawn in the error colour.
 *
 * @param description what the close button does, for accessibility services
 */
data class QuestionnaireExitDialog(
    val title: StringResource,
    val message: StringResource,
    val description: StringResource,
    val primaryButton: GroveAlertDialog.Button?,
    val secondaryButton: GroveAlertDialog.Button,
    override val onDismiss: OnActionVoid = {},
) : DialogComposableContent {

    @Composable
    override fun Content(modifier: Modifier) {
        val dismiss = LocalDialogDismiss.current ?: onDismiss
        Box(modifier = modifier) {
            Column(
                modifier = Modifier.padding(Spacings.large),
                verticalArrangement = Arrangement.spacedBy(Spacings.large),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacings.small),
                ) {
                    Text(
                        modifier = Modifier.padding(horizontal = Spacings.small + Sizes.Icon.medium - Spacings.large),
                        text = title.text(),
                        style = TextStyles.titleLarge.medium(),
                        color = Colors.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = message.text(),
                        style = TextStyles.bodyLarge,
                        color = Colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(Spacings.small)) {
                    primaryButton?.let { button ->
                        AsyncTextButton(
                            text = button.title.text(),
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = button.color(),
                            textColor = when (button.style) {
                                GroveAlertDialog.Button.Style.Default -> Colors.onPrimary
                                GroveAlertDialog.Button.Style.Destructive -> Colors.onError
                            },
                            onClick = {
                                dismiss()
                                button.action()
                            },
                        )
                    }
                    AsyncTextButton(
                        text = secondaryButton.title.text(),
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = Colors.transparent,
                        textColor = secondaryButton.color(),
                        onClick = {
                            dismiss()
                            secondaryButton.action()
                        },
                    )
                }
            }
            GroveIconButtonComposable(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(Spacings.small),
                image = ImageResource(
                    image = Icons.Default.Close,
                    contentDescription = description,
                    tint = { Colors.onSurfaceVariant },
                ),
                onClick = dismiss,
            )
        }
    }

    @Composable
    private fun GroveAlertDialog.Button.color(): Color = when (style) {
        GroveAlertDialog.Button.Style.Default -> Colors.primary
        GroveAlertDialog.Button.Style.Destructive -> Colors.error
    }
}

private class QuestionnaireExitDialogPreviewProvider : PreviewParameterProvider<QuestionnaireExitDialog> {
    private val discard = GroveAlertDialog.Button(
        title = StringResource("Discard Answers"),
        style = GroveAlertDialog.Button.Style.Destructive,
        action = {},
    )
    private val base = QuestionnaireExitDialog(
        title = StringResource("You've answered all required questions."),
        message = StringResource("Would you like to submit them now?"),
        description = StringResource("Keep Answering"),
        primaryButton = GroveAlertDialog.Button(title = StringResource("Submit Answers"), action = {}),
        secondaryButton = discard,
    )
    override val values = sequenceOf(
        base,
        base.copy(
            title = StringResource("Your answers won't be saved."),
            message = StringResource("You've answered 3 of 12 questions."),
            primaryButton = null,
        ),
    )
}

@ThemePreviews
@Composable
private fun Preview(
    @PreviewParameter(QuestionnaireExitDialogPreviewProvider::class) dialog: QuestionnaireExitDialog,
) {
    GroveTheme { dialog.Dialog(modifier = Modifier) }
}
