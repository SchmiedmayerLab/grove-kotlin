//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import java.math.BigDecimal

/**
 * A FHIR resource, or part of one, in its JSON shape: what FHIRPath expressions navigate.
 */
sealed class FhirPathNode {

    /**
     * A JSON object, keyed by element name.
     */
    data class ObjectNode(val members: Map<String, FhirPathNode>) : FhirPathNode()

    /**
     * A JSON array.
     */
    data class ArrayNode(val elements: List<FhirPathNode>) : FhirPathNode()

    /**
     * A JSON string.
     */
    data class StringNode(val value: String) : FhirPathNode()

    /**
     * A JSON number.
     *
     * @param value the number without trailing zeros when read through [from], so equal numbers compare equal
     */
    data class NumberNode(val value: BigDecimal) : FhirPathNode()

    /**
     * A JSON boolean.
     */
    data class BooleanNode(val value: Boolean) : FhirPathNode()

    /**
     * JSON `null`.
     */
    data object NullNode : FhirPathNode()

    /**
     * Every child node, members in key order, with arrays flattened into their elements and `null` members left
     * out.
     */
    internal val allChildren: List<FhirPathNode>
        get() = when (this) {
            is ObjectNode -> members.entries.sortedBy { it.key }.flatMap { it.value.flattened }
            is ArrayNode -> elements
            is StringNode, is NumberNode, is BooleanNode, NullNode -> emptyList()
        }

    /**
     * Every node below this one, depth-first: each child followed by its own descendants.
     */
    internal val allDescendants: List<FhirPathNode>
        get() {
            val descendants = mutableListOf<FhirPathNode>()
            val pending = ArrayDeque(allChildren.reversed())
            while (pending.isNotEmpty()) {
                val node = pending.removeLast()
                descendants.add(node)
                if (node is ObjectNode) {
                    pending.addAll(node.allChildren.reversed())
                }
            }
            return descendants
        }

    private val flattened: List<FhirPathNode>
        get() = when (this) {
            is ArrayNode -> elements
            NullNode -> emptyList()
            is ObjectNode, is StringNode, is NumberNode, is BooleanNode -> listOf(this)
        }

    /**
     * The node's children for an element [name], arrays flattened and nothing for a `null` member. A choice
     * element's name also matches its typed keys: `value` matches `valueQuantity` and `valueString`, in key order.
     */
    fun children(name: String): List<FhirPathNode> {
        if (this !is ObjectNode) return emptyList()
        members[name]?.let { return it.flattened }
        return members.entries
            .filter { (key, _) -> key.length > name.length && key.startsWith(name) && key[name.length].isUpperCase() }
            .sortedBy { it.key }
            .flatMap { it.value.flattened }
    }

    /**
     * The first child named [name], if it is a string.
     */
    fun stringMember(name: String): String? = (children(name = name).firstOrNull() as? StringNode)?.value

    companion object {

        /**
         * The node tree of a JSON element, typically a FHIR resource encoded to JSON.
         */
        fun from(json: JsonElement): FhirPathNode = when (json) {
            is JsonObject -> ObjectNode(members = json.mapValues { from(json = it.value) })
            is JsonArray -> ArrayNode(elements = json.map { from(json = it) })
            JsonNull -> NullNode
            is JsonPrimitive -> when {
                json.isString -> StringNode(value = json.content)
                json.booleanOrNull != null -> BooleanNode(value = json.content.toBooleanStrict())
                else -> NumberNode(value = BigDecimal(json.content).stripTrailingZeros())
            }
        }

        /**
         * The node tree of JSON text, failing with [FhirPathEvaluationError.MalformedInput] when it is not JSON.
         */
        fun parse(json: String): Result<FhirPathNode> = runCatching { from(json = Json.parseToJsonElement(json)) }
            .fold(
                onSuccess = { Result.success(it) },
                onFailure = { Result.failure(FhirPathEvaluationError.MalformedInput(detail = it.message.orEmpty())) },
            )
    }
}
