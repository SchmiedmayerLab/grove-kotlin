//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.ui.questionnaire

import androidx.compose.ui.Modifier
import org.grovealliance.testing.screenshot.ScreenshotTest
import org.grovealliance.ui.GroveAlertDialog
import org.grovealliance.ui.StringResource
import org.junit.Test

class QuestionnaireExitDialogScreenshotTest : ScreenshotTest() {
    private val discard = GroveAlertDialog.Button(
        title = StringResource("Discard Answers"),
        style = GroveAlertDialog.Button.Style.Destructive,
        action = {},
    )

    @Test
    fun `QuestionnaireExitDialog offering to submit or discard`() {
        screenshot(
            QuestionnaireExitDialog(
                title = StringResource("You've answered all required questions."),
                message = StringResource("Would you like to submit them now?"),
                description = StringResource("Keep Answering"),
                primaryButton = GroveAlertDialog.Button(title = StringResource("Submit Answers"), action = {}),
                secondaryButton = discard,
            ),
        )
    }

    @Test
    fun `QuestionnaireExitDialog offering only to discard`() {
        screenshot(
            QuestionnaireExitDialog(
                title = StringResource("Your answers won't be saved."),
                message = StringResource("You've answered 3 of 12 questions."),
                description = StringResource("Keep Answering"),
                primaryButton = null,
                secondaryButton = discard,
            ),
        )
    }

    private fun screenshot(dialog: QuestionnaireExitDialog) {
        screenshot {
            dialog.Dialog(modifier = Modifier)
        }
    }
}
