//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.fixtures

import dev.ohs.fhir.model.r4.Attachment
import dev.ohs.fhir.model.r4.Canonical
import dev.ohs.fhir.model.r4.Code
import dev.ohs.fhir.model.r4.CodeableConcept
import dev.ohs.fhir.model.r4.Coding
import dev.ohs.fhir.model.r4.Date
import dev.ohs.fhir.model.r4.DateTime
import dev.ohs.fhir.model.r4.Decimal
import dev.ohs.fhir.model.r4.Element
import dev.ohs.fhir.model.r4.Expression
import dev.ohs.fhir.model.r4.Extension
import dev.ohs.fhir.model.r4.Id
import dev.ohs.fhir.model.r4.Identifier
import dev.ohs.fhir.model.r4.Integer
import dev.ohs.fhir.model.r4.Markdown
import dev.ohs.fhir.model.r4.Quantity
import dev.ohs.fhir.model.r4.Reference
import dev.ohs.fhir.model.r4.Time
import dev.ohs.fhir.model.r4.Uri
import dev.ohs.fhir.model.r4.Boolean as FhirBoolean
import dev.ohs.fhir.model.r4.String as FhirString

/**
 * FHIR extensions for tests, with every field defaulted: a `variable` extension.
 */
object ExtensionFixtures {

    fun create(
        url: String = "",
        value: Element? = null,
        extensions: List<Extension> = emptyList(),
    ): Extension = Extension(
        extension = extensions,
        url = url,
        value = value?.let(::choice),
    )

    @Suppress("detekt:CyclomaticComplexMethod")
    private fun choice(value: Element): Extension.Value = when (value) {
        is FhirBoolean -> Extension.Value.Boolean(value)
        is Code -> Extension.Value.Code(value)
        is Id -> Extension.Value.Id(value)
        is Markdown -> Extension.Value.Markdown(value)
        is FhirString -> Extension.Value.String(value)
        is Canonical -> Extension.Value.Canonical(value)
        is Uri -> Extension.Value.Uri(value)
        is Integer -> Extension.Value.Integer(value)
        is Decimal -> Extension.Value.Decimal(value)
        is Date -> Extension.Value.Date(value)
        is DateTime -> Extension.Value.DateTime(value)
        is Time -> Extension.Value.Time(value)
        is Coding -> Extension.Value.Coding(value)
        is CodeableConcept -> Extension.Value.CodeableConcept(value)
        is Quantity -> Extension.Value.Quantity(value)
        is Expression -> Extension.Value.Expression(value)
        is Attachment -> Extension.Value.Attachment(value)
        is Identifier -> Extension.Value.Identifier(value)
        is Reference -> Extension.Value.Reference(value)
        else -> error("No extension value for ${value::class.simpleName}")
    }
}
