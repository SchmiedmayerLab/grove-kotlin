//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.fhir

import com.google.common.truth.Truth.assertThat
import dev.ohs.fhir.model.r4.Attachment
import dev.ohs.fhir.model.r4.Coding
import dev.ohs.fhir.model.r4.Date
import dev.ohs.fhir.model.r4.DateTime
import dev.ohs.fhir.model.r4.Decimal
import dev.ohs.fhir.model.r4.Integer
import dev.ohs.fhir.model.r4.Quantity
import dev.ohs.fhir.model.r4.Time
import dev.ohs.fhir.model.r4.Uri
import org.grovealliance.questionnaire.internal.model.GroveAnswerValue
import org.grovealliance.questionnaire.internal.model.GroveAnswerValueFixtures
import org.grovealliance.questionnaire.internal.model.GroveAttachmentsFileFixtures
import org.grovealliance.questionnaire.internal.model.GroveChoiceOptionAnswerValueFixtures
import org.grovealliance.questionnaire.internal.model.GroveChoiceOptionCodingFixtures
import org.grovealliance.questionnaire.internal.model.GroveChoiceOptionFixtures
import org.grovealliance.questionnaire.internal.model.GroveLocalizedTextFixtures
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireTaskFixtures
import org.grovealliance.questionnaire.internal.model.GroveTaskKind
import org.grovealliance.questionnaire.internal.model.GroveTaskKindFixtures
import org.grovealliance.questionnaire.internal.model.GroveTemporalValueFixtures
import org.grovealliance.questionnaire.internal.model.GroveUnitOptionFixtures
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.Base64
import dev.ohs.fhir.model.r4.Boolean as FhirBoolean
import dev.ohs.fhir.model.r4.String as FhirString
import kotlinx.datetime.LocalTime as KotlinLocalTime

class FhirAnswerMapperTest {
    private val mapper = FhirMapperFixtures.createAnswerMapper()

    @Test
    fun `yes-no and texts are booleans, strings or web addresses`() {
        // given
        val url = GroveTaskKindFixtures.createFreeText(expectsUrl = true)

        // when
        val yesNo = map(GroveTaskKindFixtures.createYesNo(), GroveAnswerValueFixtures.createYesNo(value = true))
        val text = map(GroveTaskKindFixtures.createFreeText(), GroveAnswerValueFixtures.createText(text = "Tea"))
        val address = map(url, GroveAnswerValueFixtures.createText(text = "https://example.org"))
        val notAnAddress = mapResult(url, GroveAnswerValueFixtures.createText(text = "not an address"))

        // then
        assertThat(yesNo.typed()).containsExactly("boolean:true")
        assertThat(text.typed()).containsExactly("string:Tea")
        assertThat(address.typed()).containsExactly("uri:https://example.org")
        assertThat(notAnAddress.isFailure).isTrue()
    }

    @Test
    fun `dates and times follow the question's style, a date-time with the zone's offset`() {
        // given
        val answer = GroveAnswerValueFixtures.createTemporal(
            GroveTemporalValueFixtures.createDateTime(dateTime = LocalDateTime.of(2026, 1, 1, 9, 30)),
        )

        // when
        val date = map(GroveTaskKindFixtures.createDateTime(style = GroveTaskKind.DateTime.Style.Date), answer)
        val time = map(GroveTaskKindFixtures.createDateTime(style = GroveTaskKind.DateTime.Style.Time), answer)
        val dateTime = map(GroveTaskKindFixtures.createDateTime(style = GroveTaskKind.DateTime.Style.DateAndTime), answer)

        // then
        assertThat(date.typed()).containsExactly("date:2026-01-01")
        assertThat(time.typed()).containsExactly("time:09:30:00")
        assertThat(dateTime.typed()).containsExactly("dateTime:2026-01-01T09:30:00+01:00")
    }

