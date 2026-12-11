//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.ui.questionnaire

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.progressSemantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.grovealliance.ui.ComposableContent
import org.grovealliance.ui.theme.Colors
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.ThemePreviews

/**
 * A thin full-width line filling as the questionnaire progresses.
 *
 * @param fraction from 0 to 1
 */
data class QuestionnaireProgressLine(
    val fraction: StateFlow<Float>,
) : ComposableContent {

    @Composable
    override fun Content(modifier: Modifier) {
        val target by fraction.collectAsStateWithLifecycle()
        val progress by animateFloatAsState(
            targetValue = target.coerceIn(0f, 1f),
            animationSpec = tween(durationMillis = ANIMATION_MILLIS),
            label = "QuestionnaireProgress",
        )

        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(HEIGHT)
                .progressSemantics(value = progress),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = progress)
                    .height(HEIGHT)
                    .background(Colors.primary),
            )
        }
    }

    private companion object {
        val HEIGHT = 2.dp
        const val ANIMATION_MILLIS = 400
    }
}

private class QuestionnaireProgressLinePreviewProvider : PreviewParameterProvider<QuestionnaireProgressLine> {
    private val base = QuestionnaireProgressLine(
        fraction = MutableStateFlow(1f / 2),
    )

    override val values = sequenceOf(
        base,
        base.copy(fraction = MutableStateFlow(0f)),
        base.copy(fraction = MutableStateFlow(1f)),
    )
}

@ThemePreviews
@Composable
private fun Preview(
    @PreviewParameter(QuestionnaireProgressLinePreviewProvider::class) content: QuestionnaireProgressLine,
) {
    GroveTheme { content.Content() }
}
