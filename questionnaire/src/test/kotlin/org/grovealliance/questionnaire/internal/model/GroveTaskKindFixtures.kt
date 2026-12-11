//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

import org.grovealliance.questionnaire.FakeQuestionKind
import org.grovealliance.questionnaire.QuestionKind

/**
 * Task kinds for tests, one method per kind, with every setting defaulted.
 */
internal object GroveTaskKindFixtures {

    fun createInstructional(
        text: GroveLocalizedText = GroveLocalizedTextFixtures.create(),
    ): GroveTaskKind.Instructional = GroveTaskKind.Instructional(
        text = text,
    )

    fun createYesNo(): GroveTaskKind.YesNo = GroveTaskKind.YesNo

    fun createChoice(
        options: List<GroveTaskKind.Choice.Option> = listOf(GroveChoiceOptionFixtures.create()),
        hasOtherOption: Boolean = false,
        otherOptionLabel: GroveLocalizedText? = null,
        allowsMultipleSelection: Boolean = false,
        presentation: GroveTaskKind.Choice.Presentation = GroveTaskKind.Choice.Presentation.List,
        orientation: GroveTaskKind.Choice.Orientation = GroveTaskKind.Choice.Orientation.Vertical,
        minSelections: Int? = null,
        maxSelections: Int? = null,
    ): GroveTaskKind.Choice = GroveTaskKind.Choice(
        options = options,
        hasOtherOption = hasOtherOption,
        otherOptionLabel = otherOptionLabel,
        allowsMultipleSelection = allowsMultipleSelection,
        presentation = presentation,
        orientation = orientation,
        minSelections = minSelections,
        maxSelections = maxSelections,
    )

    fun createFreeText(
        minLength: Int? = null,
        maxLength: Int? = null,
        regex: String? = null,
        disableAutocorrection: Boolean = false,
        expectsUrl: Boolean = false,
        keyboard: GroveTaskKind.FreeText.Keyboard? = null,
        isMultiline: Boolean = false,
    ): GroveTaskKind.FreeText = GroveTaskKind.FreeText(
        minLength = minLength,
        maxLength = maxLength,
        regex = regex,
        disableAutocorrection = disableAutocorrection,
        expectsUrl = expectsUrl,
        keyboard = keyboard,
        isMultiline = isMultiline,
    )

    fun createDateTime(
        style: GroveTaskKind.DateTime.Style = GroveTaskKind.DateTime.Style.Date,
        minValue: GroveTemporalValue? = null,
        maxValue: GroveTemporalValue? = null,
    ): GroveTaskKind.DateTime = GroveTaskKind.DateTime(
        style = style,
        minValue = minValue,
        maxValue = maxValue,
    )

    fun createNumeric(
        inputMode: GroveTaskKind.Numeric.InputMode = GroveNumericInputModeFixtures.createNumberPad(),
        minimum: Double? = null,
        maximum: Double? = null,
        maxDecimalPlaces: Int? = null,
        unit: GroveLocalizedText = GroveLocalizedTextFixtures.create(),
        unitSystem: String? = null,
        unitCode: String? = null,
        valueKind: GroveTaskKind.Numeric.ValueKind = GroveTaskKind.Numeric.ValueKind.Decimal,
        unitOptions: List<GroveTaskKind.Numeric.UnitOption> = emptyList(),
    ): GroveTaskKind.Numeric = GroveTaskKind.Numeric(
        inputMode = inputMode,
        minimum = minimum,
        maximum = maximum,
        maxDecimalPlaces = maxDecimalPlaces,
        unit = unit,
        unitSystem = unitSystem,
        unitCode = unitCode,
        valueKind = valueKind,
        unitOptions = unitOptions,
    )

    fun createFileAttachment(
        contentTypes: Set<String> = emptySet(),
        maxSize: Long? = null,
        allowsMultipleSelection: Boolean = false,
    ): GroveTaskKind.FileAttachment = GroveTaskKind.FileAttachment(
        contentTypes = contentTypes,
        maxSize = maxSize,
        allowsMultipleSelection = allowsMultipleSelection,
    )

    @Suppress("UNCHECKED_CAST")
    fun createCustom(
        kind: QuestionKind<*, *> = FakeQuestionKind(),
        config: Any = "config",
    ): GroveTaskKind.Custom = GroveTaskKind.Custom(
        kind = kind as QuestionKind<Any, Any>,
        config = config,
    )
}
