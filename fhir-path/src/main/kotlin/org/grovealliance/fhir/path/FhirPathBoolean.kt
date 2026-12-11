//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path

/**
 * The outcome of a FHIRPath expression read as a condition.
 */
enum class FhirPathBoolean {
    TRUE,
    FALSE,

    /**
     * The expression evaluated to an empty collection, which is neither true nor false.
     */
    EMPTY,
    ;

    internal companion object {

        fun of(value: Boolean): FhirPathBoolean = if (value) TRUE else FALSE
    }
}
