//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.fhir

import dev.ohs.fhir.model.r4.Canonical
import dev.ohs.fhir.model.r4.Code
import dev.ohs.fhir.model.r4.CodeableConcept
import dev.ohs.fhir.model.r4.Coding
import dev.ohs.fhir.model.r4.Decimal
import dev.ohs.fhir.model.r4.Integer
import dev.ohs.fhir.model.r4.Quantity
import dev.ohs.fhir.model.r4.Questionnaire
import dev.ohs.fhir.model.r4.terminologies.QuestionnaireItemType
import org.grovealliance.foundation.andThen
import org.grovealliance.foundation.mapAll
import org.grovealliance.foundation.orFailure
import org.grovealliance.foundation.zip
import org.grovealliance.questionnaire.QuestionKind
import org.grovealliance.questionnaire.internal.model.GroveLocalizedText
import org.grovealliance.questionnaire.internal.model.GroveTaskKind
import org.grovealliance.questionnaire.internal.model.GroveTemporalValue
import org.grovealliance.questionnaire.internal.model.QuestionKinds
import java.util.regex.PatternSyntaxException
import dev.ohs.fhir.model.r4.String as FhirString

/**
 * Maps the type and settings of a FHIR item to its [GroveTaskKind]. An unknown item control leaves
 * the item's standard kind.
 */
