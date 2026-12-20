//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.ui.questionnaire

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.grovealliance.ui.GroveCard
import org.grovealliance.ui.ImageResource
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.questionnaire.internal.AnswerMenu
import org.grovealliance.ui.questionnaire.internal.QuestionRowLayout
import org.grovealliance.ui.theme.Colors
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.TextStyles
import org.grovealliance.ui.theme.ThemePreviews

/**
 * A value picked from a menu of [items], shown in a pill beside an optional [label]. Opening the menu
 * takes the focus off any field being typed in.
 *
 * @param value `null` while none is picked
 */
data class MenuRow(
    val label: StringResource?,
    val value: StateFlow<StringResource?>,
    val placeholder: StringResource,
    val items: StateFlow<List<Item>>,
) : QuestionRow {

    /**
     * An entry of a menu.
     */
    data class Item(
        val title: StringResource,
        val icon: ImageResource?,
        val isSelected: Boolean,
        val onClick: () -> Unit,
    )

    @Composable
    override fun Content(modifier: Modifier) {
        val picked by value.collectAsStateWithLifecycle()
        val entries by items.collectAsStateWithLifecycle()
        val focusManager = LocalFocusManager.current

        QuestionRowLayout(modifier = modifier) {
            if (label != null) {
                Text(
                    modifier = Modifier.weight(1f),
                    text = label.text(),
                    style = TextStyles.bodyLarge,
                    color = Colors.onSurface,
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
            AnswerMenu(
                text = (picked ?: placeholder).text(),
                isPlaceholder = picked == null,
                items = entries,
                onOpen = { focusManager.clearFocus() },
            )
        }
    }
}

private class MenuRowPreviewProvider : PreviewParameterProvider<MenuRow> {
    private val options = listOf("Never", "Sometimes", "Often").map {
        MenuRow.Item(
            title = StringResource(it),
            icon = null,
            isSelected = it == "Sometimes",
            onClick = {},
        )
    }
    private val base = MenuRow(
        label = null,
        value = MutableStateFlow(null),
        placeholder = StringResource("Select…"),
        items = MutableStateFlow(options),
    )

    override val values = sequenceOf(
        base,
        base.copy(value = MutableStateFlow(StringResource("Sometimes"))),
        base.copy(
            placeholder = StringResource("Select File"),
            items = MutableStateFlow(
                listOf(
                    MenuRow.Item(
                        title = StringResource("Take Photo"),
                        icon = ImageResource(Icons.Outlined.PhotoCamera),
                        isSelected = false,
                        onClick = {},
                    ),
                    MenuRow.Item(
                        title = StringResource("Select Photo"),
                        icon = ImageResource(Icons.Outlined.PhotoLibrary),
                        isSelected = false,
                        onClick = {},
                    ),
                    MenuRow.Item(
                        title = StringResource("Select File"),
                        icon = ImageResource(Icons.Outlined.Description),
                        isSelected = false,
                        onClick = {},
                    ),
                ),
            ),
        ),
    )
}

@ThemePreviews
@Composable
private fun Preview(
    @PreviewParameter(MenuRowPreviewProvider::class) content: MenuRow,
) {
    GroveTheme {
        GroveCard(modifier = Modifier.padding(Spacings.medium)) {
            content.Content()
        }
    }
}
