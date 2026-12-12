//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.ui.questionnaire

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.GroveCard
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.theme.Colors
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Sizes
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.TextStyles
import org.grovealliance.ui.theme.ThemePreviews

/**
 * Why a question keeps the page from continuing; folds away while [text] is `null`.
 */
data class QuestionMessage(
    val text: StateFlow<StringResource?>,
) : ComposableContent {

    @Composable
    override fun Content(modifier: Modifier) {
        val message by text.collectAsStateWithLifecycle()
        var lastMessage by remember { mutableStateOf(message) }
        LaunchedEffect(message) { message?.let { lastMessage = it } }
        val shown = message ?: lastMessage

        AnimatedVisibility(
            modifier = modifier,
            visible = message != null,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = Spacings.medium,
                        vertical = Spacings.small,
                    ),
                horizontalArrangement = Arrangement.spacedBy(Spacings.extraSmall),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.Error,
                    modifier = Modifier.size(Sizes.Icon.extraSmall),
                    tint = Colors.error,
                    contentDescription = null,
                )
                Text(
                    text = shown?.text().orEmpty(),
                    style = TextStyles.bodySmall,
                    color = Colors.error,
                )
            }
        }
    }
}

private class QuestionMessagePreviewProvider : PreviewParameterProvider<QuestionMessage> {
    private val base = QuestionMessage(
        text = MutableStateFlow(StringResource("Answer this question to continue")),
    )

    override val values = sequenceOf(
        base,
        base.copy(text = MutableStateFlow(StringResource("Must be at most 250"))),
    )
}

@ThemePreviews
@Composable
private fun Preview(
    @PreviewParameter(QuestionMessagePreviewProvider::class) content: QuestionMessage,
) {
    GroveTheme {
        GroveCard(modifier = Modifier.padding(Spacings.medium)) {
            content.Content()
        }
    }
}
