//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.fhir

import dev.ohs.fhir.model.r4.Questionnaire
import dev.ohs.fhir.model.r4.QuestionnaireResponse
import dev.ohs.fhir.model.r4.terminologies.QuestionnaireItemType
import org.grovealliance.foundation.andThen
import org.grovealliance.foundation.mapAll
import org.grovealliance.foundation.zip
import org.grovealliance.questionnaire.internal.model.GroveEnableCondition
import org.grovealliance.questionnaire.internal.model.GroveLocalizedText
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaire
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireEvaluation
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireTask

/**
 * Maps FHIR R4 questionnaires to the module's questionnaire model, and its answers to FHIR R4
 * questionnaire responses.
 */
internal interface QuestionnaireFhirMapper {

    /**
     * The model of [questionnaire], or a failure naming the content that cannot be shown. Never throws.
     */
    fun map(questionnaire: Questionnaire): Result<GroveQuestionnaire>

    /**
     * The completed FHIR response for [evaluation]; a failure naming what keeps it from being
     * exported.
     */
    fun mapResponse(
        evaluation: GroveQuestionnaireEvaluation,
        context: FhirResponseContext,
    ): Result<QuestionnaireResponse>
}

/**
 * Default [QuestionnaireFhirMapper]: top-level groups become sections, nested groups are flattened
 * into their section's tasks. FHIRPath date bounds and custom question kinds are not mapped.
 */
