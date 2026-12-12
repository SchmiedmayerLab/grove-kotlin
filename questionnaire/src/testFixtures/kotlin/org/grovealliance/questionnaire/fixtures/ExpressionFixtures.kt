//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.fixtures

import dev.ohs.fhir.model.r4.Expression
import dev.ohs.fhir.model.r4.ExtensibleEnumeration
import dev.ohs.fhir.model.r4.Id
import dev.ohs.fhir.model.r4.String as FhirString

/**
 * FHIR expressions for tests, with every field defaulted: a FHIRPath expression that is true.
 */
object ExpressionFixtures {

    fun create(
        expression: String = "true",
        name: String? = null,
        language: String = "text/fhirpath",
    ): Expression = Expression(
        name = name?.let { Id(value = it) },
        language = ExtensibleEnumeration.Custom(code = language),
        expression = FhirString(value = expression),
    )
}
