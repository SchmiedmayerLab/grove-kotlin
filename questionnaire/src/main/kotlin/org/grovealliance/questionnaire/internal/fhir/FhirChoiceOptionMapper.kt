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
import dev.ohs.fhir.model.r4.Integer
import dev.ohs.fhir.model.r4.Questionnaire
import dev.ohs.fhir.model.r4.Time
import dev.ohs.fhir.model.r4.ValueSet
import kotlinx.datetime.toJavaLocalTime
import org.grovealliance.foundation.andThen
import org.grovealliance.foundation.mapAll
import org.grovealliance.foundation.orFailure
import org.grovealliance.foundation.zip
import org.grovealliance.questionnaire.QuestionnaireValueSetSource
import org.grovealliance.questionnaire.internal.model.GroveLocalizedText
import org.grovealliance.questionnaire.internal.model.GroveTaskKind
import java.time.format.DateTimeFormatter
import dev.ohs.fhir.model.r4.String as FhirString

/**
 * Maps the `answerOption`s of a choice item, or the value set it names, to choice options.
 */
internal class FhirChoiceOptionMapper(
    private val extensions: FhirExtensionReader,
    private val values: FhirValueMapper,
    private val valueSets: QuestionnaireValueSetSource?,
) {

    /**
     * The options of [item], whose `answerValueSet` names one of [questionnaire]'s contained value sets
     * or a value set the [QuestionnaireValueSetSource] supplies; a failure when there are none or they
     * cannot be resolved.
     */
    fun map(
        item: Questionnaire.Item,
        questionnaire: Questionnaire,
    ): Result<List<GroveTaskKind.Choice.Option>> =
        item.answerValueSet?.value?.let { valueSetOptions(it, item, questionnaire) } ?: answerOptions(item)

    private fun answerOptions(item: Questionnaire.Item): Result<List<GroveTaskKind.Choice.Option>> {
        if (item.answerOption.isEmpty()) return FhirMappingError.failure("Choice '${item.linkId.value}' has no answerOption")
        return item.answerOption.mapAll { option ->
            val prefix = values.mapLocalized(option.extension, FhirUrls.OPTION_PREFIX)
            answerOption(option, item).map { unprefixed ->
                val title = prefix?.let { GroveLocalizedText.joined(listOf(it, unprefixed.title), separator = " ") }
                title?.let { unprefixed.copy(title = it) } ?: unprefixed
            }
        }
    }

    private fun answerOption(
        option: Questionnaire.Item.AnswerOption,
        item: Questionnaire.Item,
    ): Result<GroveTaskKind.Choice.Option> = when (val value = option.value.value) {
        is Coding -> codingOption(option, value, item)
        is Integer -> plainOption("integer", value.value?.toString(), item) {
            value.value.orFailure { FhirMappingError("Answer option of '${item.linkId.value}' has an empty integer") }
                .map { GroveTaskKind.Choice.Option.AnswerValue.Integer(it) }
        }
        is Date -> plainOption("date", value.value?.toString(), item) { temporalAnswer(value, "date", item) }
        is Time -> plainOption("time", value.value?.toJavaLocalTime()?.format(TIME), item) { temporalAnswer(value, "time", item) }
        is FhirString -> value.value
            .orFailure { FhirMappingError("Answer option of '${item.linkId.value}' has an empty string") }
            .map { text ->
                GroveTaskKind.Choice.Option(
                    id = "string|$text",
                    title = values.mapLocalized(value) ?: values.mapPlainText(text),
                    subtitle = GroveLocalizedText.Empty,
                    coding = null,
                    answerValue = GroveTaskKind.Choice.Option.AnswerValue.Text(text),
                    weight = null,
                    isExclusive = false,
                )
            }
        else -> FhirMappingError.failure("Unsupported answer option value '${value::class.simpleName}' on '${item.linkId.value}'")
    }

    private fun temporalAnswer(
        value: Any,
        type: String,
        item: Questionnaire.Item,
    ): Result<GroveTaskKind.Choice.Option.AnswerValue> = values.mapTemporal(value).andThen { temporal ->
        temporal.orFailure { FhirMappingError("Invalid $type option on '${item.linkId.value}'") }
            .map { GroveTaskKind.Choice.Option.AnswerValue.Temporal(it) }
    }

    private fun codingOption(
        option: Questionnaire.Item.AnswerOption,
        coding: Coding,
        item: Questionnaire.Item,
    ): Result<GroveTaskKind.Choice.Option> = coding.code?.value.orFailure {
        FhirMappingError("Answer option of '${item.linkId.value}' has a coding without a code")
    }.map { code ->
        GroveTaskKind.Choice.Option(
            id = values.mapOptionId(coding.system?.value, code),
            title = values.mapLocalized(coding.display) ?: values.mapPlainText(code),
            subtitle = GroveLocalizedText.Empty,
            coding = coding.system?.value?.let { GroveTaskKind.Choice.Option.Coding(system = it, code = code) },
            answerValue = null,
            weight = values.mapItemWeight(option.extension) ?: values.mapItemWeight(coding.extension),
            isExclusive = extensions.boolean(option.extension, FhirUrls.OPTION_EXCLUSIVE) == true,
        )
    }

    private inline fun plainOption(
        type: String,
        text: String?,
        item: Questionnaire.Item,
        answerValue: () -> Result<GroveTaskKind.Choice.Option.AnswerValue>,
    ): Result<GroveTaskKind.Choice.Option> = zip(
        text.orFailure { FhirMappingError("Answer option of '${item.linkId.value}' has an empty $type") },
        answerValue(),
    ) { value, answer ->
        GroveTaskKind.Choice.Option(
            id = "$type|$value",
            title = values.mapPlainText(value),
            subtitle = GroveLocalizedText.Empty,
            coding = null,
            answerValue = answer,
            weight = null,
            isExclusive = false,
        )
    }

    private fun valueSetOptions(
        reference: String,
        item: Questionnaire.Item,
        questionnaire: Questionnaire,
    ): Result<List<GroveTaskKind.Choice.Option>> {
        // `#id` names a contained value set; any other canonical resolves through the value set source.
        val valueSet = if (reference.startsWith("#")) {
            values.containedValueSet(questionnaire, reference).orFailure { FhirMappingError("Unable to find answer options '$reference'") }
        } else {
            valueSets?.valueSet(reference)
                .orFailure { FhirMappingError("Unresolvable answerValueSet '$reference' on '${item.linkId.value}'") }
        }
        return valueSet.andThen { valueSet ->
            if (valueSet.expansion?.contains.orEmpty().isNotEmpty()) expansionOptions(valueSet) else composeOptions(valueSet, reference)
        }
    }

    private fun expansionOptions(
        valueSet: ValueSet,
    ): Result<List<GroveTaskKind.Choice.Option>> = valueSet.expansion?.contains.orEmpty().mapAll { entry ->
        zip(
            entry.system?.value.orFailure { FhirMappingError("ValueSet expansion entry without system") },
            entry.code?.value.orFailure { FhirMappingError("ValueSet expansion entry without code") },
        ) { system, code -> codedOption(system, code, values.mapLocalized(entry.display), values.mapItemWeight(entry.extension)) }
    }

    private fun composeOptions(
        valueSet: ValueSet,
        reference: String,
    ): Result<List<GroveTaskKind.Choice.Option>> {
        val includes = valueSet.compose?.include.orEmpty()
        if (includes.isEmpty()) return FhirMappingError.failure("Unable to find answer options '$reference'")
        return includes.mapAll { include ->
            include.system?.value
                .orFailure { FhirMappingError("answerValueSet include without a system is not supported") }
                .andThen { system ->
                    if (include.concept.isEmpty()) {
                        return@andThen FhirMappingError.failure("answerValueSet include without enumerated concepts is not supported")
                    }
                    include.concept.mapAll { concept ->
                        concept.code.value.orFailure { FhirMappingError("Invalid concept in answer option") }.map { code ->
                            codedOption(system, code, values.mapLocalized(concept.display), values.mapItemWeight(concept.extension))
                        }
                    }
                }
        }.map { it.flatten() }
    }

    private fun codedOption(
        system: String,
        code: String,
        display: GroveLocalizedText?,
        weight: Double?,
    ) = GroveTaskKind.Choice.Option(
        id = values.mapOptionId(system, code),
        title = display ?: values.mapPlainText(code),
        subtitle = GroveLocalizedText.Empty,
        coding = GroveTaskKind.Choice.Option.Coding(system = system, code = code),
        answerValue = null,
        weight = weight,
        isExclusive = false,
    )

    private companion object {
        val TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")
    }
}
