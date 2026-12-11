//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.fhir

/**
 * The URLs of the FHIR and SDC extensions the converter reads.
 */
internal object FhirUrls {
    private const val CORE = "http://hl7.org/fhir/StructureDefinition"
    private const val SDC = "http://hl7.org/fhir/uv/sdc/StructureDefinition"

    const val CHOICE_ORIENTATION = "$CORE/questionnaire-choiceOrientation"
    const val HIDDEN = "$CORE/questionnaire-hidden"
    const val ITEM_CONTROL = "$CORE/questionnaire-itemControl"
    const val ITEM_WEIGHT = "$CORE/itemWeight"
    const val MAX_DECIMAL_PLACES = "$CORE/maxDecimalPlaces"
    const val MAX_LENGTH = "$CORE/maxLength"
    const val MAX_OCCURS = "$CORE/questionnaire-maxOccurs"
    const val MAX_SIZE = "$CORE/maxSize"
    const val MAX_VALUE = "$CORE/maxValue"
    const val MIME_TYPE = "$CORE/mimeType"
    const val MIN_LENGTH = "$CORE/minLength"
    const val MIN_OCCURS = "$CORE/questionnaire-minOccurs"
    const val MIN_VALUE = "$CORE/minValue"
    const val OPTION_EXCLUSIVE = "$CORE/questionnaire-optionExclusive"
    const val OPTION_PREFIX = "$CORE/questionnaire-optionPrefix"
    const val ORDINAL_VALUE = "$CORE/ordinalValue"
    const val REGEX = "$CORE/regex"
    const val RENDERING_MARKDOWN = "$CORE/rendering-markdown"
    const val SLIDER_STEP_VALUE = "$CORE/questionnaire-sliderStepValue"
    const val STYLE_SENSITIVE = "$CORE/rendering-styleSensitive"
    const val SUPPORT_LINK = "$CORE/questionnaire-supportLink"
    const val TARGET_CONSTRAINT = "$CORE/targetConstraint"
    const val TRANSLATION = "$CORE/translation"
    const val UNIT = "$CORE/questionnaire-unit"
    const val UNIT_OPTION = "$CORE/questionnaire-unitOption"
    const val UNIT_VALUE_SET = "$CORE/questionnaire-unitValueSet"
    const val USAGE_MODE = "$CORE/questionnaire-usageMode"
    const val VARIABLE = "$CORE/variable"

    const val CALCULATED_EXPRESSION = "$SDC/sdc-questionnaire-calculatedExpression"
    const val ENABLE_WHEN_EXPRESSION = "$SDC/sdc-questionnaire-enableWhenExpression"
    const val ENTRY_MODE = "$SDC/sdc-questionnaire-entryMode"
    const val INITIAL_EXPRESSION = "$SDC/sdc-questionnaire-initialExpression"
    const val ITEM_MEDIA = "$SDC/sdc-questionnaire-itemMedia"
    const val KEYBOARD = "$SDC/sdc-questionnaire-keyboard"
    const val MAX_QUANTITY = "$SDC/sdc-questionnaire-maxQuantity"
    const val MIN_QUANTITY = "$SDC/sdc-questionnaire-minQuantity"
    const val OBSERVATION_EXTRACT = "$SDC/sdc-questionnaire-observationExtract"
    const val OBSERVATION_EXTRACT_CATEGORY = "$SDC/sdc-questionnaire-observation-extract-category"
    const val OPEN_LABEL = "$SDC/sdc-questionnaire-openLabel"
    const val SHORT_TEXT = "$SDC/sdc-questionnaire-shortText"

    const val FHIRPATH = "text/fhirpath"
}
