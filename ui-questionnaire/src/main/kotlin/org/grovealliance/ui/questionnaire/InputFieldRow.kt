//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.ui.questionnaire

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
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
import org.grovealliance.ui.questionnaire.internal.AnswerMenu
import org.grovealliance.ui.questionnaire.internal.QuestionRowLayout
import org.grovealliance.ui.theme.Colors
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.TextStyles
import org.grovealliance.ui.theme.ThemePreviews

/**
 * A single-line input field with an optional trailing [suffix].
 *
 * @param hasNextField whether the keyboard offers to move on to a later field instead of finishing
 * @param onDone called when typing is finished from the keyboard, which closes it
 */
data class InputFieldRow(
    val value: StateFlow<String>,
    val placeholder: StringResource,
    val suffix: Suffix?,
    val keyboardType: KeyboardType,
    val hasNextField: StateFlow<Boolean>,
    val onValueChange: (String) -> Unit,
    val onDone: () -> Unit,
) : QuestionRow {

    /**
     * What trails the field.
     */
    sealed interface Suffix {
        /**
         * A fixed text, such as a unit.
         */
        data class Label(val text: StringResource) : Suffix

        /**
         * A value picked from a menu, such as one of several units.
         */
        data class Menu(
            val value: StateFlow<StringResource>,
            val items: StateFlow<List<MenuRow.Item>>,
        ) : Suffix
    }

    @Composable
    override fun Content(modifier: Modifier) {
        val text by value.collectAsStateWithLifecycle()
        val hasNext by hasNextField.collectAsStateWithLifecycle()

        QuestionRowLayout(modifier = modifier) {
            GroveInputFieldComposable(
                modifier = Modifier.weight(1f),
                value = text,
                placeholder = placeholder.text(),
                showBorder = false,
                containerColor = Colors.transparent,
                keyboardType = keyboardType,
                imeAction = if (hasNext) ImeAction.Next else ImeAction.Done,
                contentPaddingValues = PaddingValues(Spacings.zero),
                keyboardActions = KeyboardActions(
                    onDone = {
                        defaultKeyboardAction(ImeAction.Done)
                        onDone()
                    },
                ),
                onValueChanged = onValueChange,
            )
            when (suffix) {
                is Suffix.Label -> Text(
                    text = suffix.text.text(),
                    style = TextStyles.bodyLarge,
                    color = Colors.onSurfaceVariant,
                )
                is Suffix.Menu -> SuffixMenu(menu = suffix)
                null -> Unit
            }
        }
    }

    @Composable
    private fun SuffixMenu(menu: Suffix.Menu) {
        val picked by menu.value.collectAsStateWithLifecycle()
        val entries by menu.items.collectAsStateWithLifecycle()
        AnswerMenu(
            text = picked.text(),
            isPlaceholder = false,
            items = entries,
        )
    }
}

private class InputFieldRowPreviewProvider : PreviewParameterProvider<InputFieldRow> {
    private val base = InputFieldRow(
        value = MutableStateFlow(""),
        placeholder = StringResource("60 – 250"),
        suffix = InputFieldRow.Suffix.Label(StringResource("mmHg")),
        keyboardType = KeyboardType.Decimal,
        hasNextField = MutableStateFlow(false),
        onValueChange = {},
        onDone = {},
    )

    override val values = sequenceOf(
        base,
        base.copy(value = MutableStateFlow("120")),
        base.copy(
            placeholder = StringResource("Enter a number"),
            suffix = InputFieldRow.Suffix.Label(StringResource("min")),
        ),
        base.copy(
            placeholder = StringResource("Your answer"),
            suffix = null,
            keyboardType = KeyboardType.Text,
        ),
        base.copy(
            value = MutableStateFlow("5.4"),
            placeholder = StringResource("Enter a number"),
            suffix = InputFieldRow.Suffix.Menu(
                value = MutableStateFlow(StringResource("mmol/L")),
                items = MutableStateFlow(
                    listOf("mmol/L", "mg/dL").map {
                        MenuRow.Item(
                            title = StringResource(it),
                            icon = null,
                            isSelected = it == "mmol/L",
                            onClick = {},
                        )
                    },
                ),
            ),
        ),
    )
}

@ThemePreviews
@Composable
private fun Preview(
    @PreviewParameter(InputFieldRowPreviewProvider::class) content: InputFieldRow,
) {
    GroveTheme {
        GroveCard(modifier = Modifier.padding(Spacings.medium)) {
            content.Content()
        }
    }
}
