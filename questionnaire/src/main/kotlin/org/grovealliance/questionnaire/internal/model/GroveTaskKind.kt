//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

import dev.ohs.fhir.model.r4.QuestionnaireResponse.Item.Answer
import org.grovealliance.questionnaire.QuestionKind

/**
 * What a task asks for and how it is answered, with the settings of each kind.
 */
internal sealed interface GroveTaskKind {

    /**
     * Whether the answer is typed on a keyboard.
     */
    val isTyped: Boolean
        get() = when (this) {
            is FreeText -> true
            is Numeric -> inputMode is Numeric.InputMode.NumberPad
            else -> false
        }

    /**
     * Whether picking [value] finishes the answer, with nothing left to add to it.
     */
    fun isCompletedBy(value: GroveAnswerValue): Boolean = when (this) {
        YesNo, is DateTime -> true
        is Choice -> !allowsMultipleSelection && (value as? GroveAnswerValue.Choice)?.other == null
        else -> false
    }

    /**
     * A text to read, without an answer.
     */
    data class Instructional(val text: GroveLocalizedText) : GroveTaskKind

    /**
     * A yes-or-no question.
     */
    data object YesNo : GroveTaskKind

    /**
     * A pick from [options], one or several; an open choice adds an "Other" option with a text field.
     */
    data class Choice(
        val options: List<Option>,
        val hasOtherOption: Boolean,
        val otherOptionLabel: GroveLocalizedText?,
        val allowsMultipleSelection: Boolean,
        val presentation: Presentation,
        val orientation: Orientation,
        val minSelections: Int?,
        val maxSelections: Int?,
    ) : GroveTaskKind {

        /**
         * How the options are shown.
         */
        enum class Presentation {
            List,
            DropDown,
            Autocomplete,
        }

        /**
         * Which way a list of options runs.
         */
        enum class Orientation {
            Vertical,
            Horizontal,
        }

        /**
         * One option, identified by [id].
         *
         * @param weight its score
         * @param isExclusive whether picking it clears the other options of a multiple choice
         */
        data class Option(
            val id: String,
            val title: GroveLocalizedText,
            val subtitle: GroveLocalizedText,
            val coding: Coding?,
            val answerValue: AnswerValue?,
            val weight: Double?,
            val isExclusive: Boolean,
        ) {

            /**
             * The coding an option stands for.
             */
            data class Coding(
                val system: String,
                val code: String,
            )

            /**
             * The plain value of an option without a coding.
             */
            sealed interface AnswerValue {

                data class Text(val value: String) : AnswerValue

                data class Integer(val value: Int) : AnswerValue

                data class Temporal(val value: GroveTemporalValue) : AnswerValue
            }
        }
    }

    /**
     * A typed answer of one or, when [isMultiline], several lines.
     *
     * @param regex a pattern the whole answer must match
     */
    data class FreeText(
        val minLength: Int?,
        val maxLength: Int?,
        val regex: String?,
        val disableAutocorrection: Boolean,
        val expectsUrl: Boolean,
        val keyboard: Keyboard?,
        val isMultiline: Boolean,
    ) : GroveTaskKind {

        /**
         * The keyboard the answer is typed on (SDC `keyboard`).
         */
        enum class Keyboard(val code: String) {
            Phone("phone"),
            Email("email"),
            Number("number"),
            Url("url"),
        }
    }

    /**
     * A date, a time of day or both, between [minValue] and [maxValue] when given.
     */
    data class DateTime(
        val style: Style,
        val minValue: GroveTemporalValue?,
        val maxValue: GroveTemporalValue?,
    ) : GroveTaskKind {

        /**
         * Which parts are asked for.
         */
        enum class Style {
            Date,
            Time,
            DateAndTime,
        }
    }

    /**
     * A number, typed or picked on a slider, in a fixed [unit] or one of several [unitOptions].
     *
     * @param valueKind the FHIR type the answer is written as
     */
    data class Numeric(
        val inputMode: InputMode,
        val minimum: Double?,
        val maximum: Double?,
        val maxDecimalPlaces: Int?,
        val unit: GroveLocalizedText,
        val unitSystem: String?,
        val unitCode: String?,
        val valueKind: ValueKind,
        val unitOptions: List<UnitOption>,
    ) : GroveTaskKind {

        /**
         * How the number is entered.
         */
        sealed interface InputMode {

            /**
             * Typed, as a whole number when [integer].
             */
            data class NumberPad(val integer: Boolean) : InputMode

            /**
             * Picked on a slider moving by [step].
             */
            data class Slider(val step: Double) : InputMode
        }

        /**
         * The FHIR type of the answer.
         */
        enum class ValueKind {
            Integer,
            Decimal,
            Quantity,
        }

        /**
         * A unit the answer can be given in.
         */
        data class UnitOption(
            val display: GroveLocalizedText,
            val system: String?,
            val code: String,
        )
    }

    /**
     * Files of [contentTypes] (MIME types; any when empty), each at most [maxSize] bytes when given.
     */
    data class FileAttachment(
        val contentTypes: Set<String>,
        val maxSize: Long?,
        val allowsMultipleSelection: Boolean,
    ) : GroveTaskKind

    /**
     * A question of an app-defined [kind], with the [config] the kind read from its item.
     */
    data class Custom(
        val kind: QuestionKind<Any, Any>,
        val config: Any,
    ) : GroveTaskKind {

        /**
         * The answer a question of this kind starts with, if any.
         */
        fun initialAnswer(): GroveAnswerValue? = kind.initialAnswer(config)?.let { GroveAnswerValue.Custom(value = it) }

        /**
         * The FHIR answer values of [answer]; `null` when it isn't an answer of this kind.
         */
        fun fhirValues(answer: GroveAnswerValue?): Result<List<Answer.Value>>? =
            (answer as? GroveAnswerValue.Custom)?.let { Result.success(kind.toFhir(it.value, config)) }

        /**
         * The answer the FHIR answer [values] give; a failure when they can't answer a question of this
         * kind.
         */
        fun answer(values: List<Answer.Value>): Result<GroveAnswerValue> =
            kind.fromFhir(values, config).map { GroveAnswerValue.Custom(value = it) }

        /**
         * Why the kind doesn't accept [answer], or `null` when it does or [answer] isn't of this kind.
         */
        fun issue(answer: GroveAnswerValue): GroveValidationIssue? = (answer as? GroveAnswerValue.Custom)
            ?.let { kind.validate(it.value, config) }
            ?.let { GroveValidationIssue.Custom(message = it) }
    }
}
