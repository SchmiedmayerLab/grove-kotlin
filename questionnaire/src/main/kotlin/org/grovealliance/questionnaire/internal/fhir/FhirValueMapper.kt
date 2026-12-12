//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.fhir

import dev.ohs.fhir.model.r4.Code
import dev.ohs.fhir.model.r4.CodeableConcept
import dev.ohs.fhir.model.r4.Coding
import dev.ohs.fhir.model.r4.Date
import dev.ohs.fhir.model.r4.DateTime
import dev.ohs.fhir.model.r4.Decimal
import dev.ohs.fhir.model.r4.Expression
import dev.ohs.fhir.model.r4.Extension
import dev.ohs.fhir.model.r4.FhirDate
import dev.ohs.fhir.model.r4.FhirDateTime
import dev.ohs.fhir.model.r4.Questionnaire
import dev.ohs.fhir.model.r4.Time
import dev.ohs.fhir.model.r4.ValueSet
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.toJavaLocalDateTime
import kotlinx.datetime.toJavaLocalTime
import org.grovealliance.foundation.andThen
import org.grovealliance.foundation.mapAll
import org.grovealliance.foundation.orFailure
import org.grovealliance.foundation.zip
import org.grovealliance.questionnaire.internal.model.GroveExpressionVariable
import org.grovealliance.questionnaire.internal.model.GroveLocalizedText
import org.grovealliance.questionnaire.internal.model.GroveObservationExtraction
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireTask
import org.grovealliance.questionnaire.internal.model.GroveTemporalValue
import java.time.LocalDate
import java.time.LocalDateTime
import dev.ohs.fhir.model.r4.Boolean as FhirBoolean
import dev.ohs.fhir.model.r4.String as FhirString

/**
 * Maps FHIR values shared by many elements (texts, dates, codes, concepts, variables and
 * observation extraction) to the questionnaire model.
 */
internal class FhirValueMapper(private val extensions: FhirExtensionReader) {

    /**
     * [text] with the translations its `translation` extensions carry, or `null` without a value.
     */
    fun mapLocalized(text: FhirString?): GroveLocalizedText? {
        val base = text?.value ?: return null
        val translations = extensions.all(text.extension, FhirUrls.TRANSLATION).mapNotNull { translation ->
            val language = extensions.stringOf(extensions.valueOf(extensions.sub(translation, "lang")))
            val content = extensions.stringOf(extensions.valueOf(extensions.sub(translation, "content")))
            if (language != null && content != null) language to content else null
        }
        return GroveLocalizedText(base = base, translations = translations.toMap())
    }

    /**
     * [text] without translations, for texts the questionnaire does not translate, such as codes.
     */
    fun mapPlainText(text: String): GroveLocalizedText = GroveLocalizedText(base = text, translations = emptyMap())

    /**
     * The string value of the first extension with [url] as a localized text, or `null`.
     */
    fun mapLocalized(
        extensions: List<Extension>,
        url: String,
    ): GroveLocalizedText? = mapLocalized(this.extensions.value(extensions, url) as? FhirString)

    /**
     * A date, time or date-time [value] as a temporal value, `null` for other or empty values. A
     * partial date counts from its first day.
     */
    fun mapTemporal(value: Any?): Result<GroveTemporalValue?> = Result.success(
        when (value) {
            is Date -> when (val date = value.value) {
                is FhirDate.Year -> GroveTemporalValue.Date(LocalDate.of(date.value, 1, 1))
                is FhirDate.YearMonth -> GroveTemporalValue.Date(LocalDate.of(date.value.year, date.value.month.ordinal + 1, 1))
                is FhirDate.Date -> GroveTemporalValue.Date(date.date.toJavaLocalDate())
                null -> null
            }
            is DateTime -> value.value?.let { GroveTemporalValue.DateTime(mapDateTime(it)) }
            is Time -> value.value?.let { GroveTemporalValue.Time(it.toJavaLocalTime()) }
            else -> null
        },
    )

