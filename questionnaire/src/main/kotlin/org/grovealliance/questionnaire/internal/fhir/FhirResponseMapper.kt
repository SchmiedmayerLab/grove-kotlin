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
import dev.ohs.fhir.model.r4.DateTime
import dev.ohs.fhir.model.r4.Enumeration
import dev.ohs.fhir.model.r4.Extension
import dev.ohs.fhir.model.r4.FhirDateTime
import dev.ohs.fhir.model.r4.Identifier
import dev.ohs.fhir.model.r4.Meta
import dev.ohs.fhir.model.r4.QuestionnaireResponse
import dev.ohs.fhir.model.r4.Uri
import dev.ohs.fhir.model.r4.terminologies.QuestionnaireResponseStatus
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.toKotlinLocalDateTime
import org.grovealliance.core.foundation.TimeProvider
import org.grovealliance.fhir.contract.BusinessIdentifier
import org.grovealliance.fhir.contract.IdentifierSystem
import org.grovealliance.fhir.contract.Profile
import org.grovealliance.foundation.andThen
import org.grovealliance.foundation.mapAll
import org.grovealliance.foundation.zip
import org.grovealliance.questionnaire.internal.model.GroveLanguageResolver
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaire
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireAnswers
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireEvaluation
import dev.ohs.fhir.model.r4.String as FhirString

/**
 * Builds FHIR `QuestionnaireResponse`s from answers, with items nested as in the questionnaire.
 */
