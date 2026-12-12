//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path

import java.util.concurrent.ConcurrentHashMap

/**
 * Keeps `%constant.descendants()` between evaluations whose constants stay the same, such as every expression of a
 * questionnaire over the questionnaire itself, so the walk over all its elements happens once. Safe to share between
 * threads.
 *
 * @param constants the names of the constants whose values stay the same for the cache's lifetime
 * @param parent where the descendants of other constants are kept, if anywhere: a questionnaire's cache outlives
 * every state of its answers
 */
class FhirPathDescendantsCache(
    private val constants: Set<String>,
    private val parent: FhirPathDescendantsCache? = null,
) {

    private val descendants = ConcurrentHashMap<String, List<FhirPathValue>>()
    private val positions = ConcurrentHashMap<String, Map<String, List<Int>>>()

    /**
     * Whether the descendants of the constant [name] are kept here or further up.
     */
    internal fun keeps(name: String): Boolean = name in constants || parent?.keeps(name = name) == true

    /**
     * The descendants of the constant [name], from [walk] the first time they are asked for.
     */
    internal fun descendants(
        name: String,
        walk: () -> List<FhirPathValue>,
    ): List<FhirPathValue> {
        if (name !in constants && parent != null) {
            return parent.descendants(
                name = name,
                walk = walk,
            )
        }
        return descendants[name] ?: walk().also { descendants[name] = it }
    }

    /**
     * The descendants of the constant [name] whose [member] is one string among [literals], in document order:
     * what `%name.descendants().where(member = 'literal')` selects, found through an index of the member built the
     * first time it is asked for.
     */
    internal fun descendants(
        name: String,
        member: String,
        literals: Set<String>,
        walk: () -> List<FhirPathValue>,
    ): List<FhirPathValue> {
        if (name !in constants && parent != null) {
            return parent.descendants(
                name = name,
                member = member,
                literals = literals,
                walk = walk,
            )
        }
        val all = descendants(
            name = name,
            walk = walk,
        )
        val key = "$name\u0000$member"
        val index = positions[key] ?: all.withIndex()
            .mapNotNull { (position, value) -> value.singleStringMember(name = member)?.let { it to position } }
            .groupBy(keySelector = { it.first }, valueTransform = { it.second })
            .also { positions[key] = it }
        val found = literals.flatMap { index[it].orEmpty() }
        return (if (literals.size > 1) found.sorted() else found).map { all[it] }
    }
}
