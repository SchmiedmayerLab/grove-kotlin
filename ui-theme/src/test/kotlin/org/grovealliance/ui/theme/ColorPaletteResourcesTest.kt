//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.toArgb
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class ColorPaletteResourcesTest {

    private val lightColors = colorResources(directory = "values")
    private val darkColors = colorResources(directory = "values-night")

    @Test
    fun `cardinal red light colors match the palette`() {
        // when
        val resources = paletteColors(colors = lightColors, prefix = "cardinal_red")

        // then
        assertThat(resources).isEqualTo(roles(scheme = ColorPalette.CardinalRed.light))
    }

    @Test
    fun `cardinal red dark colors match the palette`() {
        // when
        val resources = paletteColors(colors = darkColors, prefix = "cardinal_red")

        // then
        assertThat(resources).isEqualTo(roles(scheme = ColorPalette.CardinalRed.dark))
    }

    @Test
    fun `accent blue light colors match the palette`() {
        // when
        val resources = paletteColors(colors = lightColors, prefix = "accent_blue")

        // then
        assertThat(resources).isEqualTo(roles(scheme = ColorPalette.AccentBlue.light))
    }

    @Test
    fun `accent blue dark colors match the palette`() {
        // when
        val resources = paletteColors(colors = darkColors, prefix = "accent_blue")

        // then
        assertThat(resources).isEqualTo(roles(scheme = ColorPalette.AccentBlue.dark))
    }

    private fun colorResources(directory: String): Map<String, Int> {
        val document = DocumentBuilderFactory.newInstance()
            .newDocumentBuilder()
            .parse(File("src/main/res/$directory/colors.xml"))
        val colors = document.getElementsByTagName("color")
        return (0 until colors.length)
            .map { colors.item(it) as Element }
            .associate { it.getAttribute("name") to it.textContent.trim().removePrefix("#").toLong(radix = 16).toInt() }
    }

    private fun paletteColors(colors: Map<String, Int>, prefix: String): Map<String, Int> =
        colors.filterKeys { it.startsWith("${prefix}_") }
            .mapKeys { it.key.removePrefix("${prefix}_") }

    private fun roles(scheme: ColorScheme): Map<String, Int> = mapOf(
        "primary" to scheme.primary,
        "background" to scheme.background,
    ).mapValues { it.value.toArgb() }
}
