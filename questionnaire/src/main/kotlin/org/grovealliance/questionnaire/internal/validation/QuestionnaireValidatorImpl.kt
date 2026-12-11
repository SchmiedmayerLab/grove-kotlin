//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.validation

import dev.ohs.fhir.model.r4.Questionnaire
import dev.ohs.fhir.model.r4.QuestionnaireResponse
import org.grovealliance.foundation.andThen
import org.grovealliance.questionnaire.QuestionnaireIssue
import org.grovealliance.questionnaire.QuestionnaireValidation
import org.grovealliance.questionnaire.QuestionnaireValidator
import org.grovealliance.questionnaire.internal.fhir.FhirExpressionEvaluatorFactory
import org.grovealliance.questionnaire.internal.fhir.FhirResponseAnswerMapper
import org.grovealliance.questionnaire.internal.fhir.FhirResponseContext
import org.grovealliance.questionnaire.internal.fhir.QuestionnaireFhirMapper
import org.grovealliance.questionnaire.internal.model.GroveAnswerValidation
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaire
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireAnswers
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireEvaluation
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireEvaluator
import org.grovealliance.questionnaire.internal.model.GroveValidationIssue
import java.util.UUID

/**
 * Default [QuestionnaireValidator], preparing a questionnaire as the screen does and reporting the
 * first step that fails, or every issue of the evaluation.
 */
