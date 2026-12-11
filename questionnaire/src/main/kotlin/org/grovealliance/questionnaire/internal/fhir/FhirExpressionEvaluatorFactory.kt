//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.fhir

import dev.ohs.fhir.model.r4.Questionnaire
import org.grovealliance.core.foundation.TimeProvider
import org.grovealliance.foundation.andThen
import org.grovealliance.foundation.mapAll
import org.grovealliance.foundation.zip
import org.grovealliance.questionnaire.internal.model.GroveExpressionEvaluator
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaire

/**
 * Creates the expression evaluator of a questionnaire.
 */
internal interface FhirExpressionEvaluatorFactory {

    /**
     * The evaluator of [resource]'s expressions; a failure when a `variable` is malformed or the
     * questionnaire can't be read by expressions.
     */
    fun create(
        resource: Questionnaire,
        questionnaire: GroveQuestionnaire,
    ): Result<GroveExpressionEvaluator>
}

/**
 * Default [FhirExpressionEvaluatorFactory], evaluating FHIRPath over the questionnaire and response
 * as FHIR JSON.
 */
internal class FhirExpressionEvaluatorFactoryImpl(
    private val values: FhirValueMapper,
    private val responses: FhirResponseMapper,
    private val nodes: FhirNodeMapper,
    private val results: FhirResultMapper,
    private val timeProvider: TimeProvider,
) : FhirExpressionEvaluatorFactory {

    override fun create(
        resource: Questionnaire,
        questionnaire: GroveQuestionnaire,
    ): Result<GroveExpressionEvaluator> = zip(nodes.mapQuestionnaire(resource), variables(resource)) { node, variables ->
        FhirExpressionEvaluator(
            resource = node,
            questionnaire = questionnaire,
            variables = variables,
            responses = responses,
            nodes = nodes,
            results = results,
            timeProvider = timeProvider,
        )
    }

    private fun variables(resource: Questionnaire): Result<List<FhirExpressionEvaluator.Variable>> {
        val global = values.mapVariables(resource.extension).map { variables ->
            variables.map { FhirExpressionEvaluator.Variable(it.name, it.expression, declaringLinkId = null, covered = emptySet()) }
        }
        return global.andThen { globals -> itemVariables(resource.item).map { globals + it } }
    }

    private fun itemVariables(items: List<Questionnaire.Item>): Result<List<FhirExpressionEvaluator.Variable>> =
        items.mapAll { item ->
            val covered = linkIds(item)
            values.mapVariables(item.extension)
                .map { variables ->
                    variables.map { FhirExpressionEvaluator.Variable(it.name, it.expression, item.linkId.value, covered) }
                }
                .andThen { own -> itemVariables(item.item).map { nested -> own + nested } }
        }.map { it.flatten() }

    private fun linkIds(item: Questionnaire.Item): Set<String> = setOfNotNull(item.linkId.value) + item.item.flatMap(::linkIds)
}
