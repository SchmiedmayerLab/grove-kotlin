//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire

import dev.ohs.fhir.model.r4.Questionnaire
import dev.ohs.fhir.model.r4.QuestionnaireResponse
import org.grovealliance.questionnaire.internal.model.QuestionKinds
import org.grovealliance.questionnaire.internal.validation.QuestionnaireValidatorFactory

/**
 * Checks whether a FHIR questionnaire can be shown and answered with [QuestionnaireScreen].
 * Available through the module's configuration, or standalone with [create]:
 * ```kotlin
 * assertThat(QuestionnaireValidator.create().validate(questionnaire).issues).isEmpty()
 * ```
 */
interface QuestionnaireValidator {

    /**
     * The issues of [questionnaire] before any answer.
     */
    fun validate(questionnaire: Questionnaire): QuestionnaireValidation

    /**
     * The issues of [questionnaire] when answered as [response]; the validation's response includes
     * calculated values.
     */
    fun validate(
        questionnaire: Questionnaire,
        response: QuestionnaireResponse,
    ): QuestionnaireValidation

    companion object {

        /**
         * A validator outside the module's configuration, using the system's time and locale.
         *
         * @param questionKinds the app-defined kinds of question the questionnaires may ask
         * @param valueSets supplies the value sets questionnaires name by canonical; without one, only
         *   contained value sets resolve
         */
        fun create(
            vararg questionKinds: QuestionKind<*, *>,
            valueSets: QuestionnaireValueSetSource? = null,
        ): QuestionnaireValidator = QuestionnaireValidatorFactory.create(
            valueSets = valueSets,
            questionKinds = QuestionKinds(kinds = questionKinds.toList()),
        )
    }
}
