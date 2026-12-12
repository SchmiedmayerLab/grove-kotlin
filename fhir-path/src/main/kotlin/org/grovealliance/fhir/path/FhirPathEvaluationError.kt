//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path

/**
 * Why a FHIRPath expression could not be parsed or evaluated.
 */
sealed class FhirPathEvaluationError(message: String) : Exception(message) {

    /**
     * The expression is not valid FHIRPath.
     *
     * @param detail where the first problem is, as `line L:C`, and what it is
     */
    class SyntaxError(val detail: String) : FhirPathEvaluationError(message = "FHIRPath syntax error: $detail")

    /**
     * The expression is valid FHIRPath but states something that does not exist, such as the date `@2026-02-30`.
     */
    class MalformedExpression(
        val detail: String,
    ) : FhirPathEvaluationError(message = "Malformed FHIRPath expression: $detail")

    /**
     * The input could not be prepared for evaluation, such as text that is not JSON.
     */
    class MalformedInput(val detail: String) : FhirPathEvaluationError(message = "Malformed FHIRPath input: $detail")

    /**
     * The expression calls a function the engine does not implement.
     */
    class UnsupportedFunction(val name: String) : FhirPathEvaluationError(
        message = "Unsupported FHIRPath function '$name()'",
    )

    /**
     * The expression uses an operator, type or language feature the engine does not implement.
     */
    class Unsupported(val feature: String) : FhirPathEvaluationError(message = "Unsupported FHIRPath feature: $feature")

    /**
     * An operation was applied to values of types it does not accept, or to more than one value where it takes one.
     */
    class TypeMismatch(val detail: String) : FhirPathEvaluationError(message = "FHIRPath type mismatch: $detail")

    /**
     * The expression reads a `%` constant the context does not define.
     */
    class UnknownConstant(val name: String) : FhirPathEvaluationError(message = "Unknown FHIRPath constant '%$name'")
}