internal class QuestionnaireValidatorImpl(
    private val mapper: QuestionnaireFhirMapper,
    private val expressionEvaluators: FhirExpressionEvaluatorFactory,
    private val evaluator: GroveQuestionnaireEvaluator,
    private val answers: FhirResponseAnswerMapper,
) : QuestionnaireValidator {

    override fun validate(questionnaire: Questionnaire): QuestionnaireValidation {
        val model = mapper.map(questionnaire).getOrElse { return failed(QuestionnaireIssue.Kind.UNSUPPORTED, it) }
        return expressionEvaluators.create(questionnaire, model)
            .andThen { expressions -> evaluator.initialAnswers(model, expressions).map { evaluator.evaluate(model, expressions, it) } }
            .fold(
                onSuccess = { evaluation ->
                    validation(
                        evaluation = evaluation,
                        issues = administrationIssues(model) + expressionIssues(evaluation) + listOfNotNull(nothingToShowIssue(evaluation)),
                    )
                },
                onFailure = { failed(QuestionnaireIssue.Kind.EXPRESSION, it) },
            )
    }

    override fun validate(
        questionnaire: Questionnaire,
        response: QuestionnaireResponse,
    ): QuestionnaireValidation {
        val model = mapper.map(questionnaire).getOrElse { return failed(QuestionnaireIssue.Kind.UNSUPPORTED, it) }
        val given = answers.map(model, response).getOrElse { return failed(QuestionnaireIssue.Kind.ANSWER, it) }
        return expressionEvaluators.create(questionnaire, model)
            .map { expressions -> evaluator.evaluate(model, expressions, given) }
            .fold(
                onSuccess = { evaluation ->
                    validation(
                        evaluation = evaluation,
                        issues = expressionIssues(evaluation) + answerIssues(evaluation) + hiddenAnswerIssues(evaluation, given) +
                            textIssues(questionnaire, response),
                    )
                },
                onFailure = { failed(QuestionnaireIssue.Kind.EXPRESSION, it) },
            )
    }

    private fun validation(
        evaluation: GroveQuestionnaireEvaluation,
        issues: List<QuestionnaireIssue>,
    ): QuestionnaireValidation = mapper
        .mapResponse(
            evaluation = evaluation,
            context = FhirResponseContext(id = UUID.randomUUID(), subject = null, author = null, source = null, writerContext = null),
        )
        .fold(
            onSuccess = { response ->
                QuestionnaireValidation(
                    issues = issues,
                    response = response,
                )
            },
            onFailure = { failure ->
                QuestionnaireValidation(
                    issues = issues + error(QuestionnaireIssue.Kind.RESPONSE, linkId = null, failure),
                    response = null,
                )
            },
        )

    private fun failed(
        kind: QuestionnaireIssue.Kind,
        error: Throwable,
    ): QuestionnaireValidation = QuestionnaireValidation(
        issues = listOf(error(kind, linkId = null, error)),
        response = null,
    )

    private fun answerIssues(evaluation: GroveQuestionnaireEvaluation): List<QuestionnaireIssue> =
        evaluation.questionnaire.tasks.filter(evaluation::isBlocking).map { task ->
            QuestionnaireIssue(
                severity = QuestionnaireIssue.Severity.ERROR,
                kind = QuestionnaireIssue.Kind.ANSWER,
                linkId = task.id,
                message = when (val validation = evaluation.validation(task)) {
                    GroveAnswerValidation.Valid -> "Required but not answered"
                    is GroveAnswerValidation.Invalid -> describe(validation.issue)
                    is GroveAnswerValidation.Incomplete -> describe(validation.issue)
                },
            )
        }

    private fun hiddenAnswerIssues(
        evaluation: GroveQuestionnaireEvaluation,
        given: GroveQuestionnaireAnswers,
    ): List<QuestionnaireIssue> = evaluation.questionnaire.tasks
        .filter { task -> task.id in given.values && !evaluation.isEnabled(task) }
        .map { task ->
            QuestionnaireIssue(
                severity = QuestionnaireIssue.Severity.ERROR,
                kind = QuestionnaireIssue.Kind.ANSWER,
                linkId = task.id,
                message = "Answered but not shown",
            )
        }

    private fun textIssues(
        questionnaire: Questionnaire,
        response: QuestionnaireResponse,
    ): List<QuestionnaireIssue> {
        val texts = questionnaireItems(questionnaire.item).associate { it.linkId.value to it.text?.value }
        return responseItems(response.item)
            .filter { item -> item.text?.value.let { it != null && it != texts[item.linkId.value] } }
            .map { item ->
                QuestionnaireIssue(
                    severity = QuestionnaireIssue.Severity.ERROR,
                    kind = QuestionnaireIssue.Kind.ANSWER,
                    linkId = item.linkId.value,
                    message = "Text differs from the questionnaire's",
                )
            }
    }

    private fun questionnaireItems(items: List<Questionnaire.Item>): List<Questionnaire.Item> =
        items.flatMap { listOf(it) + questionnaireItems(it.item) }

    private fun responseItems(items: List<QuestionnaireResponse.Item>): List<QuestionnaireResponse.Item> =
        items.flatMap { item -> listOf(item) + responseItems(item.item) + responseItems(item.answer.flatMap { it.item }) }

    private fun describe(issue: GroveValidationIssue): String = when (issue) {
        is GroveValidationIssue.Constraint -> issue.message.base
        else -> issue.toString()
    }

    private fun administrationIssues(questionnaire: GroveQuestionnaire): List<QuestionnaireIssue> =
        questionnaire.metadata.administrationWarnings.map { warning ->
            QuestionnaireIssue(
                severity = QuestionnaireIssue.Severity.WARNING,
                kind = QuestionnaireIssue.Kind.ADMINISTRATION,
                linkId = null,
                message = warning,
            )
        }

    private fun expressionIssues(evaluation: GroveQuestionnaireEvaluation): List<QuestionnaireIssue> =
        evaluation.expressionFailures.map { failure ->
            QuestionnaireIssue(
                severity = QuestionnaireIssue.Severity.ERROR,
                kind = QuestionnaireIssue.Kind.EXPRESSION,
                linkId = failure.taskId,
                message = "'${failure.expression}' failed: ${failure.reason}",
            )
        }

    private fun nothingToShowIssue(evaluation: GroveQuestionnaireEvaluation): QuestionnaireIssue? =
        if (evaluation.firstRenderedSection() != null) {
            null
        } else {
            QuestionnaireIssue(
                severity = QuestionnaireIssue.Severity.ERROR,
                kind = QuestionnaireIssue.Kind.NOTHING_TO_SHOW,
                linkId = null,
                message = "No page has anything to show",
            )
        }

    private fun error(
        kind: QuestionnaireIssue.Kind,
        linkId: String?,
        error: Throwable,
    ): QuestionnaireIssue = QuestionnaireIssue(
        severity = QuestionnaireIssue.Severity.ERROR,
        kind = kind,
        linkId = linkId,
        message = error.message ?: error.toString(),
    )
}