    @Test
    fun `numbers follow the question's value kind`() {
        // given
        val integer = GroveTaskKindFixtures.createNumeric(valueKind = GroveTaskKind.Numeric.ValueKind.Integer)
        val quantity = GroveTaskKindFixtures.createNumeric(
            valueKind = GroveTaskKind.Numeric.ValueKind.Quantity,
            unitSystem = "http://unitsofmeasure.org",
            unitCode = "mm[Hg]",
        )

        // when
        val whole = map(integer, GroveAnswerValueFixtures.createNumber(value = 3.0))
        val fraction = mapResult(integer, GroveAnswerValueFixtures.createNumber(value = 3.5))
        val decimal = map(GroveTaskKindFixtures.createNumeric(), GroveAnswerValueFixtures.createNumber(value = 2.5))
        val fixedUnit = map(quantity, GroveAnswerValueFixtures.createNumber(value = 120.0)).single() as Quantity

        // then
        assertThat(whole.typed()).containsExactly("integer:3")
        assertThat(fraction.isFailure).isTrue()
        assertThat(decimal.typed()).containsExactly("decimal:2.5")
        assertThat(
            listOf(fixedUnit.value?.value.toString().toDouble(), fixedUnit.unit?.value, fixedUnit.system?.value, fixedUnit.code?.value),
        )
            .containsExactly(120.0, "mm[Hg]", "http://unitsofmeasure.org", "mm[Hg]").inOrder()
    }

    @Test
    fun `a quantity in a chosen unit carries that unit option`() {
        // given
        val kilograms = GroveUnitOptionFixtures.create(display = GroveLocalizedTextFixtures.create(base = "kilogram"), code = "kg")
        val kind = GroveTaskKindFixtures.createNumeric(unitOptions = listOf(kilograms))

        // when
        val quantity = map(kind, GroveAnswerValueFixtures.createQuantity(value = 70.0, unitCode = "kg")).single() as Quantity

        // then
        assertThat(listOf(quantity.value?.value.toString().toDouble(), quantity.unit?.value, quantity.system?.value, quantity.code?.value))
            .containsExactly(70.0, "kilogram", "http://unitsofmeasure.org", "kg").inOrder()
    }

    @Test
    fun `picked options are their codings with display and weight, or their values, then the Other text`() {
        // given
        val coded = GroveChoiceOptionFixtures.create(
            id = "urn:s|yes",
            title = GroveLocalizedTextFixtures.create(base = "Yes"),
            coding = GroveChoiceOptionCodingFixtures.create(system = "urn:s", code = "yes"),
            weight = 2.0,
        )
        val text = GroveChoiceOptionFixtures.create(
            id = "tea",
            answerValue = GroveChoiceOptionAnswerValueFixtures.createText(value = "Tea"),
        )
        val kind = GroveTaskKindFixtures.createChoice(options = listOf(coded, text), hasOtherOption = true, allowsMultipleSelection = true)
        val answer = GroveAnswerValueFixtures.createChoice(selected = setOf(coded.id, text.id), other = "Coffee")

        // when
        val answers = map(kind, answer)
        val translated = mapper.mapAnswers(task(kind), answer, inBaseLanguage = false).getOrThrow().map { it.value?.value }
        val unknown = mapResult(kind, GroveAnswerValueFixtures.createChoice(selected = setOf("unknown")))

        // then
        val coding = answers.first() as Coding
        assertThat(listOf(coding.system?.value, coding.code?.value, coding.display?.value)).containsExactly("urn:s", "yes", "Yes").inOrder()
        assertThat((coding.extension.single { it.url == FhirUrls.ITEM_WEIGHT }.value?.value as Decimal).value.toString()).isEqualTo("2.0")
        assertThat(answers.drop(1).typed()).containsExactly("string:Tea", "string:Coffee").inOrder()
        assertThat((translated.first() as Coding).display).isNull()
        assertThat(unknown.isFailure).isTrue()
    }

    @Test
    fun `an Other chosen without text gives no answer`() {
        // given
        val kind = GroveTaskKindFixtures.createChoice(hasOtherOption = true)

        // when
        val answers = map(kind, GroveAnswerValueFixtures.createChoice(selected = emptySet(), other = ""))

        // then
        assertThat(answers).isEmpty()
    }