internal class QuestionnaireFhirMapperImpl(
    private val metadata: FhirMetadataMapper,
    private val conditions: FhirConditionMapper,
    private val kinds: FhirTaskKindMapper,
    private val items: FhirItemMapper,
    private val values: FhirValueMapper,
    private val responses: FhirResponseMapper,
) : QuestionnaireFhirMapper {

    private data class Context(
        val questionnaire: Questionnaire,
        val parentCondition: GroveEnableCondition = GroveEnableCondition.Always,
        val groupPath: List<GroveQuestionnaireTask.Group> = emptyList(),
        val parentTaskId: String? = null,
    )

    override fun map(questionnaire: Questionnaire): Result<GroveQuestionnaire> =
        zip(metadata.map(questionnaire), checkItems(questionnaire.item, seen = mutableSetOf())) { metadata, _ -> metadata }
            .andThen { metadata ->
                sections(questionnaire).map { sections -> GroveQuestionnaire(metadata = metadata, sections = sections.map(::simplified)) }
            }
            .andThen(::validated)

    override fun mapResponse(
        evaluation: GroveQuestionnaireEvaluation,
        context: FhirResponseContext,
    ): Result<QuestionnaireResponse> = responses.mapResponse(evaluation, context)

    private fun checkItems(
        items: List<Questionnaire.Item>,
        seen: MutableSet<String>,
    ): Result<Unit> = items.mapAll { item ->
        val modifier = item.modifierExtension.firstOrNull()
        val linkId = item.linkId.value
        when {
            modifier != null -> FhirMappingError.failure("Unsupported modifierExtension '${modifier.url}' on item '$linkId'")
            linkId == null -> FhirMappingError.failure("Questionnaire item without 'linkId'")
            !seen.add(linkId) -> FhirMappingError.failure("Duplicate linkId '$linkId' in questionnaire")
            item.type.value == null -> FhirMappingError.failure("Questionnaire item '$linkId' without 'type'")
            else -> checkItems(item.item, seen)
        }
    }.map { }

    private fun sections(questionnaire: Questionnaire): Result<List<GroveQuestionnaire.Section>> {
        if (questionnaire.item.isEmpty()) return FhirMappingError.failure("Empty questionnaire")
        // One chunk per top-level group, and one per run of top-level items outside groups.
        val chunks = mutableListOf<MutableList<Questionnaire.Item>>()
        questionnaire.item.forEach { item ->
            val run = chunks.lastOrNull()?.takeIf { !it.first().isGroup }
            if (!item.isGroup && run != null) run += item else chunks += mutableListOf(item)
        }
        val context = Context(questionnaire = questionnaire)
        var runIndex = 0
        return chunks.mapAll { chunk ->
            if (chunk.first().isGroup) groupSection(chunk.single(), context) else runSection("___${runIndex++}", chunk, context)
        }
    }

    private fun runSection(
        id: String,
        run: List<Questionnaire.Item>,
        context: Context,
    ): Result<GroveQuestionnaire.Section> = run.mapAll { tasks(it, context) }.map { tasks ->
        GroveQuestionnaire.Section(
            id = id,
            title = GroveLocalizedText.Empty,
            shortTitle = null,
            tasks = tasks.flatten(),
            codes = emptyList(),
            observationExtraction = null,
            fhirGroupId = null,
        )
    }

    private fun groupSection(
        item: Questionnaire.Item,
        context: Context,
    ): Result<GroveQuestionnaire.Section> {
        if (item.item.isEmpty()) return FhirMappingError.failure("Empty top-level group '${item.linkId.value}'")
        return conditions.map(item).andThen { condition ->
            val tasks = item.item.mapAll { tasks(it, context.copy(parentCondition = condition)) }
            zip(tasks, values.mapObservationExtraction(item.extension)) { tasks, extraction ->
                GroveQuestionnaire.Section(
                    id = item.linkId.value.orEmpty(),
                    title = values.mapLocalized(item.text) ?: GroveLocalizedText.Empty,
                    shortTitle = items.mapShortText(item),
                    tasks = tasks.flatten(),
                    codes = values.mapCodes(item.code),
                    observationExtraction = extraction,
                    fhirGroupId = item.linkId.value,
                )
            }
        }
    }

    private fun tasks(
        item: Questionnaire.Item,
        context: Context,
    ): Result<List<GroveQuestionnaireTask>> = when {
        !item.isGroup -> questionTasks(item, context)
        item.item.isEmpty() -> Result.success(emptyList())
        else -> zip(conditions.mapEnableWhen(item), values.mapObservationExtraction(item.extension)) { condition, extraction ->
            GroveQuestionnaireTask.Group(
                id = item.linkId.value.orEmpty(),
                title = values.mapLocalized(item.text) ?: GroveLocalizedText.Empty,
                shortTitle = items.mapShortText(item),
                condition = condition,
                codes = values.mapCodes(item.code),
                observationExtraction = extraction,
            )
        }.andThen { group ->
            val nested = context.copy(groupPath = context.groupPath + group)
            item.item.mapAll { tasks(it, nested) }.map { it.flatten() }
        }
    }

    private fun questionTasks(
        item: Questionnaire.Item,
        context: Context,
    ): Result<List<GroveQuestionnaireTask>> = zip(kinds.map(item, context.questionnaire), conditions.map(item)) { kind, condition ->
        kind to (context.parentCondition and condition)
    }.andThen { (kind, condition) ->
        items.map(item, kind, condition, context.groupPath, context.parentTaskId)
    }.andThen { task ->
        if (item.type.value == QuestionnaireItemType.Display || item.item.isEmpty()) return@andThen Result.success(listOf(task))
        val (helpItems, nestedItems) = item.item.partition(items::isHelp)
        val nested = context.copy(
            parentCondition = context.parentCondition and task.enabledCondition and GroveEnableCondition.HasAnswer(task.id),
            parentTaskId = task.id,
        )
        nestedItems.mapAll { tasks(it, nested) }.map { listOf(withHelp(task, helpItems)) + it.flatten() }
    }

    private fun withHelp(
        task: GroveQuestionnaireTask,
        helpItems: List<Questionnaire.Item>,
    ): GroveQuestionnaireTask {
        val helps = helpItems.mapNotNull { values.mapLocalized(it.text) }
        if (helps.isEmpty()) return task
        return task.copy(footer = GroveLocalizedText.joined(if (task.footer.isEmpty) helps else helps + task.footer, separator = "\n"))
    }

    private fun simplified(section: GroveQuestionnaire.Section) = section.copy(
        tasks = section.tasks.map { task ->
            task.copy(
                enabledCondition = task.enabledCondition.simplified(),
                groupPath = task.groupPath.map { it.copy(condition = it.condition.simplified()) },
            )
        },
    )

    private fun validated(model: GroveQuestionnaire): Result<GroveQuestionnaire> {
        val seen = mutableSetOf<String>()
        val duplicateSection = model.sections.firstOrNull { !seen.add(it.id) }
        val duplicateGroup = model.tasks.flatMap { it.groupPath }.distinctBy { it.id }.firstOrNull { !seen.add(it.id) }
        val duplicateTask = model.tasks.firstOrNull { !seen.add(it.id) }
        return when {
            duplicateSection != null -> FhirMappingError.failure("Multiple sections for id '${duplicateSection.id}'")
            duplicateGroup != null -> FhirMappingError.failure("Multiple items for group id '${duplicateGroup.id}'")
            duplicateTask != null -> FhirMappingError.failure("Multiple tasks for id '${duplicateTask.id}'")
            else -> Result.success(model)
        }
    }

    private val Questionnaire.Item.isGroup: Boolean
        get() = type.value == QuestionnaireItemType.Group
}
