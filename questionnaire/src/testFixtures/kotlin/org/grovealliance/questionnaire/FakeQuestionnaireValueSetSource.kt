//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire

import dev.ohs.fhir.model.r4.ValueSet

/**
 * A [QuestionnaireValueSetSource] supplying the value sets set by [setValueSet], and recording the
 * canonicals it was asked for.
 */
class FakeQuestionnaireValueSetSource : QuestionnaireValueSetSource {
    private val valueSets = mutableMapOf<String, ValueSet>()
    private val askedCanonicals = mutableListOf<String>()

    /**
     * The canonicals asked for, in order.
     */
    val requestedCanonicals: List<String> get() = askedCanonicals.toList()

    /**
     * Supplies [valueSet] for [canonical] from now on.
     */
    fun setValueSet(
        canonical: String,
        valueSet: ValueSet,
    ) {
        valueSets[canonical] = valueSet
    }

    override fun valueSet(canonical: String): ValueSet? {
        askedCanonicals += canonical
        return valueSets[canonical]
    }
}
