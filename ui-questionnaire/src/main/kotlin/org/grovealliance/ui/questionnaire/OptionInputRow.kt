//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.ui.questionnaire

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.grovealliance.ui.GroveCard
import org.grovealliance.ui.GroveInputFieldComposable
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.questionnaire.internal.MarkdownText
import org.grovealliance.ui.questionnaire.internal.OptionRowLayout
import org.grovealliance.ui.theme.Colors
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.TextStyles
import org.grovealliance.ui.theme.ThemePreviews

/**
 * An option carrying its own input field, which unfolds and takes focus while it is picked.
 */
data class OptionInputRow(
    val title: StringResource,
    val placeholder: StringResource,
    val mark: OptionRow.Mark,
    val isSelected: StateFlow<Boolean>,
    val text: StateFlow<String>,
    val onClick: () -> Unit,
    val onTextChange: (String) -> Unit,
) : QuestionRow {

    @Composable
    override fun Content(modifier: Modifier) {
        val selected by isSelected.collectAsStateWithLifecycle()
        val focusRequester = remember { FocusRequester() }
        var wasSelected by remember { mutableStateOf(selected) }

        LaunchedEffect(selected) {
            if (selected && !wasSelected) focusRequester.requestFocus()
            wasSelected = selected
        }

        Column(modifier = modifier.fillMaxWidth()) {
            OptionRowLayout(
                mark = mark,
                selected = selected,
                onClick = onClick,
            ) {
                MarkdownText(
                    modifier = Modifier.weight(1f),
                    text = title.text(),
                    style = TextStyles.bodyLarge,
                    color = Colors.onSurface,
                )
            }
            AnimatedVisibility(
                visible = selected,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Answer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = Spacings.medium,
                            end = Spacings.medium,
                            bottom = Spacings.small,
                        )
                        .focusRequester(focusRequester),
                )
            }
        }
    }

    @Composable
    private fun Answer(modifier: Modifier) {
        val answer by text.collectAsStateWithLifecycle()
        GroveInputFieldComposable(
            modifier = modifier,
            value = answer,
            placeholder = placeholder.text(),
            showBorder = false,
            containerColor = Colors.transparent,
            keyboardType = KeyboardType.Text,
            imeAction = ImeAction.Done,
            contentPaddingValues = PaddingValues(Spacings.zero),
            onValueChanged = onTextChange,
        )
    }
}

private class OptionInputRowPreviewProvider : PreviewParameterProvider<OptionInputRow> {
    private val base = OptionInputRow(
        title = StringResource("Other"),
        placeholder = StringResource("Your answer"),
        mark = OptionRow.Mark.Single,
        isSelected = MutableStateFlow(true),
        text = MutableStateFlow(""),
        onClick = {},
        onTextChange = {},
    )

    override val values = sequenceOf(
        base,
        base.copy(text = MutableStateFlow("Night shifts")),
        base.copy(isSelected = MutableStateFlow(false)),
        base.copy(
            mark = OptionRow.Mark.Multiple,
            text = MutableStateFlow("Asthma"),
        ),
    )
}

@ThemePreviews
@Composable
private fun Preview(
    @PreviewParameter(OptionInputRowPreviewProvider::class) content: OptionInputRow,
) {
    GroveTheme {
        GroveCard(modifier = Modifier.padding(Spacings.medium)) {
            content.Content()
        }
    }
}
