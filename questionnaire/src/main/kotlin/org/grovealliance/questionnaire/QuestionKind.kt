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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import org.grovealliance.ui.DialogComposableContent
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.questionnaire.QuestionRow

/**
 * A kind of question an app adds to the ones [QuestionnaireScreen] asks: it claims the FHIR items it
 * recognises, answers them through rows of its own, and writes its answers as FHIR answers. Register
 * one with [QuestionnaireConfigurationBuilder.questionKind].
 *
 * An enable condition on a question of this kind compares the FHIR answer values [toFhir] writes, by
 * the FHIR rules for their types.
 *
 * @param Config the settings a question of this kind reads from its item
 * @param Answer the answer a question of this kind collects
 */
interface QuestionKind<Config : Any, Answer : Any> {

    /**
     * The settings of [item] as a question of this kind; `null` when the item is not of this kind, a
     * failure when it is but its settings are broken.
     */
    fun parse(item: Questionnaire.Item): Result<Config>?

    /**
     * The rows on the card of [question], following its answer as it changes.
     */
    fun rows(question: CustomQuestion<Config, Answer>): List<QuestionRow>

    /**
     * The FHIR answer values [answer] is written as, in the response.
     */
    fun toFhir(
        answer: Answer,
        config: Config,
    ): List<QuestionnaireResponse.Item.Answer.Value>

    /**
     * The answer the FHIR answer [values] of a response give; a failure when they can't answer a
     * question of this kind.
     */
    fun fromFhir(
        values: List<QuestionnaireResponse.Item.Answer.Value>,
        config: Config,
    ): Result<Answer>

    /**
     * Why [answer] isn't accepted, or `null` when it is.
     */
    fun validate(
        answer: Answer,
        config: Config,
    ): StringResource? = null

    /**
     * The answer a question with [config] starts with, if any.
     */
    fun initialAnswer(config: Config): Answer? = null
}

/**
 * A question of a [QuestionKind], as its rows see it.
 *
 * @param id the item's `linkId`
 * @param title the question's text, as the card heads it, if it has one
 * @param answer the current answer, `null` while there is none
 * @param scope lives as long as the card; for flows the rows derive from [answer]
 * @param onAnswer called with the new answer, `null` to take it back
 * @param showDialog shows a dialog over the questionnaire
 */
data class CustomQuestion<Config : Any, Answer : Any>(
    val id: String,
    val title: StringResource?,
    val config: Config,
    val answer: StateFlow<Answer?>,
    val scope: CoroutineScope,
    val onAnswer: (Answer?) -> Unit,
    val showDialog: (DialogComposableContent) -> Unit,
)