    /**
     * The local date and time [value] states, without its offset; a partial date-time counts from
     * its first moment.
     */
    fun mapDateTime(value: FhirDateTime): LocalDateTime = when (value) {
        is FhirDateTime.Year -> LocalDate.of(value.value, 1, 1).atStartOfDay()
        is FhirDateTime.YearMonth -> LocalDate.of(value.value.year, value.value.month.ordinal + 1, 1).atStartOfDay()
        is FhirDateTime.Date -> value.date.toJavaLocalDate().atStartOfDay()
        is FhirDateTime.DateTime -> value.dateTime.toJavaLocalDateTime().withNano(0)
    }

    /**
     * [coding] as a task code, or `null` without a code.
     */
    fun mapCode(coding: Coding): GroveQuestionnaireTask.Code? = coding.code?.value?.let { code ->
        GroveQuestionnaireTask.Code(system = coding.system?.value, code = code, display = mapLocalized(coding.display))
    }

    /**
     * The codes of [codings] that have one.
     */
    fun mapCodes(codings: List<Coding>): List<GroveQuestionnaireTask.Code> = codings.mapNotNull(::mapCode)

    /**
     * [concept] as an observation concept.
     */
    fun mapConcept(concept: CodeableConcept): GroveObservationExtraction.Concept = GroveObservationExtraction.Concept(
        codes = mapCodes(concept.coding),
        text = mapLocalized(concept.text),
    )

    /**
     * The identifier of a choice option or coded condition value: `system|code`, or the bare code
     * without a system.
     */
    fun mapOptionId(
        system: String?,
        code: String,
    ): String = system?.let { "$it|$code" } ?: code

    /**
     * The score of an option or concept (`itemWeight`, or the older `ordinalValue`), or `null`.
     */
    fun mapItemWeight(extensions: List<Extension>): Double? = listOf(FhirUrls.ITEM_WEIGHT, FhirUrls.ORDINAL_VALUE)
        .firstNotNullOfOrNull { url -> this.extensions.decimalOf(this.extensions.value(extensions, url) as? Decimal)?.toDouble() }

    /**
     * The `variable` extensions among [extensions] as expression variables.
     */
    fun mapVariables(extensions: List<Extension>): Result<List<GroveExpressionVariable>> =
        this.extensions.all(extensions, FhirUrls.VARIABLE).mapAll { extension ->
            val expression = this.extensions.valueOf(extension) as? Expression
                ?: return@mapAll FhirMappingError.failure("Malformed variable extension")
            val name = expression.name?.value.orFailure { FhirMappingError("Variable without a name") }
            zip(name, this.extensions.fhirPath(expression)) { name, text ->
                GroveExpressionVariable(name = name, expression = text)
            }
        }

    /**
     * The SDC observation extraction [extensions] declare, or `null` when they declare none.
     */
    fun mapObservationExtraction(extensions: List<Extension>): Result<GroveObservationExtraction?> {
        val categories = this.extensions.all(extensions, FhirUrls.OBSERVATION_EXTRACT_CATEGORY).mapAll { category ->
            (this.extensions.valueOf(category) as? CodeableConcept)
                .orFailure { FhirMappingError("An observation-extract-category must carry a CodeableConcept") }
                .map(::mapConcept)
        }
        val markings = this.extensions.all(extensions, FhirUrls.OBSERVATION_EXTRACT)
        return categories.andThen { concepts ->
            when {
                markings.size > 1 -> FhirMappingError.failure("An item declares more than one observationExtract marking")
                markings.isEmpty() -> Result.success(
                    concepts.takeIf { it.isNotEmpty() }?.let { GroveObservationExtraction(marking = null, categories = it) },
                )
                else -> marking(this.extensions.valueOf(markings.single())).map {
                    GroveObservationExtraction(marking = it, categories = concepts)
                }
            }
        }
    }

    private fun marking(value: Any?): Result<GroveObservationExtraction.Marking> = when (value) {
        is FhirBoolean -> Result.success(GroveObservationExtraction.Marking.Extracts(value.value == true))
        is Code -> Result.success(GroveObservationExtraction.Marking.Relation(value.value.orEmpty()))
        else -> FhirMappingError.failure("An observationExtract marking must be a boolean or a code")
    }

    /**
     * The value set contained in [questionnaire] that [reference] (`#id`) points to, or `null`.
     */
    fun containedValueSet(
        questionnaire: Questionnaire,
        reference: String,
    ): ValueSet? = questionnaire.contained
        .filterIsInstance<ValueSet>()
        .firstOrNull { "#${it.id}" == reference || it.id == reference }
}
