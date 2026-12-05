//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.markdown.internal

import com.google.common.truth.Truth.assertThat
import org.grovealliance.markdown.EmphasisStyle
import org.grovealliance.markdown.MarkdownLink
import org.junit.Test

class ParseInlineMarkdownTest {

    @Test
    fun `it should display an inline link as its label`() {
        // given
        val source = "Read more at [the study site](https://example.org/study)."

        // when
        val result = parseInlineMarkdown(source)

        // then
        assertThat(result.text).isEqualTo("Read more at the study site.")
        val link = result.links.single()
        assertThat(result.text.substring(link.range)).isEqualTo("the study site")
        assertThat(link.link).isEqualTo(MarkdownLink.Web("https://example.org/study"))
    }

    @Test
    fun `it should link a mailto target as an email address`() {
        // given
        val source = "Email [the team](mailto:team@example.org) today."

        // when
        val result = parseInlineMarkdown(source)

        // then
        assertThat(result.text).isEqualTo("Email the team today.")
        assertThat(result.links.single().link).isEqualTo(MarkdownLink.Email("team@example.org"))
    }

    @Test
    fun `it should link a tel target as a phone number`() {
        // given
        val source = "Call [us](tel:+441234567890)."

        // when
        val result = parseInlineMarkdown(source)

        // then
        assertThat(result.text).isEqualTo("Call us.")
        assertThat(result.links.single().link).isEqualTo(MarkdownLink.Phone("+441234567890"))
    }

    @Test
    fun `it should display an email autolink without its angle brackets`() {
        // given
        val source = "by sending an email to <team@example.org>"

        // when
        val result = parseInlineMarkdown(source)

        // then
        assertThat(result.text).isEqualTo("by sending an email to team@example.org")
        val link = result.links.single()
        assertThat(result.text.substring(link.range)).isEqualTo("team@example.org")
        assertThat(link.link).isEqualTo(MarkdownLink.Email("team@example.org"))
    }

    @Test
    fun `it should display a web autolink without its angle brackets`() {
        // given
        val source = "Visit <https://example.org/a_b_c> for details."

        // when
        val result = parseInlineMarkdown(source)

        // then
        assertThat(result.text).isEqualTo("Visit https://example.org/a_b_c for details.")
        assertThat(result.links.single().link).isEqualTo(MarkdownLink.Web("https://example.org/a_b_c"))
        assertThat(result.emphasis).isEmpty()
    }

    @Test
    fun `it should keep emphasis inside a link label`() {
        // given
        val source = "at [**www.example.org/data**](http://www.example.org/data)"

        // when
        val result = parseInlineMarkdown(source)

        // then
        assertThat(result.text).isEqualTo("at www.example.org/data")
        val span = result.emphasis.single()
        assertThat(span.style).isEqualTo(EmphasisStyle.Bold)
        assertThat(result.text.substring(span.range)).isEqualTo("www.example.org/data")
        val link = result.links.single()
        assertThat(result.text.substring(link.range)).isEqualTo("www.example.org/data")
        assertThat(link.link).isEqualTo(MarkdownLink.Web("http://www.example.org/data"))
    }

    @Test
    fun `it should not read emphasis from a link target`() {
        // given
        val source = "See [the form](https://example.org/my_form_v2)."

        // when
        val result = parseInlineMarkdown(source)

        // then
        assertThat(result.text).isEqualTo("See the form.")
        assertThat(result.emphasis).isEmpty()
        assertThat(result.links.single().link).isEqualTo(MarkdownLink.Web("https://example.org/my_form_v2"))
    }

    @Test
    fun `it should place a link after emphasis at its displayed position`() {
        // given
        val source = "**Note:** contact [us](mailto:team@example.org) or <help@example.org>."

        // when
        val result = parseInlineMarkdown(source)

        // then
        assertThat(result.text).isEqualTo("Note: contact us or help@example.org.")
        assertThat(result.links.map { result.text.substring(it.range) }).containsExactly("us", "help@example.org").inOrder()
    }

    @Test
    fun `it should drop the title of an inline link`() {
        // given
        val source = "[Home](https://example.org \"The home page\")"

        // when
        val result = parseInlineMarkdown(source)

        // then
        assertThat(result.text).isEqualTo("Home")
        assertThat(result.links.single().link).isEqualTo(MarkdownLink.Web("https://example.org"))
    }

    @Test
    fun `it should keep image syntax as written`() {
        // given
        val source = "![A chart](https://example.org/chart.png)"

        // when
        val result = parseInlineMarkdown(source)

        // then
        assertThat(result.text).isEqualTo(source)
        assertThat(result.links).isEmpty()
    }

    @Test
    fun `it should keep brackets that are not link syntax`() {
        // given
        val source = "Pick [one] of <these> options (or none)."

        // when
        val result = parseInlineMarkdown(source)

        // then
        assertThat(result.text).isEqualTo(source)
        assertThat(result.links).isEmpty()
    }
}
