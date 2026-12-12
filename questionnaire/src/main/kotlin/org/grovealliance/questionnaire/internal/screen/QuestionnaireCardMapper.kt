//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.screen

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.grovealliance.questionnaire.CustomQuestion
import org.grovealliance.questionnaire.internal.model.GroveAnswerValidation
import org.grovealliance.questionnaire.internal.model.GroveAnswerValue
import org.grovealliance.questionnaire.internal.model.GroveLanguageResolver
import org.grovealliance.questionnaire.internal.model.GroveLocalizedText
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireEvaluation
import org.grovealliance.questionnaire.internal.model.GroveTaskKind
import org.grovealliance.questionnaire.internal.model.GroveValidationIssue
import org.grovealliance.resources.Strings
import org.grovealliance.ui.StringResource
import org.grovealliance.ui.questionnaire.InstructionRow
import org.grovealliance.ui.questionnaire.MenuRow
import org.grovealliance.ui.questionnaire.OptionInputRow
import org.grovealliance.ui.questionnaire.OptionListRow
import org.grovealliance.ui.questionnaire.OptionRow
import org.grovealliance.ui.questionnaire.OptionStripRow
import org.grovealliance.ui.questionnaire.QuestionCard
import org.grovealliance.ui.questionnaire.QuestionHeader
import org.grovealliance.ui.questionnaire.QuestionMessage
import org.grovealliance.ui.questionnaire.QuestionRow
import org.grovealliance.ui.questionnaire.SearchFieldRow

/**
 * Maps a task to the card asking it.
 */
internal interface QuestionnaireCardMapper {

    /**
     * The card asking the task of [input], following the answer and its validation as they change.
     */
    fun map(input: QuestionnaireCardInput): QuestionCard
}

/**
 * Default [QuestionnaireCardMapper]. Issues with the typed text or an invalid answer show at once;
 * an incomplete or missing answer only after the participant tried to move on.
 */
