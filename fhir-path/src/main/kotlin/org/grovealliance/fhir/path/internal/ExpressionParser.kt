//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path.internal

import org.antlr.v4.runtime.CharStreams
import org.antlr.v4.runtime.CommonTokenStream
import org.antlr.v4.runtime.tree.ParseTree
import org.grovealliance.fhir.path.FhirPathEvaluationError
import org.grovealliance.fhir.path.internal.grammar.FHIRPathLexer
import org.grovealliance.fhir.path.internal.grammar.FHIRPathParser

/**
 * Parses FHIRPath source into the syntax tree of its leading expression, failing with
 * [FhirPathEvaluationError.SyntaxError] when that expression is not valid FHIRPath. Input after a complete expression
 * is ignored.
 */
internal class ExpressionParser {

    fun parse(source: String): Result<FHIRPathParser.ExpressionContext> {
        val errors = SyntaxErrorCollector()
        val lexer = FHIRPathLexer(CharStreams.fromString(source)).apply {
            removeErrorListeners()
            addErrorListener(errors)
        }
        val parser = FHIRPathParser(CommonTokenStream(lexer)).apply {
            removeErrorListeners()
            addErrorListener(errors)
        }
        val tree = try {
            parser.expression()
        } catch (@Suppress("detekt:SwallowedException") overflow: StackOverflowError) {
            return Result.failure(FhirPathEvaluationError.SyntaxError(detail = TOO_DEEP))
        }
        val message = errors.firstMessage ?: TOO_DEEP.takeIf { depth(tree = tree) > MAX_DEPTH }
        return if (message == null) {
            Result.success(tree)
        } else {
            Result.failure(FhirPathEvaluationError.SyntaxError(detail = message))
        }
    }

    private fun depth(tree: ParseTree): Int {
        var deepest = 0
        val pending = ArrayDeque<Pair<ParseTree, Int>>().apply { add(tree to 1) }
        while (pending.isNotEmpty()) {
            val (node, depth) = pending.removeLast()
            deepest = maxOf(deepest, depth)
            if (deepest > MAX_DEPTH) return deepest
            repeat(node.childCount) { pending.add(node.getChild(it) to depth + 1) }
        }
        return deepest
    }

    private companion object {
        const val MAX_DEPTH = 500
        const val TOO_DEEP = "expression nested more than $MAX_DEPTH levels deep"
    }
}
