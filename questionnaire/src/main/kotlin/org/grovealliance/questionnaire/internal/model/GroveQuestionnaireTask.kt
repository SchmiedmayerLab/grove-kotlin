//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

/**
 * One question or text of a section, identified by [id] (its FHIR `linkId`).
 *
 * @param footer text shown below the answer
 * @param enabledCondition when the task is shown, including the conditions of its section, groups
 * and parent task
 * @param isHidden whether the task is never shown, though it may still be calculated
 * @param calculatedExpression a FHIRPath expression the answer is kept equal to
 * @param groupPath the nested groups the task sits in, outermost first
 * @param parentTaskId the task this one is nested under, shown once that task is answered
 */
internal data class GroveQuestionnaireTask(
    val id: String,
    val title: GroveLocalizedText,
    val markdownText: GroveLocalizedText?,
    val prefix: GroveLocalizedText?,
    val shortTitle: GroveLocalizedText?,
    val subtitle: GroveLocalizedText,
    val footer: GroveLocalizedText,
    val media: Media?,
    val kind: GroveTaskKind,
    val isOptional: Boolean,
    val enabledCondition: GroveEnableCondition,
    val isReadOnly: Boolean,
    val isHidden: Boolean,
    val initialValue: GroveAnswerValue?,
    val initialExpression: String?,
    val calculatedExpression: String?,
    val variables: List<GroveExpressionVariable>,
    val constraints: List<Constraint>,
    val codes: List<Code>,
    val definition: String?,
    val observationExtraction: GroveObservationExtraction?,
    val groupPath: List<Group>,
    val parentTaskId: String?,
) {

    /**
     * A nested FHIR group a task sits in, kept so that the response can rebuild it.
     */
    data class Group(
        val id: String,
        val title: GroveLocalizedText,
        val shortTitle: GroveLocalizedText?,
        val condition: GroveEnableCondition,
        val codes: List<Code>,
        val observationExtraction: GroveObservationExtraction?,
    )

    /**
     * A code the task, group or section is tagged with, such as a LOINC code.
     */
    data class Code(
        val system: String?,
        val code: String,
        val display: GroveLocalizedText?,
    )

    /**
     * An image or other media shown with the task (SDC `itemMedia`).
     */
    data class Media(
        val data: ByteArray,
        val contentType: String,
        val altText: GroveLocalizedText?,
    ) {
        override fun equals(other: Any?): Boolean =
            other is Media && data.contentEquals(other.data) && contentType == other.contentType && altText == other.altText

        override fun hashCode(): Int = (data.contentHashCode() * HASH_FACTOR + contentType.hashCode()) * HASH_FACTOR + altText.hashCode()

        private companion object {
            const val HASH_FACTOR = 31
        }
    }

    /**
     * A FHIRPath rule the answer must satisfy, with the [message] shown when it fails.
     */
    data class Constraint(
        val expression: String,
        val message: GroveLocalizedText,
        val severity: Severity,
        val key: String?,
    ) {

        /**
         * Whether a failing constraint blocks the questionnaire or only warns.
         */
        enum class Severity {
            Error,
            Warning,
        }
    }
}

/**
 * A named FHIRPath expression that other expressions refer to (`variable`).
 */
internal data class GroveExpressionVariable(
    val name: String,
    val expression: String,
)

/**
 * Whether and how answers become FHIR Observations (SDC `observationExtract` and its categories).
 */
internal data class GroveObservationExtraction(
    val marking: Marking?,
    val categories: List<Concept>,
) {

    /**
     * How an item takes part in observation extraction.
     */
    sealed interface Marking {

        data class Extracts(val extracts: Boolean) : Marking

        data class Relation(val code: String) : Marking
    }

    /**
     * A coded concept: its [codes] and its [text].
     */
    data class Concept(
        val codes: List<GroveQuestionnaireTask.Code>,
        val text: GroveLocalizedText?,
    )
}