internal class QuestionnaireCardMapperImpl(
    private val issues: QuestionnaireIssueMapper,
    private val entries: QuestionnaireEntryRowMapper,
    private val languages: GroveLanguageResolver,
) : QuestionnaireCardMapper {

    override fun map(input: QuestionnaireCardInput): QuestionCard {
        val language = languages.renderingLanguage(input.evaluation.value.questionnaire)
        return QuestionCard(
            header = header(input, language),
            rows = rows(input, language),
            footer = shown(input.task.footer, language),
            message = QuestionMessage(
                text = derived(input) { evaluation, attempted, entryIssue ->
                    entryIssue?.let { issues.map(it, evaluation.questionnaire) } ?: message(input, evaluation, attempted)
                },
            ),
            isBlocking = derived(input) { evaluation, attempted, _ -> attempted && evaluation.isBlocking(input.task) },
        )
    }

    private fun header(
        input: QuestionnaireCardInput,
        language: String?,
    ): QuestionHeader? {
        val task = input.task
        val title = listOfNotNull(task.prefix, task.markdownText ?: task.title)
            .map { it.resolved(language) }
            .filter { it.isNotEmpty() }
        if (title.isEmpty()) return null
        return QuestionHeader(
            position = NO_POSITION,
            title = StringResource(title.joinToString(" ")),
            subtitle = shown(task.subtitle, language),
            selectionHint = null,
        )
    }

    private fun message(
        input: QuestionnaireCardInput,
        evaluation: GroveQuestionnaireEvaluation,
        attempted: Boolean,
    ): StringResource? = when (val validation = evaluation.validation(input.task)) {
        is GroveAnswerValidation.Invalid -> issues.map(validation.issue, evaluation.questionnaire)
        is GroveAnswerValidation.Incomplete -> issues.map(validation.issue, evaluation.questionnaire).takeIf { attempted }
        GroveAnswerValidation.Valid ->
            StringResource(Strings.questionnaire_answer_required).takeIf { attempted && evaluation.isMissingAnswer(input.task) }
    }

    private fun rows(
        input: QuestionnaireCardInput,
        language: String?,
    ): List<QuestionRow> = when (val kind = input.task.kind) {
        is GroveTaskKind.Instructional -> listOfNotNull(
            shown(input.task.markdownText ?: kind.text, language)?.let { InstructionRow(text = it) },
        )
        GroveTaskKind.YesNo -> yesNoRows(input)
        is GroveTaskKind.Choice -> choiceRows(input, kind, language)
        is GroveTaskKind.FreeText -> entries.mapFreeText(input, kind)
        is GroveTaskKind.Numeric -> entries.mapNumeric(input, kind, language)
        is GroveTaskKind.DateTime -> entries.mapDateTime(input, kind, language)
        is GroveTaskKind.FileAttachment -> emptyList()
        is GroveTaskKind.Custom -> kind.kind.rows(
            CustomQuestion(
                id = input.task.id,
                title = shown(input.task.markdownText ?: input.task.title, language),
                config = kind.config,
                answer = input.answered { (it as? GroveAnswerValue.Custom)?.value },
                scope = input.scope,
                onAnswer = { answer -> input.onAnswer(answer?.let { GroveAnswerValue.Custom(value = it) }) },
                showDialog = input.showDialog,
            ),
        )
    }

    private fun yesNoRows(input: QuestionnaireCardInput): List<QuestionRow> =
        listOf(true to Strings.questionnaire_yes, false to Strings.questionnaire_no).map { (value, title) ->
            val answer = GroveAnswerValue.YesNo(value = value)
            OptionRow(
                title = StringResource(title),
                subtitle = null,
                mark = OptionRow.Mark.Single,
                isSelected = input.answered { it == answer },
                onClick = { input.onAnswer(answer.takeUnless { input.answer() == answer }) },
            )
        }

    private fun choiceRows(
        input: QuestionnaireCardInput,
        kind: GroveTaskKind.Choice,
        language: String?,
    ): List<QuestionRow> {
        val other = otherRow(input, kind, language)
        val options = when {
            kind.presentation == GroveTaskKind.Choice.Presentation.DropDown -> listOf(menuRow(input, kind, language))
            kind.presentation == GroveTaskKind.Choice.Presentation.Autocomplete -> {
                val rows = kind.options.zip(optionRows(input, kind, language))
                fun matching(query: String): List<OptionRow> = rows
                    .filter { (option, _) -> option.title.resolved(language).contains(query.trim(), ignoreCase = true) }
                    .map { (_, row) -> row }
                fun noResults(
                    query: String,
                ): StringResource = StringResource(Strings.questionnaire_search_no_results, query.trim())
                listOf(
                    SearchFieldRow(
                        query = input.entry
                            .map { it?.query.orEmpty() }
                            .stateIn(input.scope, SharingStarted.Eagerly, input.entry.value?.query.orEmpty()),
                        placeholder = StringResource(Strings.questionnaire_search_placeholder),
                        onQueryChange = { query -> input.onEntry((input.entry.value ?: QuestionnaireEntry.Empty).copy(query = query)) },
                    ),
                    OptionListRow(
                        options = input.entry
                            .map { matching(it?.query.orEmpty()) }
                            .stateIn(input.scope, SharingStarted.Eagerly, matching(input.entry.value?.query.orEmpty())),
                        emptyText = input.entry
                            .map { noResults(it?.query.orEmpty()) }
                            .stateIn(input.scope, SharingStarted.Eagerly, noResults(input.entry.value?.query.orEmpty())),
                    ),
                )
            }
            kind.orientation == GroveTaskKind.Choice.Orientation.Horizontal ->
                listOf(OptionStripRow(options = optionRows(input, kind, language)))
            else -> optionRows(input, kind, language)
        }
        return options + listOfNotNull(other)
    }

    private fun optionRows(
        input: QuestionnaireCardInput,
        kind: GroveTaskKind.Choice,
        language: String?,
    ): List<OptionRow> = kind.options.map { option ->
        OptionRow(
            title = StringResource(option.title.resolved(language)),
            subtitle = shown(option.subtitle, language),
            mark = optionMark(kind),
            isSelected = input.answered { option.id in choiceOf(it).selected },
            onClick = { input.onAnswer(answerOf(choiceOf(input.answer()).toggled(option, kind))) },
        )
    }

    private fun menuRow(
        input: QuestionnaireCardInput,
        kind: GroveTaskKind.Choice,
        language: String?,
    ): MenuRow {
        fun picked(answer: GroveAnswerValue?): StringResource? = kind.options
            .filter { it.id in choiceOf(answer).selected }
            .map { it.title.resolved(language) }
            .takeIf { it.isNotEmpty() }
            ?.let { StringResource(it.joinToString(", ")) }

        fun items(answer: GroveAnswerValue?): List<MenuRow.Item> = kind.options
            .map { option ->
                MenuRow.Item(
                    title = StringResource(option.title.resolved(language)),
                    icon = null,
                    isSelected = option.id in choiceOf(answer).selected,
                    onClick = { input.onAnswer(answerOf(choiceOf(input.answer()).toggled(option, kind))) },
                )
            }

        return MenuRow(
            label = null,
            value = input.answered(::picked),
            placeholder = StringResource(Strings.questionnaire_select_placeholder),
            items = input.evaluation
                .map { items(it.answers.value(input.task.id)) }
                .stateIn(input.scope, SharingStarted.Eagerly, items(input.answer())),
        )
    }

    private fun otherRow(
        input: QuestionnaireCardInput,
        kind: GroveTaskKind.Choice,
        language: String?,
    ): OptionInputRow? {
        if (!kind.hasOtherOption) return null
        return OptionInputRow(
            title = kind.otherOptionLabel?.let { shown(it, language) } ?: StringResource(Strings.questionnaire_other),
            placeholder = StringResource(Strings.questionnaire_answer_placeholder),
            mark = optionMark(kind),
            isSelected = input.answered { choiceOf(it).other != null },
            text = input.answered { choiceOf(it).other.orEmpty() },
            onClick = { input.onAnswer(answerOf(choiceOf(input.answer()).toggledOther(kind))) },
            onTextChange = { text -> input.onAnswer(answerOf(choiceOf(input.answer()).withOtherText(text))) },
        )
    }

    private fun optionMark(kind: GroveTaskKind.Choice): OptionRow.Mark =
        if (kind.allowsMultipleSelection) OptionRow.Mark.Multiple else OptionRow.Mark.Single

    private fun choiceOf(answer: GroveAnswerValue?): GroveAnswerValue.Choice =
        answer as? GroveAnswerValue.Choice ?: GroveAnswerValue.Choice.Empty

    private fun answerOf(choice: GroveAnswerValue.Choice): GroveAnswerValue.Choice? = choice.takeUnless { it.isEmpty }

    private fun shown(
        text: GroveLocalizedText,
        language: String?,
    ): StringResource? = text.resolved(language).takeIf { it.isNotEmpty() }?.let { StringResource(it) }

    private fun <T> derived(
        input: QuestionnaireCardInput,
        transform: (GroveQuestionnaireEvaluation, Boolean, GroveValidationIssue?) -> T,
    ): StateFlow<T> = combine(input.evaluation, input.continueAttempted, input.entry) { evaluation, attempted, entry ->
        transform(evaluation, attempted, entry?.issue)
    }.stateIn(
        input.scope,
        SharingStarted.Eagerly,
        transform(input.evaluation.value, input.continueAttempted.value, input.entry.value?.issue),
    )

    private companion object {
        val NO_POSITION: StateFlow<StringResource?> = MutableStateFlow<StringResource?>(null).asStateFlow()
    }
}
