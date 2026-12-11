//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.ui.questionnaire.internal

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import org.grovealliance.markdown.rememberMarkdownAnnotatedString

/**
 * Shows [text] with inline markdown applied, keeping line breaks.
 */
@Composable
internal fun MarkdownText(
    modifier: Modifier = Modifier,
    text: String,
    style: TextStyle,
    color: Color,
) {
    Text(
        modifier = modifier,
        text = rememberMarkdownAnnotatedString(text = text),
        style = style,
        color = color,
    )
}
