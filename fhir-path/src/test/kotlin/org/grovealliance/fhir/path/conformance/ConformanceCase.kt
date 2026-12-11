//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path.conformance

/**
 * One case of the HL7 FHIRPath test suite.
 *
 * @param inputFile the resource the expression is evaluated on, if any
 * @param invalid whether the expression must fail to parse or evaluate
 * @param predicate whether the result is read as a condition before it is compared
 * @param context the expression whose result the case's expression is evaluated on, if not the resource itself
 */
data class ConformanceCase(
    val name: String,
    val inputFile: String?,
    val expression: String,
    val invalid: Boolean,
    val predicate: Boolean,
    val ordered: Boolean,
    val context: String?,
    val outputs: List<Output>,
) {

    /**
     * One expected value, as the suite writes it.
     *
     * @param type the suite's type name, such as `integer`, `date` or `Quantity`
     */
    data class Output(
        val type: String,
        val text: String,
    )
}
