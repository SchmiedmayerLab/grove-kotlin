//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire

import dev.ohs.fhir.model.r4.Questionnaire
import dev.ohs.fhir.model.r4.QuestionnaireResponse.Item.Answer
import org.grovealliance.questionnaire.fixtures.QuantityFixtures
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.questionnaire.QuestionRow
import java.math.BigDecimal

/**
 * A [QuestionKind] asking for a length in whole inches above zero, written as a quantity in
 * [INCHES]. It claims the items set by [setClaimed], fails on those set by [setBroken], starts with
 * the answer set by [setInitialAnswer], and records the questions it drew rows for. Its settings are
 * the item's `linkId`.
 */
class FakeQuestionKind : QuestionKind<String, Int> {
    private val claimed = mutableSetOf<String>()
    private val broken = mutableSetOf<String>()
    private val drawn = mutableListOf<CustomQuestion<String, Int>>()
    private var initial: Int? = null

    /**
     * The questions rows were drawn for, in order.
     */
    val questions: List<CustomQuestion<String, Int>> get() = drawn.toList()

    /**
     * Claims the item with [linkId] from now on.
     */
    fun setClaimed(linkId: String) {
        claimed += linkId
    }

    /**
     * Claims the item with [linkId] from now on, failing to read its settings.
     */
    fun setBroken(linkId: String) {
        broken += linkId
    }

    /**
     * Starts every question with [inches] from now on, or without an answer for `null`.
     */
    fun setInitialAnswer(inches: Int?) {
        initial = inches
    }

    override fun parse(item: Questionnaire.Item): Result<String>? {
        val linkId = item.linkId.value ?: return null
        return when (linkId) {
            in broken -> Result.failure(IllegalArgumentException("Broken length item '$linkId'"))
            in claimed -> Result.success(linkId)
            else -> null
        }
    }

    override fun rows(question: CustomQuestion<String, Int>): List<QuestionRow> {
        drawn += question
        return emptyList()
    }

    override fun toFhir(
        answer: Int,
        config: String,
    ): List<Answer.Value> = listOf(
        Answer.Value.Quantity(
            QuantityFixtures.create(
                value = answer.toDouble(),
                system = UCUM,
                code = INCHES,
            ),
        ),
    )

    override fun fromFhir(
        values: List<Answer.Value>,
        config: String,
    ): Result<Int> = (values.singleOrNull() as? Answer.Value.Quantity)?.value
        ?.takeIf { it.code?.value == INCHES }
        ?.value
        ?.value
        ?.let { Result.success(BigDecimal(it.toString()).toInt()) }
        ?: Result.failure(IllegalArgumentException("Not a length in inches"))

    override fun validate(
        answer: Int,
        config: String,
    ): StringResource? = if (answer > 0) null else StringResource(NOT_POSITIVE)

    override fun initialAnswer(config: String): Int? = initial

    companion object {
        const val INCHES = "[in_i]"
        const val UCUM = "http://unitsofmeasure.org"
        const val NOT_POSITIVE = "Enter a length above zero."
    }
}
