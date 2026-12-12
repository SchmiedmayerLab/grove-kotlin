//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.fhir

import com.google.common.truth.Truth.assertThat
import dev.ohs.fhir.model.r4.Element
import dev.ohs.fhir.model.r4.Extension
import dev.ohs.fhir.model.r4.Questionnaire
import dev.ohs.fhir.model.r4.Resource
import dev.ohs.fhir.model.r4.terminologies.QuestionnaireItemType
import org.grovealliance.questionnaire.FakeQuestionKind
import org.grovealliance.questionnaire.FakeQuestionnaireValueSetSource
import org.grovealliance.questionnaire.fixtures.CodeFixtures
import org.grovealliance.questionnaire.fixtures.CodeableConceptFixtures
import org.grovealliance.questionnaire.fixtures.CodingFixtures
import org.grovealliance.questionnaire.fixtures.DateFixtures
import org.grovealliance.questionnaire.fixtures.DecimalFixtures
import org.grovealliance.questionnaire.fixtures.ExtensionFixtures
import org.grovealliance.questionnaire.fixtures.FhirBooleanFixtures
import org.grovealliance.questionnaire.fixtures.FhirStringFixtures
import org.grovealliance.questionnaire.fixtures.IntegerFixtures
import org.grovealliance.questionnaire.fixtures.QuestionnaireFixtures
import org.grovealliance.questionnaire.fixtures.QuestionnaireItemAnswerOptionFixtures
import org.grovealliance.questionnaire.fixtures.QuestionnaireItemFixtures
import org.grovealliance.questionnaire.fixtures.ValueSetConceptFixtures
import org.grovealliance.questionnaire.fixtures.ValueSetFixtures
import org.grovealliance.questionnaire.fixtures.ValueSetIncludeFixtures
import org.grovealliance.questionnaire.internal.model.GroveAnswerValueFixtures
import org.grovealliance.questionnaire.internal.model.GroveChoiceOptionAnswerValueFixtures
import org.grovealliance.questionnaire.internal.model.GroveChoiceOptionCodingFixtures
import org.grovealliance.questionnaire.internal.model.GroveChoiceOptionFixtures
import org.grovealliance.questionnaire.internal.model.GroveLocalizedTextFixtures
import org.grovealliance.questionnaire.internal.model.GroveNumericInputModeFixtures
import org.grovealliance.questionnaire.internal.model.GroveTaskKind
import org.grovealliance.questionnaire.internal.model.GroveTaskKindFixtures
import org.grovealliance.questionnaire.internal.model.GroveTemporalValueFixtures
import org.grovealliance.questionnaire.internal.model.QuestionKinds
import org.junit.Test
import java.time.LocalDate

class FhirTaskKindMapperTest {
    private val valueSets = FakeQuestionnaireValueSetSource()
    private val mapper = FhirMapperFixtures.createQuestionnaireMapper()
    private val questionKind = FakeQuestionKind()
    private val withQuestionKind = FhirMapperFixtures.createQuestionnaireMapper(questionKinds = QuestionKinds(kinds = listOf(questionKind)))

    @Test
    fun `reads coded, string and integer options with prefix, weight and exclusivity`() {
        // given
        val item = QuestionnaireItemFixtures.create(
            type = QuestionnaireItemType.Choice,
            answerOptions = listOf(
                QuestionnaireItemAnswerOptionFixtures.create(
                    value = CodingFixtures.create(system = "urn:s", code = "a", display = "Always"),
                    extensions = listOf(
                        extension(FhirUrls.OPTION_PREFIX, FhirStringFixtures.create(value = "A.")),
                        extension(FhirUrls.ITEM_WEIGHT, DecimalFixtures.create(value = 3.0)),
                        extension(FhirUrls.OPTION_EXCLUSIVE, FhirBooleanFixtures.create(value = true)),
                    ),
                ),
                QuestionnaireItemAnswerOptionFixtures.create(value = FhirStringFixtures.create(value = "Sometimes")),
                QuestionnaireItemAnswerOptionFixtures.create(value = IntegerFixtures.create(value = 7)),
            ),
        )

        // when
        val choice = kind(item) as GroveTaskKind.Choice

        // then
        assertThat(choice.allowsMultipleSelection).isFalse()
        assertThat(choice.hasOtherOption).isFalse()
        assertThat(choice.options).containsExactly(
            GroveChoiceOptionFixtures.create(
                id = "urn:s|a",
                title = GroveLocalizedTextFixtures.create(base = "A. Always"),
                coding = GroveChoiceOptionCodingFixtures.create(system = "urn:s", code = "a"),
                weight = 3.0,
                isExclusive = true,
            ),
            GroveChoiceOptionFixtures.create(
                id = "string|Sometimes",
                title = GroveLocalizedTextFixtures.create(base = "Sometimes"),
                answerValue = GroveChoiceOptionAnswerValueFixtures.createText(value = "Sometimes"),
            ),
            GroveChoiceOptionFixtures.create(
                id = "integer|7",
                title = GroveLocalizedTextFixtures.create(base = "7"),
                answerValue = GroveChoiceOptionAnswerValueFixtures.createInteger(value = 7),
            ),
        ).inOrder()
    }

