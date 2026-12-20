//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.ui

import org.grovealliance.ui.theme.ColorToken

/**
 * A bar at the bottom of the screen to switch between the top-level destinations of an app.
 *
 * Its content includes the padding that keeps it clear of the screen edges and the system
 * navigation bar, so its height is all the space it covers from the bottom of the screen.
 */
interface GroveNavBar : ComposableContent

/**
 * A destination of a [GroveNavBar], shown as its [image] above its [title].
 *
 * @param title the label, or `null` for an item with an image only
 * @param image the icon, drawn in the bar's colors, or `null` for an item with a title only.
 * Without a title, its content description names the item for screen readers
 * @param onClick called when the item is tapped
 */
data class GroveNavBarItem(
    val title: StringResource?,
    val image: ImageResource?,
    val onClick: () -> Unit,
)

/**
 * The colors of a [GroveNavBar].
 *
 * @param container the color behind the items
 * @param highlight the color marking the selected item, drawn behind its content
 * @param selectedImage the image of the selected item
 * @param selectedTitle the title of the selected item
 * @param unselectedImage the images of the other items
 * @param unselectedTitle the titles of the other items
 */
data class GroveNavBarColors(
    val container: ColorToken,
    val highlight: ColorToken,
    val selectedImage: ColorToken,
    val selectedTitle: ColorToken,
    val unselectedImage: ColorToken,
    val unselectedTitle: ColorToken,
) {
    companion object {
        /**
         * The colors a nav bar has unless it is given others.
         */
        val Default = GroveNavBarColors(
            container = ColorToken.SurfaceContainerLowest,
            highlight = ColorToken.SecondaryContainer,
            selectedImage = ColorToken.OnSecondaryContainer,
            selectedTitle = ColorToken.OnSecondaryContainer,
            unselectedImage = ColorToken.OnSurfaceVariant,
            unselectedTitle = ColorToken.OnSurfaceVariant,
        )
    }
}

/**
 * Scope to add the [items][GroveNavBarItem] of a [GroveNavBar]. Items appear in the order they are added.
 */
class GroveNavBarBuilderScope internal constructor() {
    private val items = mutableListOf<GroveNavBarItem>()

    /**
     * Adds an item with an icon above its label.
     *
     * @param title the label
     * @param image the icon, drawn in the bar's colors
     * @param onClick called when the item is tapped
     */
    fun item(
        title: StringResource,
        image: ImageResource,
        onClick: () -> Unit,
    ) {
        add(title = title, image = image, onClick = onClick)
    }

    /**
     * Adds an item with a label only.
     *
     * @param title the label
     * @param onClick called when the item is tapped
     */
    fun item(
        title: StringResource,
        onClick: () -> Unit,
    ) {
        add(title = title, image = null, onClick = onClick)
    }

    /**
     * Adds an item with an icon only.
     *
     * @param image the icon, drawn in the bar's colors
     * @param contentDescription names the item for screen readers, replacing the description of [image]
     * @param onClick called when the item is tapped
     */
    fun item(
        image: ImageResource,
        contentDescription: StringResource,
        onClick: () -> Unit,
    ) {
        val described = when (image) {
            is ImageResource.Vector -> image.copy(contentDescription = contentDescription)
            is ImageResource.Drawable -> image.copy(contentDescription = contentDescription)
        }
        add(title = null, image = described, onClick = onClick)
    }

    private fun add(
        title: StringResource?,
        image: ImageResource?,
        onClick: () -> Unit,
    ) {
        items += GroveNavBarItem(
            title = title,
            image = image,
            onClick = onClick,
        )
    }

    internal fun build(): List<GroveNavBarItem> = items.toList()
}
