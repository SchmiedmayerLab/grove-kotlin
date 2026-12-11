//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path.internal

import org.antlr.v4.runtime.ParserRuleContext
import org.antlr.v4.runtime.tree.TerminalNode
import org.grovealliance.fhir.path.internal.grammar.FHIRPathParser

/**
 * Reads the parts of an operator expression from its syntax tree.
 */
internal class Syntax {

    /**
     * The text of the operator token, the first token directly inside [context].
     */
    fun operatorText(context: ParserRuleContext): String =
        context.children.filterIsInstance<TerminalNode>().first().text

    /**
     * The [index]th expression directly inside [expression]: 0 for the left operand, 1 for the right one.
     */
    fun operand(
        expression: FHIRPathParser.ExpressionContext,
        index: Int,
    ): FHIRPathParser.ExpressionContext = expression.getRuleContext(FHIRPathParser.ExpressionContext::class.java, index)
}
