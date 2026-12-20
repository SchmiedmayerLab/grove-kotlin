//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.Constraints
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.grovealliance.ui.theme.ColorToken
import org.grovealliance.ui.theme.Colors
import org.grovealliance.ui.theme.GroveShapes
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Sizes
import org.grovealliance.ui.theme.Spacings
import org.grovealliance.ui.theme.TextStyles
import org.grovealliance.ui.theme.ThemePreviews
import org.grovealliance.ui.theme.resolve
import kotlin.math.roundToInt

/**
 * A pill-shaped [GroveNavBar] floating above the content, with its [items] sharing the width
 * equally. A highlight marks the selected item and slides to the next one when the selection
 * changes.
 *
 * @param items the items, from start to end
 * @param selectedIndex the position of the selected item in [items]; no item is highlighted while it
 * is out of bounds
 * @param colors the colors of the bar and its items
 */
data class GroveFloatingNavBar(
    val items: List<GroveNavBarItem>,
    val selectedIndex: StateFlow<Int>,
    val colors: GroveNavBarColors = GroveNavBarColors.Default,
) : GroveNavBar {

    @Composable
    override fun Content(modifier: Modifier) {
        val selectedIndex by selectedIndex.collectAsStateWithLifecycle()
        val position = animateFloatAsState(
            targetValue = selectedIndex.toFloat(),
            animationSpec = tween(durationMillis = SLIDE_DURATION_MILLIS),
            label = "NavBarHighlight",
        )
        val isSettled by remember(selectedIndex) {
            derivedStateOf { position.value == selectedIndex.toFloat() }
        }

        Surface(
            modifier = modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(Spacings.medium),
            shape = GroveShapes.circle,
            color = colors.container.resolve(),
            shadowElevation = Spacings.small,
            border = BorderStroke(
                width = Sizes.Border.small,
                color = Colors.outlineVariant,
            ),
        ) {
            Box(modifier = Modifier.padding(Spacings.extraSmall)) {
                if (selectedIndex in items.indices) Highlight(position = position)
                Row(
                    modifier = Modifier
                        .height(IntrinsicSize.Min)
                        .selectableGroup(),
                ) {
                    items.forEachIndexed { index, item ->
                        NavBarItem(
                            item = item,
                            isSelected = index == selectedIndex,
                            isHighlighted = index == selectedIndex && isSettled,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun BoxScope.Highlight(position: State<Float>) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .layout { measurable, constraints ->
                    val itemWidth = constraints.maxWidth.toFloat() / items.size
                    val placeable = measurable.measure(
                        Constraints.fixed(
                            width = itemWidth.roundToInt(),
                            height = constraints.maxHeight,
                        ),
                    )
                    layout(width = constraints.maxWidth, height = constraints.maxHeight) {
                        placeable.placeRelative(x = (position.value * itemWidth).roundToInt(), y = 0)
                    }
                }
                .background(
                    color = colors.highlight.resolve(),
                    shape = GroveShapes.circle,
                ),
        )
    }

    @Composable
    private fun NavBarItem(
        item: GroveNavBarItem,
        isSelected: Boolean,
        isHighlighted: Boolean,
        modifier: Modifier,
    ) {
        val imageColor by animateItemColor(
            color = (if (isHighlighted) colors.selectedImage else colors.unselectedImage).resolve(),
        )
        val titleColor by animateItemColor(
            color = (if (isHighlighted) colors.selectedTitle else colors.unselectedTitle).resolve(),
        )
        Column(
            modifier = modifier
                .clip(GroveShapes.circle)
                .selectable(
                    selected = isSelected,
                    role = Role.Tab,
                    onClick = item.onClick,
                )
                .padding(
                    horizontal = Spacings.extraSmall,
                    vertical = Spacings.small,
                )
                .heightIn(min = Sizes.Icon.small),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(
                space = Spacings.tiny,
                alignment = Alignment.CenterVertically,
            ),
        ) {
            item.image?.tinted(tint = imageColor)?.Content(modifier = Modifier.size(Sizes.Icon.small))
            item.title?.let { title ->
                Text(
                    text = title.text(),
                    style = TextStyles.labelMedium,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    @Composable
    private fun animateItemColor(color: Color): State<Color> = animateColorAsState(
        targetValue = color,
        animationSpec = tween(durationMillis = COLOR_DURATION_MILLIS),
        label = "NavBarItemColor",
    )

    private companion object {
        const val SLIDE_DURATION_MILLIS = 300
        const val COLOR_DURATION_MILLIS = 100
    }
}

/**
 * Builds a [GroveFloatingNavBar].
 *
 * Example:
 * ```kotlin
 * val navBar = groveFloatingNavBar(selectedIndex = selectedIndex) {
 *     item(
 *         title = StringResource("Home"),
 *         image = ImageResource(Icons.Outlined.Home),
 *     ) { onHomeSelected() }
 *     item(title = StringResource("Search")) { onSearchSelected() }
 * }
 * ```
 *
 * @param selectedIndex the position of the selected item, in the order the items are added
 * @param colors the colors of the bar and its items
 * @param block adds the items
 */
fun groveFloatingNavBar(
    selectedIndex: StateFlow<Int>,
    colors: GroveNavBarColors = GroveNavBarColors.Default,
    block: GroveNavBarBuilderScope.() -> Unit,
): GroveFloatingNavBar = GroveFloatingNavBar(
    items = GroveNavBarBuilderScope().apply(block).build(),
    selectedIndex = selectedIndex,
    colors = colors,
)

private class GroveFloatingNavBarPreviewProvider : PreviewParameterProvider<GroveFloatingNavBar> {
    private val home = StringResource("Home")
    private val search = StringResource("Search")
    private val settings = StringResource("Settings")
    private val homeImage = ImageResource(image = Icons.Outlined.Home)
    private val searchImage = ImageResource(image = Icons.Outlined.Search)
    private val settingsImage = ImageResource(image = Icons.Outlined.Settings)

    private val base = groveFloatingNavBar(selectedIndex = MutableStateFlow(0)) {
        item(title = home, image = homeImage) {}
        item(title = search, image = searchImage) {}
        item(title = settings, image = settingsImage) {}
    }
    private val imagesOnly = groveFloatingNavBar(selectedIndex = MutableStateFlow(0)) {
        item(image = homeImage, contentDescription = home) {}
        item(image = searchImage, contentDescription = search) {}
        item(image = settingsImage, contentDescription = settings) {}
    }
    private val titlesOnly = groveFloatingNavBar(selectedIndex = MutableStateFlow(0)) {
        item(title = home) {}
        item(title = search) {}
        item(title = settings) {}
    }
    private val customColors = GroveNavBarColors(
        container = ColorToken.Primary,
        highlight = ColorToken.OnPrimary,
        selectedImage = ColorToken.Primary,
        selectedTitle = ColorToken.Primary,
        unselectedImage = ColorToken.OnPrimary,
        unselectedTitle = ColorToken.OnPrimary,
    )

    override val values = sequenceOf(
        base,
        base.copy(selectedIndex = MutableStateFlow(1)),
        base.copy(selectedIndex = MutableStateFlow(2)),
        imagesOnly,
        titlesOnly,
        base.copy(colors = customColors),
    )
}

@ThemePreviews
@Composable
private fun Preview(@PreviewParameter(GroveFloatingNavBarPreviewProvider::class) bar: GroveFloatingNavBar) {
    GroveTheme { bar.Content() }
}
