//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path

/**
 * Builds [FhirPathEvaluationContext]s; by default one with no focus and no constants.
 */
object FhirPathEvaluationContextFixtures {
    fun create(
        focus: List<FhirPathValue> = emptyList(),
        constants: Map<String, List<FhirPathValue>> = emptyMap(),
        clock: FhirPathClock = FhirPathClockFixtures.create(),
        descendants: FhirPathDescendantsCache? = null,
    ) = FhirPathEvaluationContext(
        focus = focus,
        constants = constants,
        clock = clock,
        descendants = descendants,
    )
}
