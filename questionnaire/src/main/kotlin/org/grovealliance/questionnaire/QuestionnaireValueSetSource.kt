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
 * Supplies the value sets that questionnaires name by canonical in `answerValueSet`, such as ones the
 * app ships. A questionnaire naming a value set it cannot supply is refused.
 *
 * A value set's `expansion` provides the options when it has entries; otherwise every `compose`
 * include must name a system and enumerate its concepts.
 */
interface QuestionnaireValueSetSource {

    /**
     * The value set [canonical] names, as the questionnaire writes it (with or without `|version`),
     * or `null` when it is unknown.
     */
    fun valueSet(canonical: String): ValueSet?
}
