//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.fhir

import dev.ohs.fhir.model.r4.Coding
import dev.ohs.fhir.model.r4.Date
import dev.ohs.fhir.model.r4.DateTime
import dev.ohs.fhir.model.r4.Decimal
import dev.ohs.fhir.model.r4.Integer
import dev.ohs.fhir.model.r4.Quantity
import dev.ohs.fhir.model.r4.Questionnaire
import dev.ohs.fhir.model.r4.Time
import dev.ohs.fhir.model.r4.Uri
import org.grovealliance.foundation.andThen
import org.grovealliance.foundation.mapAll
import org.grovealliance.foundation.orFailure
import org.grovealliance.questionnaire.internal.model.GroveAnswerValue
import org.grovealliance.questionnaire.internal.model.GroveTaskKind
import dev.ohs.fhir.model.r4.Boolean as FhirBoolean
import dev.ohs.fhir.model.r4.String as FhirString

/**
 * Maps the `initial` values and initially selected options of a FHIR item to the answer its task
 * starts with.
 */
internal class FhirInitialValueMapper(
    private val extensions: FhirExtensionReader,
    private val values: FhirValueMapper,
) {

    /**
     * The answer [item] starts with; a failure for an initial value [kind] can't hold.
     */
    fun map(
        item: Questionnaire.Item,
        kind: GroveTaskKind,
    ): Result<GroveAnswerValue?> = when (kind) {
        is GroveTaskKind.Choice -> initialChoice(item, kind)
        is GroveTaskKind.Custom -> Result.success(kind.initialAnswer())
        else -> initialValue(item)
    }

    private fun initialValue(item: Questionnaire.Item): Result<GroveAnswerValue?> {
        val initial = item.initial.firstOrNull()?.value?.value ?: return Result.success(null)
        val unsupported = {
            FhirMappingError("Unsupported or empty initial value '${initial::class.simpleName}' on '${item.linkId.value}'")
        }
        return when (initial) {
            is Coding -> FhirMappingError.failure("Initial coding on the non-choice item '${item.linkId.value}'")
            is Date, is DateTime, is Time -> values.mapTemporal(initial).andThen { temporal ->
                temporal?.let { GroveAnswerValue.Temporal(it) }.orFailure(unsupported)
            }
            else -> (numericAnswer(initial) ?: otherAnswer(initial)).orFailure(unsupported)
        }
    }

    private fun numericAnswer(value: Any): GroveAnswerValue? = when (value) {
        is Integer -> value.value?.let { GroveAnswerValue.Number(it.toDouble()) }
        is Decimal -> extensions.decimalOf(value)?.let { GroveAnswerValue.Number(it.toDouble()) }
        is Quantity -> extensions.decimalOf(value.value)?.let { GroveAnswerValue.Number(it.toDouble()) }
        else -> null
    }

    private fun otherAnswer(value: Any): GroveAnswerValue? = when (value) {
        is FhirBoolean -> value.value?.let { GroveAnswerValue.YesNo(it) }
        is FhirString -> value.value?.let { GroveAnswerValue.Text(it) }
        is Uri -> value.value?.let { GroveAnswerValue.Text(it) }
        else -> null
    }

    private fun initialChoice(
        item: Questionnaire.Item,
        kind: GroveTaskKind.Choice,
    ): Result<GroveAnswerValue?> {
        val preselected = item.answerOption.withIndex()
            .filter { it.value.initialSelected?.value == true }
            .mapNotNull { kind.options.getOrNull(it.index)?.id }
        val codings = item.initial
            .mapNotNull { it.value.value as? Coding }
            .mapNotNull { coding -> coding.code?.value?.let { code -> coding to code } }
        return codings.mapAll { (coding, code) ->
            option(kind, coding.system?.value, code).andThen { option ->
                option?.id.orFailure {
                    FhirMappingError("Initial coding '$code' is not one of the answer options of '${item.linkId.value}'")
                }
            }
        }.map { coded ->
            val selected = (preselected + coded).toSet()
            if (selected.isEmpty()) null else GroveAnswerValue.Choice(selected = selected, other = null)
        }
    }

    private fun option(
        kind: GroveTaskKind.Choice,
        system: String?,
        code: String,
    ): Result<GroveTaskKind.Choice.Option?> {
        if (system != null) return Result.success(kind.options.firstOrNull { it.coding?.system == system && it.coding.code == code })
        val candidates = kind.options.filter { it.id == code || it.coding?.code == code }
        return if (candidates.size > 1) {
            FhirMappingError.failure("Code-only choice '$code' is ambiguous across options: ${candidates.map { it.id }.sorted()}")
        } else {
            Result.success(candidates.firstOrNull())
        }
    }
}
