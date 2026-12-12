//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class GroveQuestionnaireEvaluatorTest {
    private val evaluator = GroveQuestionnaireEvaluatorImpl(
        comparator = GroveAnswerComparator(),
        validator = GroveAnswerValidator(),
    )
    private val expressions = FakeGroveExpressionEvaluator()
    private val yes = GroveAnswerValueFixtures.createYesNo(value = true)
    private val no = GroveAnswerValueFixtures.createYesNo(value = false)

    @Test
    fun `a task is asked while its condition and every group condition hold`() {
        // given
        val group = GroveQuestionnaireTaskGroupFixtures.create(condition = isYes("gate"))
        val task = GroveQuestionnaireTaskFixtures.create(id = "task", enabledCondition = isYes("other"), groupPath = listOf(group))
        val questionnaire = questionnaireOf(task("gate"), task("other"), task)

        // when
        val onlyOwn = evaluate(questionnaire, answers("other" to yes))
        val both = evaluate(questionnaire, answers("other" to yes, "gate" to yes))

        // then
        assertThat(onlyOwn.isEnabled(task)).isFalse()
        assertThat(both.isEnabled(task)).isTrue()
    }

    @Test
    fun `the answer of a task that is not asked counts as absent`() {
        // given
        val first = task("first")
        val second = GroveQuestionnaireTaskFixtures.create(id = "second", enabledCondition = isYes("first"))
        val third = GroveQuestionnaireTaskFixtures.create(id = "third", enabledCondition = isYes("second"))
        val questionnaire = questionnaireOf(first, second, third)

        // when
        val evaluation = evaluate(questionnaire, answers("first" to no, "second" to yes))

        // then
        assertThat(evaluation.isEnabled(second)).isFalse()
        assertThat(evaluation.isEnabled(third)).isFalse()
        assertThat(evaluation.answers.value("second")).isEqualTo(yes)
    }

    @Test
    fun `conditions on the task itself or in a cycle never hold`() {
        // given
        val itself = GroveQuestionnaireTaskFixtures.create(
            id = "itself",
            enabledCondition = GroveEnableConditionFixtures.createHasAnswer(taskId = "itself"),
        )
        val first = GroveQuestionnaireTaskFixtures.create(
            id = "first",
            enabledCondition = GroveEnableConditionFixtures.createNot(condition = isYes("second")),
        )
        val second = GroveQuestionnaireTaskFixtures.create(
            id = "second",
            enabledCondition = GroveEnableConditionFixtures.createNot(condition = isYes("first")),
        )
        val questionnaire = questionnaireOf(itself, first, second)

        // when
        val evaluation = evaluate(questionnaire, answers("itself" to yes))

        // then
        assertThat(evaluation.isEnabled(itself)).isFalse()
        assertThat(evaluation.isEnabled(first)).isTrue()
        assertThat(evaluation.isEnabled(second)).isTrue()
    }

    @Test
    fun `an enable expression holds only when it is true, and a failing one is recorded once`() {
        // given
        expressions.setBoolean("shown") { Result.success(GroveExpressionEvaluator.Outcome.True) }
        expressions.setBoolean("broken") { Result.failure(IllegalStateException("bad")) }
        val shown = GroveQuestionnaireTaskFixtures.create(
            id = "shown",
            enabledCondition = GroveEnableConditionFixtures.createExpression(expression = "shown"),
        )
        val broken = GroveQuestionnaireTaskFixtures.create(
            id = "broken",
            enabledCondition = GroveEnableConditionFixtures.createExpression(expression = "broken"),
        )
        val empty = GroveQuestionnaireTaskFixtures.create(
            id = "empty",
            enabledCondition = GroveEnableConditionFixtures.createExpression(expression = "empty"),
        )

        // when
        val evaluation = evaluate(questionnaireOf(shown, broken, empty))

        // then
        assertThat(evaluation.enabledTaskIds).containsExactly("shown")
        assertThat(evaluation.expressionFailures).containsExactly(
            GroveQuestionnaireEvaluationExpressionFailureFixtures.create(taskId = "broken", expression = "broken", reason = "bad"),
        )
    }

    @Test
    fun `calculated values are laid over the answers until they settle`() {
        // given
        expressions.setValue("double") { answers ->
            Result.success(number(answers, "base")?.let { GroveAnswerValueFixtures.createNumber(value = it * 2) })
        }
        expressions.setValue("plusOne") { answers ->
            Result.success(number(answers, "doubled")?.let { GroveAnswerValueFixtures.createNumber(value = it + 1) })
        }
        val numeric = GroveTaskKindFixtures.createNumeric()
        val plusOne = GroveQuestionnaireTaskFixtures.create(id = "plusOne", kind = numeric, calculatedExpression = "plusOne")
        val doubled = GroveQuestionnaireTaskFixtures.create(id = "doubled", kind = numeric, calculatedExpression = "double")
        val questionnaire = questionnaireOf(GroveQuestionnaireTaskFixtures.create(id = "base", kind = numeric), plusOne, doubled)

        // when
        val evaluation = evaluate(questionnaire, answers("base" to GroveAnswerValueFixtures.createNumber(value = 2.0)))

        // then
        assertThat(evaluation.answers.value("doubled")).isEqualTo(GroveAnswerValueFixtures.createNumber(value = 4.0))
        assertThat(evaluation.answers.value("plusOne")).isEqualTo(GroveAnswerValueFixtures.createNumber(value = 5.0))
    }

    @Test
    fun `an empty calculated value clears the answer and a failing one keeps it`() {
        // given
        expressions.setValue("broken") { Result.failure(IllegalStateException("bad")) }
        val cleared = GroveQuestionnaireTaskFixtures.create(id = "cleared", calculatedExpression = "empty")
        val kept = GroveQuestionnaireTaskFixtures.create(id = "kept", calculatedExpression = "broken")

        // when
        val evaluation = evaluate(questionnaireOf(cleared, kept), answers("cleared" to yes, "kept" to yes))

        // then
        assertThat(evaluation.answers.value("cleared")).isNull()
        assertThat(evaluation.answers.value("kept")).isEqualTo(yes)
        assertThat(evaluation.expressionFailures.map { it.taskId }).containsExactly("kept")
    }

    @Test
    fun `enablement is settled once its question is answered or ruled out for good`() {
        // given
        val gate = GroveQuestionnaireTaskFixtures.create(id = "gate", enabledCondition = isYes("start"))
        val follow = GroveQuestionnaireTaskFixtures.create(id = "follow", enabledCondition = isYes("gate"))
        val questionnaire = questionnaireOf(task("start"), gate, follow)

        // when
        val open = evaluate(questionnaire)
        val ruledOut = evaluate(questionnaire, answers("start" to no))
        val answered = evaluate(questionnaire, answers("start" to yes, "gate" to no))

        // then
        assertThat(open.isSettled(follow)).isFalse()
        assertThat(ruledOut.isSettled(follow)).isTrue()
        assertThat(answered.isSettled(follow)).isTrue()
        assertThat(answered.isEnabled(follow)).isFalse()
    }

    @Test
    fun `a section is complete when every required question it asks is answered`() {
        // given
        val required = GroveQuestionnaireTaskFixtures.create(id = "required", isOptional = false)
        val hidden = GroveQuestionnaireTaskFixtures.create(id = "hidden", isOptional = false, isHidden = true)
        val disabled = GroveQuestionnaireTaskFixtures.create(
            id = "disabled",
            isOptional = false,
            enabledCondition = GroveEnableCondition.Never,
        )
        val section = GroveQuestionnaireSectionFixtures.create(tasks = listOf(required, hidden, disabled, task("optional")))
        val questionnaire = GroveQuestionnaireFixtures.create(sections = listOf(section))

        // when
        val unanswered = evaluate(questionnaire)
        val answered = evaluate(questionnaire, answers("required" to yes))

        // then
        assertThat(unanswered.blockingTasks(section)).containsExactly(required)
        assertThat(unanswered.isComplete(section)).isFalse()
        assertThat(answered.isComplete(section)).isTrue()
    }

    @Test
    fun `sections that show nothing are skipped`() {
        // given
        val first = sectionOf("first", task("a"))
        val disabled = sectionOf("disabled", GroveQuestionnaireTaskFixtures.create(id = "b", enabledCondition = GroveEnableCondition.Never))
        val hidden = sectionOf("hidden", GroveQuestionnaireTaskFixtures.create(id = "c", isHidden = true))
        val blank = sectionOf(
            "blank",
            GroveQuestionnaireTaskFixtures.create(id = "d", kind = GroveTaskKindFixtures.createInstructional()),
        )
        val last = sectionOf("last", task("e"))
        val questionnaire = GroveQuestionnaireFixtures.create(sections = listOf(disabled, first, hidden, blank, last))

        // when
        val evaluation = evaluate(questionnaire)

        // then
        assertThat(evaluation.firstRenderedSection()).isEqualTo(first)
        assertThat(evaluation.nextRenderedSection(first)).isEqualTo(last)
        assertThat(evaluation.nextRenderedSection(last)).isNull()
    }

    @Test
    fun `the questionnaire is complete from a section when it and every later shown section are`() {
        // given
        val first = sectionOf("first", task("a"))
        val second = sectionOf("second", GroveQuestionnaireTaskFixtures.create(id = "b", isOptional = false))
        val questionnaire = GroveQuestionnaireFixtures.create(sections = listOf(first, second))

        // when
        val unanswered = evaluate(questionnaire)
        val answered = evaluate(questionnaire, answers("b" to yes))

        // then
        assertThat(unanswered.isCompleteFromHere(first)).isFalse()
        assertThat(answered.isCompleteFromHere(first)).isTrue()
    }

    @Test
    fun `questions are counted and numbered without texts, hidden or unasked tasks`() {
        // given
        val questionnaire = questionnaireOf(
            GroveQuestionnaireTaskFixtures.create(id = "intro", kind = GroveTaskKindFixtures.createInstructional()),
            task("a"),
            GroveQuestionnaireTaskFixtures.create(id = "hidden", isHidden = true),
            GroveQuestionnaireTaskFixtures.create(id = "unasked", enabledCondition = GroveEnableCondition.Never),
            task("b"),
        )

        // when
        val evaluation = evaluate(questionnaire, answers("a" to yes))

        // then
        assertThat(evaluation.answeredQuestions()).isEqualTo(
            GroveQuestionnaireEvaluationQuestionCountFixtures.create(answered = 1, total = 2),
        )
        assertThat(evaluation.questionPositions()).containsExactly(
            "a",
            GroveQuestionnaireEvaluationPositionFixtures.create(number = 1, total = 2),
            "b",
            GroveQuestionnaireEvaluationPositionFixtures.create(number = 2, total = 2),
        )
    }

    @Test
    fun `progress counts passed pages and answered questions as done, and questions that may come as remaining`() {
        // given
        val first = sectionOf("first", task("a"), task("b"))
        val second = sectionOf(
            "second",
            task("c"),
            GroveQuestionnaireTaskFixtures.create(id = "maybe", enabledCondition = isYes("d")),
            task("d"),
        )
        val third = sectionOf("third", task("e"))
        val questionnaire = GroveQuestionnaireFixtures.create(sections = listOf(first, second, third))

        // when
        val progress = evaluate(questionnaire, answers("c" to yes)).progress(second)

        // then
        assertThat(progress).isEqualTo(GroveQuestionnaireEvaluationProgressFixtures.create(completed = 4, remaining = 4))
        assertThat(progress.fraction).isEqualTo(0.5)
    }

    @Test
    fun `submitted answers leave out unasked and instructional tasks but keep hidden ones`() {
        // given
        val questionnaire = questionnaireOf(
            task("asked"),
            GroveQuestionnaireTaskFixtures.create(id = "unasked", enabledCondition = GroveEnableCondition.Never),
            GroveQuestionnaireTaskFixtures.create(id = "text", kind = GroveTaskKindFixtures.createInstructional()),
            GroveQuestionnaireTaskFixtures.create(id = "hidden", isHidden = true),
        )
        val given = answers(
            "asked" to yes,
            "unasked" to yes,
            "text" to GroveAnswerValueFixtures.createText(text = "a"),
            "hidden" to no,
            "unknown" to yes,
        )

        // when
        val submitted = evaluate(questionnaire, given).submittedAnswers()

        // then
        assertThat(submitted.values).containsExactly("asked", yes, "hidden", no)
    }

    @Test
    fun `initial value expressions seed the answers and take precedence`() {
        // given
        expressions.setInitialValue("seed", Result.success(GroveAnswerValueFixtures.createNumber(value = 3.0)))
        val questionnaire = questionnaireOf(
            GroveQuestionnaireTaskFixtures.create(id = "plain", initialValue = yes),
            GroveQuestionnaireTaskFixtures.create(id = "seeded", initialValue = no, initialExpression = "seed"),
        )

        // when
        val initial = evaluator.initialAnswers(questionnaire, expressions)

        // then
        assertThat(initial.getOrThrow().values).containsExactly("plain", yes, "seeded", GroveAnswerValueFixtures.createNumber(value = 3.0))
    }

    @Test
    fun `a failing initial value expression fails the initial answers`() {
        // given
        expressions.setInitialValue("seed", Result.failure(IllegalStateException("bad")))
        val questionnaire = questionnaireOf(GroveQuestionnaireTaskFixtures.create(id = "seeded", initialExpression = "seed"))

        // when
        val initial = evaluator.initialAnswers(questionnaire, expressions)

        // then
        assertThat(initial.isFailure).isTrue()
    }

    @Test
    fun `an answer that breaks an error constraint is invalid with the constraint's message`() {
        // given
        val message = GroveLocalizedTextFixtures.create(base = "Must be positive")
        expressions.setBoolean("positive") { Result.success(GroveExpressionEvaluator.Outcome.False) }
        val task = GroveQuestionnaireTaskFixtures.create(
            id = "task",
            constraints = listOf(GroveQuestionnaireTaskConstraintFixtures.create(expression = "positive", message = message)),
        )

        // when
        val evaluation = evaluate(questionnaireOf(task), answers("task" to GroveAnswerValueFixtures.createYesNo()))

        // then
        assertThat(evaluation.validation(task)).isEqualTo(
            GroveAnswerValidationFixtures.createInvalid(issue = GroveValidationIssueFixtures.createConstraint(message = message)),
        )
        assertThat(evaluation.isBlocking(task)).isTrue()
    }

    @Test
    fun `warnings, empty and failing constraints leave the answer to the kind's settings`() {
        // given
        expressions.setBoolean("warning") { Result.success(GroveExpressionEvaluator.Outcome.False) }
        expressions.setBoolean("broken") { Result.failure(IllegalStateException("bad")) }
        val constraints = listOf(
            GroveQuestionnaireTaskConstraintFixtures.create(
                expression = "warning",
                severity = GroveQuestionnaireTask.Constraint.Severity.Warning,
            ),
            GroveQuestionnaireTaskConstraintFixtures.create(expression = "empty"),
            GroveQuestionnaireTaskConstraintFixtures.create(expression = "broken"),
        )
        val task = GroveQuestionnaireTaskFixtures.create(
            id = "task",
            kind = GroveTaskKindFixtures.createFreeText(maxLength = 1),
            constraints = constraints,
        )

        // when
        val evaluation = evaluate(questionnaireOf(task), answers("task" to GroveAnswerValueFixtures.createText(text = "ab")))

        // then
        assertThat(evaluation.validation(task)).isEqualTo(
            GroveAnswerValidationFixtures.createInvalid(issue = GroveValidationIssueFixtures.createTooLong(maximum = 1)),
        )
        assertThat(evaluation.expressionFailures.map { it.expression }).containsExactly("broken")
    }

    @Test
    fun `answers of tasks that are not asked are not validated`() {
        // given
        val task = GroveQuestionnaireTaskFixtures.create(
            id = "task",
            kind = GroveTaskKindFixtures.createFreeText(maxLength = 1),
            enabledCondition = GroveEnableCondition.Never,
        )

        // when
        val evaluation = evaluate(questionnaireOf(task), answers("task" to GroveAnswerValueFixtures.createText(text = "ab")))

        // then
        assertThat(evaluation.validations).isEmpty()
        assertThat(evaluation.isBlocking(task)).isFalse()
    }

    @Test
    fun `an incomplete answer blocks its section and is no step of the progress yet`() {
        // given
        val task = GroveQuestionnaireTaskFixtures.create(id = "task", kind = GroveTaskKindFixtures.createChoice(hasOtherOption = true))
        val section = GroveQuestionnaireSectionFixtures.create(tasks = listOf(task))
        val other = GroveAnswerValueFixtures.createChoice(selected = emptySet(), other = "")

        // when
        val evaluation = evaluate(GroveQuestionnaireFixtures.create(sections = listOf(section)), answers("task" to other))

        // then
        assertThat(evaluation.isComplete(section)).isFalse()
        assertThat(evaluation.progress(section)).isEqualTo(
            GroveQuestionnaireEvaluationProgressFixtures.create(completed = 0, remaining = 1),
        )
        assertThat(evaluation.answeredQuestions()).isEqualTo(
            GroveQuestionnaireEvaluationQuestionCountFixtures.create(answered = 1, total = 1),
        )
    }

    private fun evaluate(
        questionnaire: GroveQuestionnaire,
        answers: GroveQuestionnaireAnswers = GroveQuestionnaireAnswers.Empty,
    ): GroveQuestionnaireEvaluation = evaluator.evaluate(questionnaire, expressions, answers)

    private fun task(id: String): GroveQuestionnaireTask = GroveQuestionnaireTaskFixtures.create(id = id)

    private fun isYes(taskId: String): GroveEnableCondition = GroveEnableConditionFixtures.createComparison(
        taskId = taskId,
        operator = GroveEnableCondition.Operator.Equal,
        value = GroveEnableConditionValueFixtures.createYesNo(value = true),
    )

    private fun answers(vararg values: Pair<String, GroveAnswerValue>) = GroveQuestionnaireAnswersFixtures.create(values = values.toMap())

    private fun number(
        answers: GroveQuestionnaireAnswers,
        taskId: String,
    ): Double? = (answers.value(taskId) as? GroveAnswerValue.Number)?.value

    private fun sectionOf(
        id: String,
        vararg tasks: GroveQuestionnaireTask,
    ): GroveQuestionnaire.Section = GroveQuestionnaireSectionFixtures.create(id = id, tasks = tasks.toList())

    private fun questionnaireOf(vararg tasks: GroveQuestionnaireTask): GroveQuestionnaire =
        GroveQuestionnaireFixtures.create(sections = listOf(GroveQuestionnaireSectionFixtures.create(tasks = tasks.toList())))
}
