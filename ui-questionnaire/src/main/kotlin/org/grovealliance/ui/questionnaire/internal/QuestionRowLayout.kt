//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.ui.questionnaire.internal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import org.grovealliance.ui.questionnaire.OptionRow
import org.grovealliance.ui.theme.Sizes
import org.grovealliance.ui.theme.Spacings

/**
 * Lays out the [content] of a question row with the insets all rows share.
 */
@Composable
internal fun QuestionRowLayout(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.Icon.medium)
            .padding(
                horizontal = Spacings.medium,
                vertical = Spacings.small,
            ),
        horizontalArrangement = Arrangement.spacedBy(Spacings.small),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/**
 * Lays out an answer option: the [content] followed by the trailing [mark].
 */
@Composable
internal fun OptionRowLayout(
    modifier: Modifier = Modifier,
    mark: OptionRow.Mark,
    selected: Boolean,
    onClick: () -> Unit,
    content: @Composable RowScope.() -> Unit,
) {
    QuestionRowLayout(
        modifier = modifier.optionSelection(
            mark = mark,
            selected = selected,
            onClick = onClick,
        ),
    ) {
        content()
        OptionMark(
            mark = mark,
            selected = selected,
        )
    }
}

/**
 * Makes the element tappable to pick an answer option, as a radio button or check box by [mark].
 */
@Composable
internal fun Modifier.optionSelection(
    mark: OptionRow.Mark,
    selected: Boolean,
    onClick: () -> Unit,
): Modifier {
    val haptics = LocalHapticFeedback.current
    val onTap = {
        if (!selected) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onClick()
    }
    return this then when (mark) {
        OptionRow.Mark.Single -> Modifier.selectable(
            selected = selected,
            role = Role.RadioButton,
            onClick = onTap,
        )
        OptionRow.Mark.Multiple -> Modifier.toggleable(
            value = selected,
            role = Role.Checkbox,
            onValueChange = { onTap() },
        )
    }
}

/**
 * The mark of an answer option: a radio button or a check box.
 */
@Composable
internal fun OptionMark(
    mark: OptionRow.Mark,
    selected: Boolean,
) {
    when (mark) {
        OptionRow.Mark.Single -> RadioButton(
            selected = selected,
            onClick = null,
        )
        OptionRow.Mark.Multiple -> Checkbox(
            checked = selected,
            onCheckedChange = null,
        )
    }
}
