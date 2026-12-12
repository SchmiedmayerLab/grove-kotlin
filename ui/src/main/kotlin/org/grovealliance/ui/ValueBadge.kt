//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import org.grovealliance.ui.theme.Colors
import org.grovealliance.ui.theme.GroveShapes
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Sizes
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.TextStyles
import org.grovealliance.ui.theme.ThemePreviews

/**
 * A value on a rounded background that opens something on tap, such as a date opening its picker
 * or a choice opening its menu.
 *
 * @param text the value, already formatted, or the placeholder while there is none
 * @param isPlaceholder whether [text] is a placeholder, shown in a quieter colour
 * @param icon shown after the [text] in the text's colour, such as a sign that a menu opens, or `null` for none
 * @param onClick called when the badge is tapped
 */
data class ValueBadge(
    val text: StringResource,
    val isPlaceholder: Boolean = false,
    val icon: ImageResource? = null,
    val onClick: () -> Unit,
) : ComposableContent {

    @Composable
    override fun Content(modifier: Modifier) {
        ValueBadgeComposable(
            modifier = modifier,
            text = text.text(),
            isPlaceholder = isPlaceholder,
            icon = icon,
            onClick = onClick,
        )
    }
}

/**
 * Draws a [ValueBadge]: the [text], in a quieter colour while [isPlaceholder], followed by an
 * optional [icon] in the same colour, on a rounded background that calls [onClick] when tapped.
 */
@Composable
fun ValueBadgeComposable(
    modifier: Modifier = Modifier,
    text: String,
    isPlaceholder: Boolean = false,
    icon: ImageResource? = null,
    onClick: () -> Unit,
) {
    val color = if (isPlaceholder) Colors.onSurfaceVariant else Colors.onSurface

    Row(
        modifier = modifier
            .clip(GroveShapes.regular)
            .background(color = Colors.surfaceContainerHigh)
            .clickable(
                role = Role.Button,
                onClick = onClick,
            )
            .padding(
                horizontal = Spacings.small,
                vertical = Spacings.extraSmall,
            ),
        horizontalArrangement = Arrangement.spacedBy(Spacings.extraSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = TextStyles.bodyLarge,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        icon?.withTint(color)?.Content(modifier = Modifier.size(Sizes.Icon.extraSmall))
    }
}

private fun ImageResource.withTint(color: Color): ImageResource = when (this) {
    is ImageResource.Vector -> copy(tint = { color })
    is ImageResource.Drawable -> copy(tint = { color })
}

private class ValueBadgePreviewProvider : PreviewParameterProvider<ValueBadge> {
    private val base = ValueBadge(
        text = StringResource("22:30"),
        onClick = {},
    )

    override val values = sequenceOf(
        base,
        base.copy(text = StringResource("Mar 14, 2026")),
        base.copy(
            text = StringResource("Choose a time"),
            isPlaceholder = true,
        ),
        base.copy(
            text = StringResource("Select…"),
            isPlaceholder = true,
            icon = ImageResource(Icons.Filled.UnfoldMore),
        ),
        base.copy(
            text = StringResource("Sometimes"),
            icon = ImageResource(Icons.Filled.UnfoldMore),
        ),
    )
}

@ThemePreviews
@Composable
private fun Preview(
    @PreviewParameter(ValueBadgePreviewProvider::class) content: ValueBadge,
) {
    GroveTheme {
        content.Content(modifier = Modifier.padding(Spacings.medium))
    }
}
