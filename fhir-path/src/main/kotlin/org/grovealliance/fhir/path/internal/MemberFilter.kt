//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path.internal

import org.grovealliance.fhir.path.FhirPathValue

/**
 * `where` criteria that compare one [member] of the element to string [literals] (`linkId = 'a'`, optionally
 * `or`-ed): an element matches when that member is a single string among them, which is exactly when the criteria
 * evaluate to `true` on it.
 */
internal data class MemberFilter(
    val member: String,
    val literals: Set<String>,
) {

    fun matches(value: FhirPathValue): Boolean = value.singleStringMember(name = member) in literals
}
