//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.markdown

import org.grovealliance.markdown.internal.stripEmphasis

/**
 * An inline emphasis applied to a run of markdown text.
 */
enum class EmphasisStyle {
    /**
     * Strong emphasis introduced by paired `**` or `__` delimiters.
     */
    Bold,

    /**
     * Emphasis introduced by paired `*` or `_` delimiters.
     */
    Italic,
}

/**
 * Markdown text with its inline emphasis delimiters removed and recorded as [spans].
 *
 * [text] is the source with `*`/`_` emphasis markers stripped; each [EmphasisSpan.range] indexes
 * into it. Nested emphasis produces overlapping spans (e.g. italic within bold).
 */
data class EmphasisText(val text: String, val spans: List<EmphasisSpan>)

/**
 * An [EmphasisStyle] applied to the index [range] of an [EmphasisText.text].
 *
 * @property range The inclusive index range within the emphasis-stripped text.
 */
data class EmphasisSpan(val range: IntRange, val style: EmphasisStyle)

/**
 * Strips inline emphasis markers from [text], returning the cleaned text with the [EmphasisStyle]
 * spans that applied to it.
 *
 * Recognizes `**`/`__` as [EmphasisStyle.Bold] and `*`/`_` as [EmphasisStyle.Italic], nested to any
 * depth. Delimiters without a matching closer are left in the text verbatim.
 */
fun parseEmphasis(text: String): EmphasisText = stripEmphasis(text)
