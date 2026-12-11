//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path.internal

import org.grovealliance.fhir.path.FhirPathValue

/**
 * A set of functions, answering the calls it implements.
 */
internal interface FunctionGroup {

    /**
     * The result of [call], or `null` when the group has no function of that name.
     */
    fun evaluate(call: FunctionCall): List<FhirPathValue>?
}
