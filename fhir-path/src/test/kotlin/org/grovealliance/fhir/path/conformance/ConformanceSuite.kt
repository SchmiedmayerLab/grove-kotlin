//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path.conformance

import org.w3c.dom.Element
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Reads the cases of the HL7 FHIRPath test suite from the test resources, in the suite's order.
 */
class ConformanceSuite {

    fun load(): List<ConformanceCase> {
        val stream = checkNotNull(javaClass.getResourceAsStream("/hl7/tests-fhir-r4.xml"))
        val document = stream.use { DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(it) }
        val tests = document.getElementsByTagName("test")
        return (0 until tests.length).map { case(test = tests.item(it) as Element) }
    }

    private fun case(test: Element): ConformanceCase {
        val expression = children(element = test, tag = "expression").single()
        return ConformanceCase(
            name = test.getAttribute("name"),
            inputFile = test.getAttribute("inputfile").ifEmpty { null },
            expression = expression.textContent,
            invalid = expression.getAttribute("invalid").isNotEmpty(),
            predicate = test.getAttribute("predicate") == "true",
            ordered = test.getAttribute("ordered") != "false",
            context = test.getAttribute("context").ifEmpty { null },
            outputs = children(element = test, tag = "output").map {
                ConformanceCase.Output(
                    type = it.getAttribute("type"),
                    text = it.textContent,
                )
            },
        )
    }

    private fun children(
        element: Element,
        tag: String,
    ): List<Element> = (0 until element.childNodes.length)
        .map { element.childNodes.item(it) }
        .filterIsInstance<Element>()
        .filter { it.tagName == tag }
}
