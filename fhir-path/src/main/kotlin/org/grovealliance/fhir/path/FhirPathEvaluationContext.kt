//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path

/**
 * What an expression is evaluated against.
 *
 * @param focus the input collection the expression starts from
 * @param constants named environment constants, addressed as `%name`; typically `resource` (the
 * QuestionnaireResponse being filled in), `questionnaire` and any variables. `%context` is `%resource` unless given,
 * and `%ucum` is always the UCUM system URL.
 * @param descendants where `%constant.descendants()` is kept between evaluations over the same constants, if anywhere
 */
data class FhirPathEvaluationContext(
    val focus: List<FhirPathValue> = emptyList(),
    val constants: Map<String, List<FhirPathValue>> = emptyMap(),
    val clock: FhirPathClock,
    val descendants: FhirPathDescendantsCache? = null,
) {

    /**
     * The collection `%name` stands for, or `null` when the name is not defined.
     */
    internal fun constant(name: String): List<FhirPathValue>? = when (name) {
        UCUM -> listOf(FhirPathValue.StringValue(value = UCUM_SYSTEM))
        CONTEXT -> constants[CONTEXT] ?: constants[RESOURCE]
        else -> constants[name]
    }

    private companion object {
        const val UCUM = "ucum"
        const val UCUM_SYSTEM = "http://unitsofmeasure.org"
        const val CONTEXT = "context"
        const val RESOURCE = "resource"
    }
}
