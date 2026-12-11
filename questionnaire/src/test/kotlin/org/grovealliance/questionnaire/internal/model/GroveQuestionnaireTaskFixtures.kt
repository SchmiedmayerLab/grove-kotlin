//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

/**
 * Questionnaire tasks for tests, with every field defaulted: an optional Yes/No question that is
 * always asked.
 */
internal object GroveQuestionnaireTaskFixtures {

    fun create(
        id: String = "task",
        title: GroveLocalizedText = GroveLocalizedTextFixtures.create(),
        markdownText: GroveLocalizedText? = null,
        prefix: GroveLocalizedText? = null,
        shortTitle: GroveLocalizedText? = null,
        subtitle: GroveLocalizedText = GroveLocalizedTextFixtures.create(),
        footer: GroveLocalizedText = GroveLocalizedTextFixtures.create(),
        media: GroveQuestionnaireTask.Media? = null,
        kind: GroveTaskKind = GroveTaskKindFixtures.createYesNo(),
        isOptional: Boolean = true,
        enabledCondition: GroveEnableCondition = GroveEnableCondition.Always,
        isReadOnly: Boolean = false,
        isHidden: Boolean = false,
        initialValue: GroveAnswerValue? = null,
        initialExpression: String? = null,
        calculatedExpression: String? = null,
        variables: List<GroveExpressionVariable> = emptyList(),
        constraints: List<GroveQuestionnaireTask.Constraint> = emptyList(),
        codes: List<GroveQuestionnaireTask.Code> = emptyList(),
        definition: String? = null,
        observationExtraction: GroveObservationExtraction? = null,
        groupPath: List<GroveQuestionnaireTask.Group> = emptyList(),
        parentTaskId: String? = null,
    ): GroveQuestionnaireTask = GroveQuestionnaireTask(
        id = id,
        title = title,
        markdownText = markdownText,
        prefix = prefix,
        shortTitle = shortTitle,
        subtitle = subtitle,
        footer = footer,
        media = media,
        kind = kind,
        isOptional = isOptional,
        enabledCondition = enabledCondition,
        isReadOnly = isReadOnly,
        isHidden = isHidden,
        initialValue = initialValue,
        initialExpression = initialExpression,
        calculatedExpression = calculatedExpression,
        variables = variables,
        constraints = constraints,
        codes = codes,
        definition = definition,
        observationExtraction = observationExtraction,
        groupPath = groupPath,
        parentTaskId = parentTaskId,
    )
}
