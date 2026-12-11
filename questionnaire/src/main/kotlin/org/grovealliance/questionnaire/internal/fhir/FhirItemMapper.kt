//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.fhir

import dev.ohs.fhir.model.r4.Attachment
import dev.ohs.fhir.model.r4.Expression
import dev.ohs.fhir.model.r4.Extension
import dev.ohs.fhir.model.r4.Questionnaire
import dev.ohs.fhir.model.r4.Uri
import dev.ohs.fhir.model.r4.terminologies.QuestionnaireItemType
import org.grovealliance.foundation.andThen
import org.grovealliance.foundation.mapAll
import org.grovealliance.foundation.orFailure
import org.grovealliance.foundation.zip
import org.grovealliance.questionnaire.internal.model.GroveAnswerValue
import org.grovealliance.questionnaire.internal.model.GroveEnableCondition
import org.grovealliance.questionnaire.internal.model.GroveExpressionVariable
import org.grovealliance.questionnaire.internal.model.GroveLocalizedText
import org.grovealliance.questionnaire.internal.model.GroveObservationExtraction
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireTask
import org.grovealliance.questionnaire.internal.model.GroveTaskKind
import java.util.Base64
import dev.ohs.fhir.model.r4.String as FhirString

/**
 * Maps one FHIR question or display item to a [GroveQuestionnaireTask], given its kind and its place in
 * the questionnaire.
 */
internal class FhirItemMapper(
    private val extensions: FhirExtensionReader,
    private val values: FhirValueMapper,
    private val initialValues: FhirInitialValueMapper,
) {

    private data class Expressions(
        val initial: String?,
        val calculated: String?,
        val variables: List<GroveExpressionVariable>,
        val constraints: List<GroveQuestionnaireTask.Constraint>,
    )

    private data class Details(
        val media: GroveQuestionnaireTask.Media?,
        val initialValue: GroveAnswerValue?,
        val observationExtraction: GroveObservationExtraction?,
    )

    /**
     * The task of [item], of [kind], shown when [enabledCondition] holds, within [groupPath] and
     * under the task [parentTaskId] when nested under a question.
     */
    fun map(
        item: Questionnaire.Item,
        kind: GroveTaskKind,
        enabledCondition: GroveEnableCondition,
        groupPath: List<GroveQuestionnaireTask.Group>,
        parentTaskId: String?,
    ): Result<GroveQuestionnaireTask> = zip(expressions(item), details(item, kind)) { expressions, details ->
        GroveQuestionnaireTask(
            id = item.linkId.value.orEmpty(),
            title = values.mapLocalized(item.text)
                ?.takeIf { item.type.value != QuestionnaireItemType.Display }
                ?: GroveLocalizedText.Empty,
            markdownText = values.mapLocalized(item.text?.extension.orEmpty(), FhirUrls.RENDERING_MARKDOWN),
            prefix = values.mapLocalized(item.prefix),
            shortTitle = mapShortText(item),
            subtitle = GroveLocalizedText.Empty,
            footer = supportLinkFooter(item),
            media = details.media,
            kind = kind,
            isOptional = item.required?.value != true,
            enabledCondition = enabledCondition,
            isReadOnly = item.readOnly?.value == true,
            isHidden = isHidden(item),
            initialValue = details.initialValue,
            initialExpression = expressions.initial,
            calculatedExpression = expressions.calculated,
            variables = expressions.variables,
            constraints = expressions.constraints,
            codes = values.mapCodes(item.code),
            definition = item.definition?.value,
            observationExtraction = details.observationExtraction,
            groupPath = groupPath,
            parentTaskId = parentTaskId,
        )
    }

    /**
     * The item's SDC `shortText`, or `null`.
     */
    fun mapShortText(
        item: Questionnaire.Item,
    ): GroveLocalizedText? = values.mapLocalized(item.extension, FhirUrls.SHORT_TEXT)

    /**
     * Whether [item] is a help text for the question it is nested under (item control `help`).
     */
    fun isHelp(item: Questionnaire.Item): Boolean = item.type.value == QuestionnaireItemType.Display &&
        extensions.conceptCode(item.extension, FhirUrls.ITEM_CONTROL) in setOf("help", "help-button")

    private fun expressions(item: Questionnaire.Item): Result<Expressions> = zip(
        extensions.expression(item.extension, FhirUrls.INITIAL_EXPRESSION),
        extensions.expression(item.extension, FhirUrls.CALCULATED_EXPRESSION),
        values.mapVariables(item.extension),
        constraints(item),
        ::Expressions,
    )

    private fun details(
        item: Questionnaire.Item,
        kind: GroveTaskKind,
    ): Result<Details> = zip(media(item), initialValues.map(item, kind), values.mapObservationExtraction(item.extension), ::Details)

    private fun isHidden(item: Questionnaire.Item): Boolean {
        val hidden = extensions.boolean(item.extension, FhirUrls.HIDDEN) == true
        return hidden || extensions.string(item.extension, FhirUrls.USAGE_MODE) in setOf("display", "display-non-empty")
    }

    private fun supportLinkFooter(item: Questionnaire.Item): GroveLocalizedText {
        val url = (extensions.value(item.extension, FhirUrls.SUPPORT_LINK) as? Uri)?.value ?: return GroveLocalizedText.Empty
        return values.mapPlainText("[More Information]($url)")
    }

    private fun media(item: Questionnaire.Item): Result<GroveQuestionnaireTask.Media?> {
        val attachment = extensions.value(item.extension, FhirUrls.ITEM_MEDIA) as? Attachment ?: return Result.success(null)
        val data = attachment.data?.value?.let { runCatching { Base64.getDecoder().decode(it) }.getOrNull() }
        val contentType = attachment.contentType?.value
        return if (data == null || contentType == null) {
            FhirMappingError.failure("itemMedia on '${item.linkId.value}' must carry inline data and a contentType")
        } else {
            val altText = values.mapLocalized(attachment.title)
            Result.success(GroveQuestionnaireTask.Media(data = data, contentType = contentType, altText = altText))
        }
    }

    private fun constraints(item: Questionnaire.Item): Result<List<GroveQuestionnaireTask.Constraint>> =
        extensions.all(item.extension, FhirUrls.TARGET_CONSTRAINT).mapAll { constraint ->
            val expression = (extensions.valueOf(extensions.sub(constraint, "expression")) as? Expression)
                .orFailure { FhirMappingError("Constraint on item '${item.linkId.value}' is missing its expression") }
                .andThen(extensions::fhirPath)
            expression.map { text -> constraint(constraint, text) }
        }

    private fun constraint(
        constraint: Extension,
        expression: String,
    ): GroveQuestionnaireTask.Constraint {
        val key = extensions.valueOf(extensions.sub(constraint, "key"))
        val human = extensions.valueOf(extensions.sub(constraint, "human")) as? FhirString
        return GroveQuestionnaireTask.Constraint(
            expression = expression,
            message = values.mapLocalized(human) ?: values.mapPlainText("Invalid Input"),
            severity = if (extensions.stringOf(extensions.valueOf(extensions.sub(constraint, "severity"))) == "warning") {
                GroveQuestionnaireTask.Constraint.Severity.Warning
            } else {
                GroveQuestionnaireTask.Constraint.Severity.Error
            },
            key = extensions.stringOf(key),
        )
    }
}