internal class FhirResponseMapper(
    private val answers: FhirAnswerMapper,
    private val timeProvider: TimeProvider,
    private val languages: GroveLanguageResolver,
) {

    /**
     * A response item while it is being assembled: items attach to it, or to its first answer when it
     * has one.
     */
    private class Node(
        val linkId: String,
        val text: String?,
        val answers: List<QuestionnaireResponse.Item.Answer> = emptyList(),
    ) {
        val items = mutableListOf<Node>()
        val answerItems = mutableListOf<Node>()

        fun attach(child: Node) {
            if (answers.isEmpty()) items += child else answerItems += child
        }

        fun item(): QuestionnaireResponse.Item = QuestionnaireResponse.Item(
            linkId = FhirString(value = linkId),
            text = text?.let { FhirString(value = it) },
            answer = answers.mapIndexed { index, answer ->
                if (index == 0 && answerItems.isNotEmpty()) answer.copy(item = answerItems.map(Node::item)) else answer
            },
            item = items.map(Node::item),
        )
    }

    /**
     * The completed response for [evaluation] in the Grove Questionnaire Response profile; a failure
     * when the questionnaire lacks a url, a semantic version or a language, or an answer has no FHIR
     * form.
     */
    fun mapResponse(
        evaluation: GroveQuestionnaireEvaluation,
        context: FhirResponseContext,
    ): Result<QuestionnaireResponse> {
        val questionnaire = evaluation.questionnaire
        val metadata = questionnaire.metadata
        val baseLanguage = metadata.language ?: return FhirMappingError.failure("The questionnaire states no language")
        val language = languages.renderingLanguage(questionnaire) ?: baseLanguage
        val inBaseLanguage = languages.isBaseLanguage(questionnaire, language)
        return canonical(metadata.url, metadata.version).andThen { (url, canonical) ->
            zip(
                identifier(url, context),
                mapItems(questionnaire, evaluation.submittedAnswers(), inBaseLanguage, dropsUnconvertible = false),
            ) { identifier, items ->
                QuestionnaireResponse(
                    meta = Meta(profile = listOf(Canonical(value = Profile.Questionnaire.GROVE_QUESTIONNAIRE_RESPONSE))),
                    language = Code(value = language),
                    extension = listOfNotNull(completionMode(), context.writerContext?.extension()),
                    identifier = identifier,
                    questionnaire = Canonical(value = canonical),
                    status = Enumeration(value = QuestionnaireResponseStatus.Completed),
                    subject = context.subject,
                    authored = authored(),
                    author = context.author,
                    source = context.source,
                    item = items,
                )
            }
        }
    }

    private fun canonical(
        url: String?,
        version: String?,
    ): Result<Pair<String, String>> = when {
        url == null -> FhirMappingError.failure("The questionnaire has no url")
        version == null -> FhirMappingError.failure("The questionnaire has no version")
        !SEMANTIC_VERSION.matches(version) -> FhirMappingError.failure("The questionnaire version '$version' is not a semantic version")
        listOf(url, version).any { it.contains('|') || it.contains('#') } ->
            FhirMappingError.failure("Invalid questionnaire canonical '$url|$version'")
        else -> Result.success(url to "$url|$version")
    }

    private fun identifier(
        url: String,
        context: FhirResponseContext,
    ): Result<Identifier> = IdentifierSystem.create(url)
        .andThen { system -> BusinessIdentifier.create(system, context.id.toString().lowercase()) }
        .map { Identifier(system = Uri(value = it.system.rawValue), value = FhirString(value = it.value)) }
        .recoverCatching { throw FhirMappingError("The response identifier is incomplete: ${it.message}") }

    private fun completionMode(): Extension = Extension(
        url = COMPLETION_MODE,
        value = Extension.Value.CodeableConcept(
            CodeableConcept(
                coding = listOf(
                    Coding(
                        system = Uri(value = PARTICIPATION_MODE),
                        code = Code(value = "ELECTRONIC"),
                        display = FhirString(value = "electronic data"),
                    ),
                ),
            ),
        ),
    )

    private fun authored(): DateTime {
        val now = timeProvider.nowZonedDateTime()
        return DateTime(
            value = FhirDateTime.DateTime(
                dateTime = now.toLocalDateTime().withNano(now.nano / NANOS_PER_MILLI * NANOS_PER_MILLI).toKotlinLocalDateTime(),
                utcOffset = UtcOffset(seconds = now.offset.totalSeconds),
            ),
        )
    }

    /**
     * The in-progress response expressions read. Answers without a FHIR form are left out, so one
     * half-entered answer does not stop every expression.
     */
    fun mapDraft(
        questionnaire: GroveQuestionnaire,
        answers: GroveQuestionnaireAnswers,
    ): QuestionnaireResponse = QuestionnaireResponse(
        status = Enumeration(value = QuestionnaireResponseStatus.In_Progress),
        item = mapItems(questionnaire, answers, inBaseLanguage = true, dropsUnconvertible = true).getOrDefault(emptyList()),
    )

    /**
     * The response items for [answers], in section order.
     */
    fun mapItems(
        questionnaire: GroveQuestionnaire,
        answers: GroveQuestionnaireAnswers,
        inBaseLanguage: Boolean,
        dropsUnconvertible: Boolean,
    ): Result<List<QuestionnaireResponse.Item>> = questionnaire.sections.mapAll { section ->
        flatItems(section, answers, inBaseLanguage, dropsUnconvertible).map { flat ->
            val items = groupWrapped(withChildrenAttached(flat, section), section, inBaseLanguage)
            when {
                items.isEmpty() -> emptyList()
                section.fhirGroupId != null -> listOf(
                    node(section.fhirGroupId, section.title.base, inBaseLanguage).apply { this.items += items },
                )
                else -> items
            }.map(Node::item)
        }
    }.map { it.flatten() }

    private fun flatItems(
        section: GroveQuestionnaire.Section,
        answers: GroveQuestionnaireAnswers,
        inBaseLanguage: Boolean,
        dropsUnconvertible: Boolean,
    ): Result<Map<String, Node>> = section.tasks
        .mapNotNull { task -> answers.value(task.id)?.let { task to it } }
        .mapAll { (task, value) ->
            val mapped = this.answers.mapAnswers(task, value, inBaseLanguage).map { answers ->
                task.id to node(task.id, task.title.base, inBaseLanguage, answers)
            }
            if (dropsUnconvertible) Result.success(mapped.getOrNull()) else mapped
        }
        .map { items -> items.filterNotNull().toMap(LinkedHashMap()) }

    private fun withChildrenAttached(
        items: Map<String, Node>,
        section: GroveQuestionnaire.Section,
    ): Map<String, Node> {
        val attached = LinkedHashMap(items)
        section.tasks.asReversed().forEach { task ->
            val parentId = task.parentTaskId ?: return@forEach
            val child = attached.remove(task.id) ?: return@forEach
            attached.getOrPut(parentId) { Node(linkId = parentId, text = null) }.attach(child)
        }
        return attached
    }

    private fun groupWrapped(
        items: Map<String, Node>,
        section: GroveQuestionnaire.Section,
        inBaseLanguage: Boolean,
    ): List<Node> {
        val result = mutableListOf<Node>()
        val open = ArrayDeque<Pair<String, Node>>()
        fun close(depth: Int) {
            while (open.size > depth) {
                val (_, closed) = open.removeLast()
                open.lastOrNull()?.second?.attach(closed) ?: result.add(closed)
            }
        }
        section.tasks.filter { it.parentTaskId == null }.forEach { task ->
            val taskItem = items[task.id] ?: return@forEach
            val path = task.groupPath
            val shared = path.zip(open).takeWhile { (group, wrapper) -> group.id == wrapper.first }.size
            close(shared)
            path.drop(shared).forEach { group -> open.addLast(group.id to node(group.id, group.title.base, inBaseLanguage)) }
            open.lastOrNull()?.second?.attach(taskItem) ?: result.add(taskItem)
        }
        close(0)
        return result
    }

    private fun node(
        linkId: String,
        text: String,
        inBaseLanguage: Boolean,
        answers: List<QuestionnaireResponse.Item.Answer> = emptyList(),
    ): Node = Node(
        linkId = linkId,
        text = text.takeIf { inBaseLanguage && it.isNotEmpty() },
        answers = answers,
    )

    private companion object {
        const val COMPLETION_MODE = "http://hl7.org/fhir/StructureDefinition/questionnaireresponse-completionMode"
        const val PARTICIPATION_MODE = "http://terminology.hl7.org/CodeSystem/v3-ParticipationMode"
        const val NANOS_PER_MILLI = 1_000_000

        /**
         * Semantic Versioning 2.0.0, as its specification states it.
         */
        val SEMANTIC_VERSION = Regex(
            "^(0|[1-9]\\d*)\\.(0|[1-9]\\d*)\\.(0|[1-9]\\d*)" +
                "(?:-((?:0|[1-9]\\d*|\\d*[a-zA-Z-][0-9a-zA-Z-]*)(?:\\.(?:0|[1-9]\\d*|\\d*[a-zA-Z-][0-9a-zA-Z-]*))*))?" +
                "(?:\\+([0-9a-zA-Z-]+(?:\\.[0-9a-zA-Z-]+)*))?$",
        )
    }
}
