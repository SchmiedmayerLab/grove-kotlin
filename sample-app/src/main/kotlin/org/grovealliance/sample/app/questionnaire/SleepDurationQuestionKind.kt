//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.sample.app.questionnaire

import dev.ohs.fhir.model.r4.Code
import dev.ohs.fhir.model.r4.CodeableConcept
import dev.ohs.fhir.model.r4.Decimal
import dev.ohs.fhir.model.r4.FhirDecimal
import dev.ohs.fhir.model.r4.Quantity
import dev.ohs.fhir.model.r4.Questionnaire
import dev.ohs.fhir.model.r4.QuestionnaireResponse.Item.Answer
import dev.ohs.fhir.model.r4.Uri
import dev.ohs.fhir.model.r4.terminologies.QuestionnaireItemType
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.grovealliance.questionnaire.CustomQuestion
import org.grovealliance.questionnaire.QuestionKind
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.WheelPicker
import org.grovealliance.ui.questionnaire.QuestionRow
import org.grovealliance.ui.questionnaire.WheelPickerRow
import java.math.BigDecimal
import dev.ohs.fhir.model.r4.String as FhirString

/**
 * A duration in whole minutes, chosen on hours and minutes wheels. It claims the quantity items marked
 * by the item control `hours-and-minutes` and answers them in minutes.
 */
class SleepDurationQuestionKind : QuestionKind<Unit, Int> {

    override fun parse(item: Questionnaire.Item): Result<Unit>? {
        val isClaimed = item.extension
            .filter { it.url == ITEM_CONTROL_URL }
            .flatMap { (it.value?.value as? CodeableConcept)?.coding.orEmpty() }
            .any { it.system?.value == ITEM_CONTROL_SYSTEM && it.code?.value == ITEM_CONTROL_CODE }
        return when {
            !isClaimed -> null
            item.type.value != QuestionnaireItemType.Quantity ->
                Result.failure(IllegalArgumentException("'${item.linkId.value}' must be a quantity item"))
            else -> Result.success(Unit)
        }
    }

    override fun rows(question: CustomQuestion<Unit, Int>): List<QuestionRow> {
        val current = { question.answer.value ?: DEFAULT_MINUTES }
        return listOf(
            WheelPickerRow(
                label = StringResource("Duration"),
                value = question.derived { minutes -> minutes?.let { StringResource("${it / HOUR} h ${it % HOUR} min") } },
                placeholder = StringResource("Choose"),
                wheels = listOf(
                    WheelPicker(
                        title = "Hours",
                        labels = (0 until HOURS).map { "$it h" },
                        isLooping = false,
                        selection = question.derived { (it ?: DEFAULT_MINUTES) / HOUR },
                        onSelectionChange = { hours -> question.onAnswer(hours * HOUR + current() % HOUR) },
                    ),
                    WheelPicker(
                        title = "Minutes",
                        labels = (0 until HOUR step MINUTE_STEP).map { "$it min" },
                        isLooping = true,
                        selection = question.derived { (it ?: DEFAULT_MINUTES) % HOUR / MINUTE_STEP },
                        onSelectionChange = { step -> question.onAnswer(current() / HOUR * HOUR + step * MINUTE_STEP) },
                    ),
                ),
                onUnfold = { if (question.answer.value == null) question.onAnswer(DEFAULT_MINUTES) },
            ),
        )
    }

    override fun toFhir(
        answer: Int,
        config: Unit,
    ): List<Answer.Value> = listOf(
        Answer.Value.Quantity(
            Quantity(
                value = Decimal(value = FhirDecimal.fromString(answer.toString())),
                unit = FhirString(value = UNIT),
                system = Uri(value = UCUM),
                code = Code(value = UNIT),
            ),
        ),
    )

    override fun fromFhir(
        values: List<Answer.Value>,
        config: Unit,
    ): Result<Int> {
        val quantity = (values.singleOrNull() as? Answer.Value.Quantity)?.value
        val minutes = quantity?.takeIf { it.code?.value == UNIT }?.value?.value?.let { BigDecimal(it.toString()).toInt() }
        return minutes?.let { Result.success(it) } ?: Result.failure(IllegalArgumentException("Not a duration in minutes"))
    }

    override fun validate(
        answer: Int,
        config: Unit,
    ): StringResource? = if (answer > 0) null else StringResource("Choose how long you slept.")

    private fun <T> CustomQuestion<Unit, Int>.derived(transform: (Int?) -> T): StateFlow<T> =
        answer.map(transform).stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = transform(answer.value),
        )

    private companion object {
        const val ITEM_CONTROL_URL = "http://hl7.org/fhir/StructureDefinition/questionnaire-itemControl"
        const val ITEM_CONTROL_SYSTEM = "https://grovealliance.org/fhir/CodeSystem/item-control"
        const val ITEM_CONTROL_CODE = "hours-and-minutes"
        const val UCUM = "http://unitsofmeasure.org"
        const val UNIT = "min"
        const val HOUR = 60
        const val HOURS = 24
        const val MINUTE_STEP = 5
        const val DEFAULT_MINUTES = 8 * HOUR
    }
}
