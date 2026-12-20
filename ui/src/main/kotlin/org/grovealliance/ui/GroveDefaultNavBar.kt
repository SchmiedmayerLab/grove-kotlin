//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.ui

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.grovealliance.ui.theme.ColorToken
import org.grovealliance.ui.theme.GroveTheme
import org.grovealliance.ui.theme.Sizes
import org.grovealliance.ui.theme.TextStyles
import org.grovealliance.ui.theme.ThemePreviews
import org.grovealliance.ui.theme.resolve

/**
 * A [GroveNavBar] attached to the bottom edge of the screen over its full width, with its [items]
 * sharing the width equally. A highlight marks the icon of the selected item, or its title when it
 * has no icon. A title without an icon is drawn in the image colors of [colors].
 *
 * @param items the items, from start to end
 * @param selectedIndex the position of the selected item in [items]; no item is highlighted while it
 * is out of bounds
 * @param colors the colors of the bar and its items
 */
data class GroveDefaultNavBar(
    val items: List<GroveNavBarItem>,
    val selectedIndex: StateFlow<Int>,
    val colors: GroveNavBarColors = GroveNavBarColors.Default,
) : GroveNavBar {

    @Composable
    override fun Content(modifier: Modifier) {
        val selectedIndex by selectedIndex.collectAsStateWithLifecycle()
        NavigationBar(
            modifier = modifier,
            containerColor = colors.container.resolve(),
        ) {
            items.forEachIndexed { index, item ->
                NavigationBarItem(
                    selected = index == selectedIndex,
                    onClick = item.onClick,
                    icon = { Icon(item = item) },
                    label = item.title
                        ?.takeIf { item.image != null }
                        ?.let { title -> { Title(title = title.text()) } },
                    colors = itemColors(),
                )
            }
        }
    }

    @Composable
    private fun itemColors() = NavigationBarItemDefaults.colors(
        selectedIconColor = colors.selectedImage.resolve(),
        selectedTextColor = colors.selectedTitle.resolve(),
        indicatorColor = colors.highlight.resolve(),
        unselectedIconColor = colors.unselectedImage.resolve(),
        unselectedTextColor = colors.unselectedTitle.resolve(),
    )

    @Composable
    private fun Icon(item: GroveNavBarItem) {
        if (item.image != null) {
            item.image
                .tinted(tint = LocalContentColor.current)
                .Content(modifier = Modifier.size(Sizes.Icon.small))
        } else {
            item.title?.let { Title(title = it.text()) }
        }
    }

    @Composable
    private fun Title(title: String) {
        Text(
            text = title,
            style = TextStyles.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Builds a [GroveDefaultNavBar].
 *
 * Example:
 * ```kotlin
 * val navBar = groveDefaultNavBar(selectedIndex = selectedIndex) {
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
fun groveDefaultNavBar(
    selectedIndex: StateFlow<Int>,
    colors: GroveNavBarColors = GroveNavBarColors.Default,
    block: GroveNavBarBuilderScope.() -> Unit,
): GroveDefaultNavBar = GroveDefaultNavBar(
    items = GroveNavBarBuilderScope().apply(block).build(),
    selectedIndex = selectedIndex,
    colors = colors,
)

private class GroveDefaultNavBarPreviewProvider : PreviewParameterProvider<GroveDefaultNavBar> {
    private val home = StringResource("Home")
    private val search = StringResource("Search")
    private val settings = StringResource("Settings")
    private val homeImage = ImageResource(image = Icons.Outlined.Home)
    private val searchImage = ImageResource(image = Icons.Outlined.Search)
    private val settingsImage = ImageResource(image = Icons.Outlined.Settings)

    private val base = groveDefaultNavBar(selectedIndex = MutableStateFlow(0)) {
        item(title = home, image = homeImage) {}
        item(title = search, image = searchImage) {}
        item(title = settings, image = settingsImage) {}
    }
    private val imagesOnly = groveDefaultNavBar(selectedIndex = MutableStateFlow(0)) {
        item(image = homeImage, contentDescription = home) {}
        item(image = searchImage, contentDescription = search) {}
        item(image = settingsImage, contentDescription = settings) {}
    }
    private val titlesOnly = groveDefaultNavBar(selectedIndex = MutableStateFlow(0)) {
        item(title = home) {}
        item(title = search) {}
        item(title = settings) {}
    }
    private val customColors = GroveNavBarColors(
        container = ColorToken.Primary,
        highlight = ColorToken.OnPrimary,
        selectedImage = ColorToken.Primary,
        selectedTitle = ColorToken.OnPrimary,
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
private fun Preview(@PreviewParameter(GroveDefaultNavBarPreviewProvider::class) bar: GroveDefaultNavBar) {
    GroveTheme { bar.Content() }
}