    @Test
    fun `files are inline attachments with their size and hash`() {
        // given
        val file = GroveAttachmentsFileFixtures.create(
            id = "file",
            fileName = "notes.txt",
            contentType = null,
            data = "abc".toByteArray(),
        )

        // when
        val attachment = map(GroveTaskKindFixtures.createFileAttachment(), GroveAnswerValueFixtures.createAttachments(listOf(file)))
            .single() as Attachment

        // then
        assertThat(listOf(attachment.id, attachment.title?.value, attachment.contentType?.value, attachment.size?.value))
            .containsExactly("file", "notes.txt", "application/octet-stream", 3)
            .inOrder()
        assertThat(Base64.getDecoder().decode(attachment.hash?.value).joinToString("") { "%02x".format(it) })
            .isEqualTo("a9993e364706816aba3e25717850c26c9cd0d89d")
    }

    @Test
    fun `a number that is not finite has no FHIR form`() {
        // given
        val decimal = GroveTaskKindFixtures.createNumeric()
        val quantity = GroveTaskKindFixtures.createNumeric(valueKind = GroveTaskKind.Numeric.ValueKind.Quantity)

        // when
        val mapped = listOf(
            mapResult(decimal, GroveAnswerValueFixtures.createNumber(value = Double.NaN)),
            mapResult(quantity, GroveAnswerValueFixtures.createNumber(value = Double.POSITIVE_INFINITY)),
            mapResult(decimal, GroveAnswerValueFixtures.createQuantity(value = Double.NEGATIVE_INFINITY, unitCode = "kg")),
        )

        // then
        assertThat(mapped.map { it.isFailure }).containsExactly(true, true, true)
    }

    @Test
    fun `an answer of another kind than the question has no FHIR form`() {
        // when
        val mapped = mapResult(GroveTaskKindFixtures.createYesNo(), GroveAnswerValueFixtures.createText())

        // then
        assertThat(mapped.isFailure).isTrue()
    }

    @Test
    fun `dates and times of options keep their type`() {
        // given
        val date = GroveChoiceOptionFixtures.create(
            id = "date",
            answerValue = GroveChoiceOptionAnswerValueFixtures.createTemporal(
                GroveTemporalValueFixtures.createDate(LocalDate.of(2026, 1, 1)),
            ),
        )
        val time = GroveChoiceOptionFixtures.create(
            id = "time",
            answerValue = GroveChoiceOptionAnswerValueFixtures.createTemporal(GroveTemporalValueFixtures.createTime(LocalTime.of(9, 0))),
        )
        val kind = GroveTaskKindFixtures.createChoice(options = listOf(date, time), allowsMultipleSelection = true)

        // when
        val answers = map(kind, GroveAnswerValueFixtures.createChoice(selected = setOf(date.id, time.id)))

        // then
        assertThat(answers.typed()).containsExactly("date:2026-01-01", "time:09:00:00").inOrder()
    }

    private fun task(kind: GroveTaskKind) = GroveQuestionnaireTaskFixtures.create(kind = kind)

    private fun mapResult(
        kind: GroveTaskKind,
        answer: GroveAnswerValue,
    ) = mapper.mapAnswers(task(kind), answer, inBaseLanguage = true)

    private fun map(
        kind: GroveTaskKind,
        answer: GroveAnswerValue,
    ): List<Any> = mapResult(kind, answer).getOrThrow().mapNotNull { it.value?.value }

    private fun List<Any>.typed(): List<String> = map { value ->
        when (value) {
            is FhirBoolean -> "boolean:${value.value}"
            is Integer -> "integer:${value.value}"
            is Decimal -> "decimal:${value.value}"
            is Uri -> "uri:${value.value}"
            is FhirString -> "string:${value.value}"
            is Date -> "date:${value.value}"
            is DateTime -> "dateTime:${value.value}"
            is Time -> "time:${value.value?.let(KotlinLocalTime.Formats.ISO::format)}"
            else -> value::class.simpleName.orEmpty()
        }
    }
}