    @Test
    fun `repeats allow several picks within the occurrence bounds, and item controls set the presentation`() {
        // given
        val item = QuestionnaireItemFixtures.create(
            type = QuestionnaireItemType.Open_Choice,
            repeats = true,
            answerOptions = listOf(QuestionnaireItemAnswerOptionFixtures.create(value = CodingFixtures.create(system = null, code = "a"))),
            extensions = listOf(
                itemControl(code = "drop-down"),
                extension(FhirUrls.MIN_OCCURS, IntegerFixtures.create(value = 1)),
                extension(FhirUrls.MAX_OCCURS, IntegerFixtures.create(value = 2)),
                extension(FhirUrls.OPEN_LABEL, FhirStringFixtures.create(value = "Something else")),
                extension(FhirUrls.CHOICE_ORIENTATION, CodeFixtures.create(value = "horizontal")),
            ),
        )

        // when
        val choice = kind(item) as GroveTaskKind.Choice

        // then
        assertThat(choice.allowsMultipleSelection).isTrue()
        assertThat(choice.minSelections).isEqualTo(1)
        assertThat(choice.maxSelections).isEqualTo(2)
        assertThat(choice.presentation).isEqualTo(GroveTaskKind.Choice.Presentation.DropDown)
        assertThat(choice.orientation).isEqualTo(GroveTaskKind.Choice.Orientation.Horizontal)
        assertThat(choice.hasOtherOption).isTrue()
        assertThat(choice.otherOptionLabel).isEqualTo(GroveLocalizedTextFixtures.create(base = "Something else"))
        assertThat(choice.options.single().id).isEqualTo("a")
    }

    @Test
    fun `reads options from a contained value set`() {
        // given
        val valueSet = ValueSetFixtures.create(
            id = "answers",
            includes = listOf(
                ValueSetIncludeFixtures.create(
                    system = "urn:s",
                    concepts = listOf(
                        ValueSetConceptFixtures.create(code = "y", display = "Yes"),
                        ValueSetConceptFixtures.create(code = "n", display = "No"),
                    ),
                ),
            ),
        )
        val item = QuestionnaireItemFixtures.create(type = QuestionnaireItemType.Choice, answerValueSet = "#answers")

        // when
        val choice = kind(item, contained = listOf(valueSet)) as GroveTaskKind.Choice

        // then
        assertThat(choice.options.map { it.id }).containsExactly("urn:s|y", "urn:s|n").inOrder()
        assertThat(choice.options.map { it.title.base }).containsExactly("Yes", "No").inOrder()
    }

    @Test
    fun `reads options from a value set the source supplies`() {
        // given
        val canonical = "https://example.org/ValueSet/mood|1.0.0"
        val valueSet = ValueSetFixtures.create(
            id = "mood",
            url = "https://example.org/ValueSet/mood",
            version = "1.0.0",
            includes = listOf(
                ValueSetIncludeFixtures.create(
                    system = "urn:mood",
                    concepts = listOf(ValueSetConceptFixtures.create(code = "calm", display = "Calm")),
                ),
            ),
        )
        valueSets.setValueSet(canonical = canonical, valueSet = valueSet)
        val item = QuestionnaireItemFixtures.create(type = QuestionnaireItemType.Choice, answerValueSet = canonical)

        // when
        val choice = FhirMapperFixtures.createQuestionnaireMapper(valueSets = valueSets)
            .map(QuestionnaireFixtures.create(items = listOf(item)))
            .getOrThrow()
            .tasks
            .first()
            .kind as GroveTaskKind.Choice

        // then
        assertThat(choice.options.map { it.id }).containsExactly("urn:mood|calm")
        assertThat(choice.options.map { it.title.base }).containsExactly("Calm")
        assertThat(valueSets.requestedCanonicals).containsExactly(canonical)
    }

    @Test
    fun `fails for a value set the source does not know`() {
        // given
        val canonical = "https://example.org/ValueSet/unknown"
        val item = QuestionnaireItemFixtures.create(type = QuestionnaireItemType.Choice, answerValueSet = canonical)

        // when
        val failure = FhirMapperFixtures.createQuestionnaireMapper(valueSets = valueSets)
            .map(QuestionnaireFixtures.create(items = listOf(item)))
            .exceptionOrNull()

        // then
        assertThat(failure).isInstanceOf(FhirMappingError::class.java)
        assertThat(valueSets.requestedCanonicals).containsExactly(canonical)
    }