internal class FhirTaskKindMapper(
    private val extensions: FhirExtensionReader,
    private val values: FhirValueMapper,
    private val options: FhirChoiceOptionMapper,
    private val questionKinds: QuestionKinds,
) {

    /**
     * The kind of [item] of [questionnaire]; a failure for a group, an unsupported type or broken settings.
     */
    fun map(
        item: Questionnaire.Item,
        questionnaire: Questionnaire,
    ): Result<GroveTaskKind> = custom(item) ?: when (item.type.value) {
        QuestionnaireItemType.Display -> values.mapLocalized(item.text)
            .orFailure { FhirMappingError("Display item '${item.linkId.value}' has no text") }
            .map { GroveTaskKind.Instructional(it) }
        QuestionnaireItemType.Boolean -> Result.success(GroveTaskKind.YesNo)
        QuestionnaireItemType.Decimal, QuestionnaireItemType.Integer, QuestionnaireItemType.Quantity -> numeric(item, questionnaire)
        QuestionnaireItemType.Date -> dateTime(item, GroveTaskKind.DateTime.Style.Date)
        QuestionnaireItemType.Time -> dateTime(item, GroveTaskKind.DateTime.Style.Time)
        QuestionnaireItemType.DateTime -> dateTime(item, GroveTaskKind.DateTime.Style.DateAndTime)
        QuestionnaireItemType.String, QuestionnaireItemType.Text, QuestionnaireItemType.Url -> freeText(item)
        QuestionnaireItemType.Choice, QuestionnaireItemType.Open_Choice -> choice(item, questionnaire)
        QuestionnaireItemType.Attachment -> Result.success(attachment(item))
        QuestionnaireItemType.Group -> FhirMappingError.failure("Group '${item.linkId.value}' has no task kind")
        QuestionnaireItemType.Reference, null ->
            FhirMappingError.failure("Unsupported type '${item.type.value?.code}' of item '${item.linkId.value}'")
    }

    @Suppress("UNCHECKED_CAST")
    private fun custom(item: Questionnaire.Item): Result<GroveTaskKind>? {
        if (item.type.value == QuestionnaireItemType.Group) return null
        return questionKinds.kinds.firstNotNullOfOrNull { kind ->
            kind.parse(item)?.map { config -> GroveTaskKind.Custom(kind = kind as QuestionKind<Any, Any>, config = config) }
        }
    }

    private fun numeric(
        item: Questionnaire.Item,
        questionnaire: Questionnaire,
    ): Result<GroveTaskKind.Numeric> = zip(
        unitOptions(item, questionnaire),
        bound(item, FhirUrls.MIN_VALUE, FhirUrls.MIN_QUANTITY),
        bound(item, FhirUrls.MAX_VALUE, FhirUrls.MAX_QUANTITY),
    ) { unitOptions, minimum, maximum ->
        val unitCoding = extensions.value(item.extension, FhirUrls.UNIT) as? Coding
        val fixedUnit = unitOptions.singleOrNull()?.takeIf { item.type.value == QuestionnaireItemType.Quantity }
        GroveTaskKind.Numeric(
            inputMode = inputMode(item),
            minimum = minimum,
            maximum = maximum,
            maxDecimalPlaces = extensions.int(item.extension, FhirUrls.MAX_DECIMAL_PLACES),
            unit = values.mapLocalized(unitCoding?.display)
                ?: unitCoding?.code?.value?.let { values.mapPlainText(it) }
                ?: fixedUnit?.display
                ?: unitOptions.firstOrNull()?.display
                ?: GroveLocalizedText.Empty,
            unitSystem = unitCoding?.system?.value ?: fixedUnit?.system,
            unitCode = unitCoding?.code?.value ?: fixedUnit?.code,
            valueKind = when (item.type.value) {
                QuestionnaireItemType.Integer -> GroveTaskKind.Numeric.ValueKind.Integer
                QuestionnaireItemType.Quantity -> GroveTaskKind.Numeric.ValueKind.Quantity
                else -> GroveTaskKind.Numeric.ValueKind.Decimal
            },
            unitOptions = unitOptions,
        )
    }

    private fun inputMode(item: Questionnaire.Item): GroveTaskKind.Numeric.InputMode {
        val step = (extensions.value(item.extension, FhirUrls.SLIDER_STEP_VALUE) as? Integer)?.value
        val isSlider = extensions.conceptCode(item.extension, FhirUrls.ITEM_CONTROL) == "slider"
        return if (isSlider && step != null) {
            GroveTaskKind.Numeric.InputMode.Slider(step = step.toDouble())
        } else {
            GroveTaskKind.Numeric.InputMode.NumberPad(integer = item.type.value == QuestionnaireItemType.Integer)
        }
    }

    private fun unitOptions(
        item: Questionnaire.Item,
        questionnaire: Questionnaire,
    ): Result<List<GroveTaskKind.Numeric.UnitOption>> = extensions.all(item.extension, FhirUrls.UNIT_OPTION).mapAll { extension ->
        val coding = extensions.valueOf(extension) as? Coding
        coding?.code?.value.orFailure { FhirMappingError("unitOption without a coded unit on '${item.linkId.value}'") }.map { code ->
            GroveTaskKind.Numeric.UnitOption(
                display = values.mapLocalized(coding?.display) ?: values.mapPlainText(code),
                system = coding?.system?.value,
                code = code,
            )
        }
    }.map { it + valueSetUnits(item, questionnaire) }

    private fun valueSetUnits(
        item: Questionnaire.Item,
        questionnaire: Questionnaire,
    ): List<GroveTaskKind.Numeric.UnitOption> {
        val reference = (extensions.value(item.extension, FhirUrls.UNIT_VALUE_SET) as? Canonical)?.value
        val valueSet = reference?.takeIf { it.startsWith("#") }?.let { values.containedValueSet(questionnaire, it) }
        return valueSet?.compose?.include.orEmpty().flatMap { include ->
            include.concept.mapNotNull { concept ->
                concept.code.value?.let { code ->
                    GroveTaskKind.Numeric.UnitOption(
                        display = values.mapLocalized(concept.display) ?: values.mapPlainText(code),
                        system = include.system?.value,
                        code = code,
                    )
                }
            }
        }
    }

    private fun bound(
        item: Questionnaire.Item,
        coreUrl: String,
        quantityUrl: String,
    ): Result<Double?> = extensions.unique(item.extension, coreUrl)
        .andThen { core -> if (core != null) Result.success(core) else extensions.unique(item.extension, quantityUrl) }
        .andThen { extension ->
            val value = extensions.valueOf(extension) ?: return@andThen Result.success(null)
            when (value) {
                is Integer -> value.value?.toDouble()
                is Decimal -> extensions.decimalOf(value)?.toDouble()
                is Quantity -> extensions.decimalOf(value.value)?.toDouble()
                else -> null
            }.orFailure { FhirMappingError("Unsupported or empty bound '${extension?.url}' on '${item.linkId.value}'") }
        }

    private fun dateTime(
        item: Questionnaire.Item,
        style: GroveTaskKind.DateTime.Style,
    ): Result<GroveTaskKind.DateTime> = zip(temporalBound(item, FhirUrls.MIN_VALUE), temporalBound(item, FhirUrls.MAX_VALUE)) { min, max ->
        GroveTaskKind.DateTime(style = style, minValue = min, maxValue = max)
    }

    private fun temporalBound(
        item: Questionnaire.Item,
        url: String,
    ): Result<GroveTemporalValue?> = extensions.unique(item.extension, url).andThen { extension ->
        when (val value = extensions.valueOf(extension)) {
            null -> Result.success(null)
            // A FHIRPath bound such as `today() - 1 year` needs the expression engine (step 3).
            is FhirString -> FhirMappingError.failure("FHIRPath bound '$url' on '${item.linkId.value}' is not supported yet")
            else -> values.mapTemporal(value).andThen {
                it.orFailure { FhirMappingError("Unsupported bound '$url' on '${item.linkId.value}'") }
            }
        }
    }

    private fun freeText(item: Questionnaire.Item): Result<GroveTaskKind.FreeText> = regex(item).map { regex ->
        val isUrl = item.type.value == QuestionnaireItemType.Url
        GroveTaskKind.FreeText(
            minLength = extensions.int(item.extension, FhirUrls.MIN_LENGTH),
            maxLength = item.maxLength?.value ?: extensions.int(item.extension, FhirUrls.MAX_LENGTH),
            regex = regex,
            disableAutocorrection = isUrl,
            expectsUrl = isUrl,
            keyboard = if (isUrl) GroveTaskKind.FreeText.Keyboard.Url else keyboard(item),
            isMultiline = item.type.value == QuestionnaireItemType.Text,
        )
    }

    private fun keyboard(item: Questionnaire.Item): GroveTaskKind.FreeText.Keyboard? {
        val code = when (val value = extensions.value(item.extension, FhirUrls.KEYBOARD)) {
            is Coding -> value.code?.value
            is CodeableConcept -> value.coding.firstOrNull()?.code?.value
            is Code -> value.value
            else -> null
        }
        return GroveTaskKind.FreeText.Keyboard.entries.firstOrNull { it.code == code }
    }

    private fun regex(item: Questionnaire.Item): Result<String?> =
        extensions.unique(item.extension, FhirUrls.REGEX).andThen { extension ->
            extension ?: return@andThen Result.success(null)
            val text = (extensions.valueOf(extension) as? FhirString)?.value
            text.orFailure { FhirMappingError("Regex on '${item.linkId.value}' has no string value") }.andThen { pattern ->
                try {
                    Regex(pattern)
                    Result.success(pattern)
                } catch (_: PatternSyntaxException) {
                    FhirMappingError.failure("Invalid regex '$pattern' on '${item.linkId.value}'")
                }
            }
        }

    private fun choice(
        item: Questionnaire.Item,
        questionnaire: Questionnaire,
    ): Result<GroveTaskKind.Choice> = options.map(item, questionnaire).map { options ->
        val repeats = item.repeats?.value == true
        GroveTaskKind.Choice(
            options = options,
            hasOtherOption = item.type.value == QuestionnaireItemType.Open_Choice,
            otherOptionLabel = values.mapLocalized(item.extension, FhirUrls.OPEN_LABEL),
            allowsMultipleSelection = repeats,
            presentation = when (extensions.conceptCode(item.extension, FhirUrls.ITEM_CONTROL)) {
                "drop-down" -> GroveTaskKind.Choice.Presentation.DropDown
                "autocomplete" -> GroveTaskKind.Choice.Presentation.Autocomplete
                else -> GroveTaskKind.Choice.Presentation.List
            },
            orientation = if (extensions.string(item.extension, FhirUrls.CHOICE_ORIENTATION) == "horizontal") {
                GroveTaskKind.Choice.Orientation.Horizontal
            } else {
                GroveTaskKind.Choice.Orientation.Vertical
            },
            minSelections = extensions.int(item.extension, FhirUrls.MIN_OCCURS)?.takeIf { repeats },
            maxSelections = extensions.int(item.extension, FhirUrls.MAX_OCCURS)?.takeIf { repeats },
        )
    }

    private fun attachment(item: Questionnaire.Item) = GroveTaskKind.FileAttachment(
        contentTypes = extensions.all(item.extension, FhirUrls.MIME_TYPE)
            .mapNotNull { extensions.stringOf(extensions.valueOf(it)) }
            .toSet(),
        maxSize = extensions.int(item.extension, FhirUrls.MAX_SIZE)?.toLong(),
        allowsMultipleSelection = item.repeats?.value == true,
    )
}
