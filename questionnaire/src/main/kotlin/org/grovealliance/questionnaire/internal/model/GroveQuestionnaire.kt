//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

/**
 * A questionnaire as the screen shows it: its [metadata] and its [sections], each one page.
 */
internal data class GroveQuestionnaire(
    val metadata: Metadata,
    val sections: List<Section>,
) {

    /**
     * Every task of the questionnaire, in order.
     */
    val tasks: List<GroveQuestionnaireTask>
        get() = sections.flatMap { it.tasks }

    /**
     * The task with [id], or `null` when there is none.
     */
    fun task(id: String): GroveQuestionnaireTask? = tasks.firstOrNull { it.id == id }

    /**
     * Facts about the questionnaire as a whole.
     *
     * @param id the questionnaire's `url`, or its resource `id` without one
     * @param administrationWarnings reasons the questionnaire may not be fit to show
     */
    data class Metadata(
        val id: String,
        val url: String?,
        val version: String?,
        val language: String?,
        val title: GroveLocalizedText,
        val explainer: GroveLocalizedText,
        val purpose: GroveLocalizedText?,
        val lifecycle: Lifecycle,
        val publisher: String?,
        val copyright: String?,
        val administrationWarnings: List<String>,
        val entryMode: EntryMode,
        val variables: List<GroveExpressionVariable>,
    )

    /**
     * The questionnaire's publication status.
     */
    enum class Lifecycle {
        Draft,
        Active,
        Retired,
        Unknown,
    }

    /**
     * How the participant may move through the questionnaire (SDC `entryMode`).
     */
    enum class EntryMode {
        Sequential,
        PriorEdit,
        Random,
    }

    /**
     * One page: a top-level FHIR group, or a run of top-level items outside groups.
     *
     * @param fhirGroupId the linkId of the group it comes from, `null` for a run of loose items
     */
    data class Section(
        val id: String,
        val title: GroveLocalizedText,
        val shortTitle: GroveLocalizedText?,
        val tasks: List<GroveQuestionnaireTask>,
        val codes: List<GroveQuestionnaireTask.Code>,
        val observationExtraction: GroveObservationExtraction?,
        val fhirGroupId: String?,
    ) {

        /**
         * The next task after [task] in this section that is shown, or `null`.
         */
        fun nextEnabledTask(
            task: GroveQuestionnaireTask,
            isEnabled: (GroveQuestionnaireTask) -> Boolean,
        ): GroveQuestionnaireTask? = tasks
            .dropWhile { it.id != task.id }
            .drop(1)
            .firstOrNull { !it.isHidden && isEnabled(it) }
    }
}
