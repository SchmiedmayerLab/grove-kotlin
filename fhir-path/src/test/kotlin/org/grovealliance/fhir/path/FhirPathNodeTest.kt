//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class FhirPathNodeTest {

    @Test
    fun `reads every kind of JSON value`() {
        // when
        val node = node(json = """{"o": {}, "a": [1], "s": "x", "n": 1.5, "b": true, "z": null}""")

        // then
        val members = (node as FhirPathNode.ObjectNode).members
        assertThat(members["o"]).isInstanceOf(FhirPathNode.ObjectNode::class.java)
        assertThat(members["a"]).isInstanceOf(FhirPathNode.ArrayNode::class.java)
        assertThat(members["s"]).isEqualTo(node(json = "\"x\""))
        assertThat(members["n"]).isInstanceOf(FhirPathNode.NumberNode::class.java)
        assertThat(members["b"]).isInstanceOf(FhirPathNode.BooleanNode::class.java)
        assertThat(members["z"]).isEqualTo(FhirPathNode.NullNode)
    }

    @Test
    fun `reads numbers equal however many trailing zeros they are written with`() {
        // when
        val written = node(json = "1.50")

        // then
        assertThat(written).isEqualTo(node(json = "1.5"))
    }

    @Test
    fun `fails on text that is not JSON`() {
        // when
        val result = FhirPathNode.parse(json = "{")

        // then
        assertThat(result.exceptionOrNull()).isInstanceOf(FhirPathEvaluationError.MalformedInput::class.java)
    }

    @Test
    fun `flattens an array member into its elements and leaves out a null member`() {
        // given
        val node = node(json = """{"given": ["a", null, "b"], "family": null}""")

        // when
        val given = node.children(name = "given")
        val family = node.children(name = "family")

        // then
        assertThat(given).containsExactly(node(json = "\"a\""), FhirPathNode.NullNode, node(json = "\"b\"")).inOrder()
        assertThat(family).isEmpty()
    }

    @Test
    fun `matches a choice element by its typed keys in key order`() {
        // given
        val node = node(json = """{"valueString": "s", "valueBoolean": true, "valueset": "no"}""")

        // when
        val children = node.children(name = "value")

        // then
        assertThat(children).containsExactly(node(json = "true"), node(json = "\"s\"")).inOrder()
    }

    @Test
    fun `prefers a member named exactly over typed keys`() {
        // given
        val node = node(json = """{"value": 1, "valueString": "s"}""")

        // when
        val children = node.children(name = "value")

        // then
        assertThat(children).containsExactly(node(json = "1"))
    }

    @Test
    fun `has no children unless it is an object`() {
        // given
        val node = node(json = """[{"a": 1}]""")

        // when
        val children = node.children(name = "a")

        // then
        assertThat(children).isEmpty()
    }

    @Test
    fun `lists all children in key order with arrays flattened`() {
        // given
        val node = node(json = """{"b": [2, 3], "a": 1, "c": null}""")

        // when
        val children = node.allChildren

        // then
        assertThat(children).containsExactly(node(json = "1"), node(json = "2"), node(json = "3")).inOrder()
    }

    @Test
    fun `lists descendants depth first`() {
        // given
        val node = node(json = """{"a": {"c": 3, "b": 2}, "d": 4}""")

        // when
        val descendants = node.allDescendants

        // then
        assertThat(descendants).containsExactly(
            node(json = """{"c": 3, "b": 2}"""),
            node(json = "2"),
            node(json = "3"),
            node(json = "4"),
        ).inOrder()
    }

    @Test
    fun `reads a string member and nothing else`() {
        // given
        val node = node(json = """{"code": "mg", "value": 1}""")

        // when
        val code = node.stringMember(name = "code")
        val value = node.stringMember(name = "value")

        // then
        assertThat(code).isEqualTo("mg")
        assertThat(value).isNull()
    }

    private fun node(json: String) = FhirPathNode.parse(json = json).getOrThrow()
}
