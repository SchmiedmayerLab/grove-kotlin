//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.ui.questionnaire.internal

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import org.grovealliance.ui.ImageResource
import org.grovealliance.ui.ValueBadgeComposable
import org.grovealliance.ui.questionnaire.MenuRow
import org.grovealliance.ui.theme.Colors
import org.grovealliance.ui.theme.TextStyles

/**
 * A [ValueBadgeComposable] opening a menu of [items] on tap.
 */
@Composable
internal fun AnswerMenu(
    modifier: Modifier = Modifier,
    text: String,
    isPlaceholder: Boolean,
    items: List<MenuRow.Item>,
    onOpen: () -> Unit = {},
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        ValueBadgeComposable(
            text = text,
            isPlaceholder = isPlaceholder,
            icon = ImageResource(Icons.Filled.UnfoldMore),
            onClick = {
                onOpen()
                expanded = true
            },
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            items.forEach { item ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = item.title.text(),
                            style = TextStyles.bodyLarge,
                        )
                    },
                    leadingIcon = item.icon?.let { { it.Content() } },
                    trailingIcon = if (item.isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = Colors.primary,
                            )
                        }
                    } else {
                        null
                    },
                    onClick = {
                        expanded = false
                        item.onClick()
                    },
                )
            }
        }
    }
}
