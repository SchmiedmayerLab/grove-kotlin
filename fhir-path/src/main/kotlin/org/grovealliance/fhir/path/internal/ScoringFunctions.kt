//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path.internal

import org.grovealliance.fhir.path.FhirPathNode
import org.grovealliance.fhir.path.FhirPathValue

/**
 * The SDC function `weight`: the score of each answer or coding, read from its `itemWeight` extension, else its
 * `ordinalValue` one, so instruments scored before `itemWeight` existed keep their scores. Elements without either
 * contribute nothing.
 */
internal class ScoringFunctions : FunctionGroup {

    override fun evaluate(call: FunctionCall): List<FhirPathValue>? = when (call.name) {
        "weight" -> call.input.mapNotNull { weight(value = it) }
        else -> null
    }

    private fun weight(value: FhirPathValue): FhirPathValue? {
        val node = (value as? FhirPathValue.ObjectValue)?.node ?: return null
        val coding = node.children(name = VALUE_CODING).firstOrNull() ?: node
        val extensions = coding.children(name = EXTENSION)
        return WEIGHT_URLS.firstNotNullOfOrNull { url ->
            val extension = extensions.firstOrNull { it.stringMember(name = URL) == url }
            extension?.children(name = VALUE_DECIMAL)?.firstOrNull() as? FhirPathNode.NumberNode
        }?.let { FhirPathValue.DecimalValue(value = it.value) }
    }

    private companion object {
        const val VALUE_CODING = "valueCoding"
        const val EXTENSION = "extension"
        const val URL = "url"
        const val VALUE_DECIMAL = "valueDecimal"
        val WEIGHT_URLS = listOf(
            "http://hl7.org/fhir/StructureDefinition/itemWeight",
            "http://hl7.org/fhir/StructureDefinition/ordinalValue",
        )
    }
}
