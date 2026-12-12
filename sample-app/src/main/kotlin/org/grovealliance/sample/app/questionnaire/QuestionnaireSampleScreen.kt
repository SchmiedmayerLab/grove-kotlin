//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.sample.app.questionnaire

import androidx.compose.runtime.Composable
import org.grovealliance.core.viewmodel.groveViewModel

@Composable
fun QuestionnaireSampleScreen() {
    val viewModel = groveViewModel<QuestionnaireSampleViewModel>()
    viewModel.screen.Content()
}
