//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.markdown.internal

import org.grovealliance.markdown.EmphasisSpan
import org.grovealliance.markdown.EmphasisStyle
import org.grovealliance.markdown.EmphasisText
import org.grovealliance.markdown.MarkdownLink

/**
 * Inline markdown as it is displayed: [text] without link syntax or emphasis delimiters, styled by
 * [emphasis] and linked by [links]. Every range indexes into [text].
 */
internal data class InlineMarkdown(
    val text: String,
    val emphasis: List<EmphasisSpan>,
    val links: List<InlineLink>,
)

/**
 * A [link] written explicitly in the source, as an inline link or an autolink, covering [range]
 * of [InlineMarkdown.text].
 */
internal data class InlineLink(
    val range: IntRange,
    val link: MarkdownLink,
)

/**
 * Parses the inline markdown of [source].
 *
 * An inline link `[label](target)` is displayed as its label, which may carry emphasis, and links to
 * its target; an optional quoted title after the target is dropped. An autolink `<target>` of a web
 * address or an email address is displayed as the target without its angle brackets. Image syntax
 * `![alt](target)` and anything else is kept as written. Emphasis is then read from the displayed text,
 * never from link targets.
 */
internal fun parseInlineMarkdown(source: String): InlineMarkdown {
    val linked = stripLinks(source)
    val sources = mutableListOf<Int>()
    val emphasis = stripEmphasis(
        text = linked.text,
        sources = sources,
        isLiteral = { index -> linked.literals.any { index in it } },
    )
    val links = linked.links.mapNotNull { (range, link) ->
        val first = sources.indexOfFirst { it >= range.first }
        val last = sources.indexOfLast { it <= range.last }
        if (first < 0 || last < first) null else InlineLink(first..last, link)
    }
    return InlineMarkdown(
        text = emphasis.text,
        emphasis = emphasis.spans,
        links = links,
    )
}

/**
 * Strips the emphasis delimiters from [text], recording in [sources] the index in [text] of every
 * character of the result. A character at an index for which [isLiteral] holds is never read as a
 * delimiter.
 */
internal fun stripEmphasis(
    text: String,
    sources: MutableList<Int> = mutableListOf(),
    isLiteral: (Int) -> Boolean = { false },
): EmphasisText {
    val out = StringBuilder()
    val spans = mutableListOf<EmphasisSpan>()
    appendEmphasis(
        segment = text,
        offset = 0,
        out = out,
        spans = spans,
        sources = sources,
        isLiteral = isLiteral,
    )
    return EmphasisText(out.toString(), spans)
}

private data class LinkedText(
    val text: String,
    val links: List<Pair<IntRange, MarkdownLink>>,
    val literals: List<IntRange>,
)

private fun stripLinks(source: String): LinkedText {
    val out = StringBuilder()
    val links = mutableListOf<Pair<IntRange, MarkdownLink>>()
    val literals = mutableListOf<IntRange>()
    var index = 0
    for (match in LINK_SYNTAX.findAll(source)) {
        val isImage = match.range.first > 0 && source[match.range.first - 1] == '!'
        val inline = match.groups[GROUP_LABEL]
        val target = match.groups[GROUP_TARGET]?.value ?: match.groups[GROUP_AUTOLINK]?.value
        if (isImage || target == null) continue
        out.append(source, index, match.range.first)
        val display = inline?.value ?: target
        val start = out.length
        out.append(display)
        links.add((start until out.length) to linkTo(target))
        if (inline == null) literals.add(start until out.length)
        index = match.range.last + 1
    }
    out.append(source, index, source.length)
    return LinkedText(out.toString(), links, literals)
}

private fun linkTo(target: String): MarkdownLink = when {
    target.startsWith(MAILTO, ignoreCase = true) -> MarkdownLink.Email(target.substring(MAILTO.length))
    target.startsWith(TEL, ignoreCase = true) -> MarkdownLink.Phone(target.substring(TEL.length))
    EMAIL_ADDRESS.matches(target) -> MarkdownLink.Email(target)
    else -> MarkdownLink.Web(target)
}

private data class EmphasisDelimiter(val literal: String, val style: EmphasisStyle)

private fun appendEmphasis(
    segment: String,
    offset: Int,
    out: StringBuilder,
    spans: MutableList<EmphasisSpan>,
    sources: MutableList<Int>,
    isLiteral: (Int) -> Boolean,
) {
    var index = 0
    while (index < segment.length) {
        val delimiter = if (isLiteral(offset + index)) null else emphasisDelimiterAt(segment, index)
        val close = delimiter?.let { closerOf(it, segment, index, offset, isLiteral) } ?: -1
        if (delimiter != null && close >= 0) {
            val start = out.length
            val innerStart = index + delimiter.literal.length
            appendEmphasis(
                segment = segment.substring(innerStart, close),
                offset = offset + innerStart,
                out = out,
                spans = spans,
                sources = sources,
                isLiteral = isLiteral,
            )
            if (out.length > start) spans.add(EmphasisSpan(start until out.length, delimiter.style))
            index = close + delimiter.literal.length
        } else {
            out.append(segment[index])
            sources.add(offset + index)
            index++
        }
    }
}

private fun closerOf(
    delimiter: EmphasisDelimiter,
    segment: String,
    index: Int,
    offset: Int,
    isLiteral: (Int) -> Boolean,
): Int {
    var close = segment.indexOf(delimiter.literal, startIndex = index + delimiter.literal.length)
    while (close >= 0 && isLiteral(offset + close)) {
        close = segment.indexOf(delimiter.literal, startIndex = close + 1)
    }
    return close
}

private fun emphasisDelimiterAt(text: String, index: Int): EmphasisDelimiter? {
    val char = text[index]
    if (char != '*' && char != '_') return null
    val isStrong = index + 1 < text.length && text[index + 1] == char
    return if (isStrong) {
        EmphasisDelimiter("$char$char", EmphasisStyle.Bold)
    } else {
        EmphasisDelimiter("$char", EmphasisStyle.Italic)
    }
}

private const val MAILTO = "mailto:"
private const val TEL = "tel:"
private const val GROUP_LABEL = 1
private const val GROUP_TARGET = 2
private const val GROUP_AUTOLINK = 3
private const val EMAIL_PATTERN = """[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}"""
private val EMAIL_ADDRESS = Regex(EMAIL_PATTERN)
private val LINK_SYNTAX = Regex(
    """\[([^\[\]\n]+)]\(\s*([^\s()]+)(?:\s+"[^"\n]*")?\s*\)""" +
        """|<((?:https?://|mailto:)[^\s<>]+|$EMAIL_PATTERN)>"""
)