    @Test
    fun `reads integer, slider and unit settings of numbers`() {
        // given
        val integer = QuestionnaireItemFixtures.create(
            type = QuestionnaireItemType.Integer,
            extensions = listOf(
                extension(FhirUrls.MIN_VALUE, IntegerFixtures.create(value = 0)),
                extension(FhirUrls.MAX_VALUE, IntegerFixtures.create(value = 10)),
            ),
        )
        val slider = QuestionnaireItemFixtures.create(
            type = QuestionnaireItemType.Decimal,
            extensions = listOf(
                itemControl(code = "slider"),
                extension(FhirUrls.SLIDER_STEP_VALUE, IntegerFixtures.create(value = 2)),
                extension(FhirUrls.MAX_DECIMAL_PLACES, IntegerFixtures.create(value = 1)),
            ),
        )
        val units = QuestionnaireItemFixtures.create(
            type = QuestionnaireItemType.Quantity,
            extensions = listOf(
                extension(FhirUrls.UNIT_OPTION, CodingFixtures.create(system = UCUM, code = "kg", display = "kg")),
                extension(FhirUrls.UNIT_OPTION, CodingFixtures.create(system = UCUM, code = "[lb_av]", display = "lb")),
            ),
        )

        // when
        val integerKind = kind(integer) as GroveTaskKind.Numeric
        val sliderKind = kind(slider) as GroveTaskKind.Numeric
        val unitsKind = kind(units) as GroveTaskKind.Numeric

        // then
        assertThat(integerKind.inputMode).isEqualTo(GroveNumericInputModeFixtures.createNumberPad(integer = true))
        assertThat(integerKind.valueKind).isEqualTo(GroveTaskKind.Numeric.ValueKind.Integer)
        assertThat(integerKind.minimum).isEqualTo(0.0)
        assertThat(integerKind.maximum).isEqualTo(10.0)
        assertThat(sliderKind.inputMode).isEqualTo(GroveNumericInputModeFixtures.createSlider(step = 2.0))
        assertThat(sliderKind.maxDecimalPlaces).isEqualTo(1)
        assertThat(unitsKind.unitOptions.map { it.code }).containsExactly("kg", "[lb_av]").inOrder()
        assertThat(unitsKind.unitCode).isNull()
        assertThat(unitsKind.unit).isEqualTo(GroveLocalizedTextFixtures.create(base = "kg"))
    }

    @Test
    fun `reads free text settings`() {
        // given
        val text = QuestionnaireItemFixtures.create(
            type = QuestionnaireItemType.Text,
            maxLength = 200,
            extensions = listOf(
                extension(FhirUrls.MIN_LENGTH, IntegerFixtures.create(value = 2)),
                extension(FhirUrls.REGEX, FhirStringFixtures.create(value = "[a-z]+")),
                extension(FhirUrls.KEYBOARD, CodingFixtures.create(system = null, code = "email")),
            ),
        )
        val url = QuestionnaireItemFixtures.create(type = QuestionnaireItemType.Url)

        // when
        val textKind = kind(text)
        val urlKind = kind(url)

        // then
        assertThat(textKind).isEqualTo(
            GroveTaskKindFixtures.createFreeText(
                minLength = 2,
                maxLength = 200,
                regex = "[a-z]+",
                keyboard = GroveTaskKind.FreeText.Keyboard.Email,
                isMultiline = true,
            ),
        )
        assertThat(urlKind).isEqualTo(
            GroveTaskKindFixtures.createFreeText(
                disableAutocorrection = true,
                expectsUrl = true,
                keyboard = GroveTaskKind.FreeText.Keyboard.Url,
            ),
        )
    }

    @Test
    fun `reads date bounds, time and date-time styles and attachments`() {
        // given
        val date = QuestionnaireItemFixtures.create(
            type = QuestionnaireItemType.Date,
            extensions = listOf(
                extension(FhirUrls.MIN_VALUE, DateFixtures.create(value = "2026-01-01")),
                extension(FhirUrls.MAX_VALUE, DateFixtures.create(value = "2026-01-31")),
            ),
        )
        val attachment = QuestionnaireItemFixtures.create(
            type = QuestionnaireItemType.Attachment,
            repeats = true,
            extensions = listOf(
                extension(FhirUrls.MIME_TYPE, CodeFixtures.create(value = "image/png")),
                extension(FhirUrls.MAX_SIZE, DecimalFixtures.create(value = 1024.0)),
            ),
        )

        // when
        val dateKind = kind(date)
        val timeKind = kind(QuestionnaireItemFixtures.create(type = QuestionnaireItemType.Time))
        val dateTimeKind = kind(QuestionnaireItemFixtures.create(type = QuestionnaireItemType.DateTime))
        val attachmentKind = kind(attachment)

        // then
        assertThat(dateKind).isEqualTo(
            GroveTaskKindFixtures.createDateTime(
                style = GroveTaskKind.DateTime.Style.Date,
                minValue = GroveTemporalValueFixtures.createDate(date = LocalDate.of(2026, 1, 1)),
                maxValue = GroveTemporalValueFixtures.createDate(date = LocalDate.of(2026, 1, 31)),
            ),
        )
        assertThat(timeKind).isEqualTo(GroveTaskKindFixtures.createDateTime(style = GroveTaskKind.DateTime.Style.Time))
        assertThat(dateTimeKind).isEqualTo(GroveTaskKindFixtures.createDateTime(style = GroveTaskKind.DateTime.Style.DateAndTime))
        assertThat(attachmentKind).isEqualTo(
            GroveTaskKindFixtures.createFileAttachment(contentTypes = setOf("image/png"), maxSize = 1024, allowsMultipleSelection = true),
        )
    }

    @Test
    fun `fails for kinds and settings it cannot show`() {
        // given
        val items = listOf(
            QuestionnaireItemFixtures.create(type = QuestionnaireItemType.Reference),
            QuestionnaireItemFixtures.create(type = QuestionnaireItemType.Display),
            QuestionnaireItemFixtures.create(type = QuestionnaireItemType.Choice),
            QuestionnaireItemFixtures.create(type = QuestionnaireItemType.Choice, answerValueSet = "http://example.org/ValueSet/x"),
            QuestionnaireItemFixtures.create(
                type = QuestionnaireItemType.String,
                extensions = listOf(extension(FhirUrls.REGEX, FhirStringFixtures.create(value = "[a-"))),
            ),
            QuestionnaireItemFixtures.create(
                type = QuestionnaireItemType.Date,
                extensions = listOf(extension(FhirUrls.MIN_VALUE, FhirStringFixtures.create(value = "today()"))),
            ),
        )

        // when
        val failures = items.map { mapper.map(QuestionnaireFixtures.create(items = listOf(it))).exceptionOrNull() }

        // then
        assertThat(failures.all { it is FhirMappingError }).isTrue()
    }

    @Test
    fun `an item an app-defined kind claims is asked as that kind, starting with the kind's answer`() {
        // given
        questionKind.setClaimed(linkId = "height")
        questionKind.setInitialAnswer(inches = 64)
        val height = QuestionnaireItemFixtures.create(linkId = "height", type = QuestionnaireItemType.Quantity)
        val weight = QuestionnaireItemFixtures.create(linkId = "weight", type = QuestionnaireItemType.Decimal)

        // when
        val tasks = withQuestionKind.map(QuestionnaireFixtures.create(items = listOf(height, weight))).getOrThrow().tasks

        // then
        assertThat(tasks.map { it.kind }).containsExactly(
            GroveTaskKindFixtures.createCustom(kind = questionKind, config = "height"),
            GroveTaskKindFixtures.createNumeric(),
        ).inOrder()
        assertThat(tasks.map { it.initialValue }).containsExactly(GroveAnswerValueFixtures.createCustom(value = 64), null).inOrder()
    }

    @Test
    fun `an item whose settings an app-defined kind can't read fails the mapping`() {
        // given
        questionKind.setBroken(linkId = "height")
        val height = QuestionnaireItemFixtures.create(linkId = "height", type = QuestionnaireItemType.Quantity)

        // when
        val result = withQuestionKind.map(QuestionnaireFixtures.create(items = listOf(height)))

        // then
        assertThat(result.isFailure).isTrue()
    }

    private fun kind(
        item: Questionnaire.Item,
        contained: List<Resource> = emptyList(),
    ): GroveTaskKind = mapper.map(QuestionnaireFixtures.create(contained = contained, items = listOf(item)))
        .getOrThrow()
        .tasks
        .first()
        .kind

    private fun extension(
        url: String,
        value: Element,
    ): Extension = ExtensionFixtures.create(url = url, value = value)

    private fun itemControl(code: String): Extension = extension(
        FhirUrls.ITEM_CONTROL,
        CodeableConceptFixtures.create(codings = listOf(CodingFixtures.create(system = null, code = code))),
    )

    private companion object {
        const val UCUM = "http://unitsofmeasure.org"
    }
}
