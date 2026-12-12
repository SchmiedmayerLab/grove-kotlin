//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.fhir

import dev.ohs.fhir.model.r4.Attachment
import dev.ohs.fhir.model.r4.Base64Binary
import dev.ohs.fhir.model.r4.Code
import dev.ohs.fhir.model.r4.Coding
import dev.ohs.fhir.model.r4.Date
import dev.ohs.fhir.model.r4.DateTime
import dev.ohs.fhir.model.r4.Decimal
import dev.ohs.fhir.model.r4.Extension
import dev.ohs.fhir.model.r4.FhirDate
import dev.ohs.fhir.model.r4.FhirDateTime
import dev.ohs.fhir.model.r4.FhirDecimal
import dev.ohs.fhir.model.r4.Integer
import dev.ohs.fhir.model.r4.Quantity
import dev.ohs.fhir.model.r4.QuestionnaireResponse.Item.Answer
import dev.ohs.fhir.model.r4.Time
import dev.ohs.fhir.model.r4.UnsignedInt
import dev.ohs.fhir.model.r4.Uri
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.toKotlinLocalDate
import kotlinx.datetime.toKotlinLocalDateTime
import kotlinx.datetime.toKotlinLocalTime
import org.grovealliance.core.foundation.TimeProvider
import org.grovealliance.foundation.mapAll
import org.grovealliance.questionnaire.internal.model.GroveAnswerValue
import org.grovealliance.questionnaire.internal.model.GroveQuestionnaireTask
import org.grovealliance.questionnaire.internal.model.GroveTaskKind
import org.grovealliance.questionnaire.internal.model.GroveTemporalValue
import java.math.BigDecimal
import java.net.URI
import java.net.URISyntaxException
import java.security.MessageDigest
import java.util.Base64
import dev.ohs.fhir.model.r4.Boolean as FhirBoolean
import dev.ohs.fhir.model.r4.String as FhirString

/**
 * Maps answers to the answers of a FHIR `QuestionnaireResponse` item, in the value type the
 * question expects.
 */
internal class FhirAnswerMapper(
    private val timeProvider: TimeProvider,
) {

    /**
     * The FHIR answers of [value] to [task]; a failure when it has no FHIR form.
     */
    @Suppress("detekt:CyclomaticComplexMethod")
    fun mapAnswers(
        task: GroveQuestionnaireTask,
        value: GroveAnswerValue,
        inBaseLanguage: Boolean,
    ): Result<List<Answer>> {
        val mapped = when (val kind = task.kind) {
            is GroveTaskKind.YesNo -> (value as? GroveAnswerValue.YesNo)?.let {
                Result.success(listOf(Answer.Value.Boolean(FhirBoolean(value = it.value))))
            }
            is GroveTaskKind.FreeText -> (value as? GroveAnswerValue.Text)?.let { text(task, kind, it.text).map(::listOf) }
            is GroveTaskKind.DateTime -> (value as? GroveAnswerValue.Temporal)?.let {
                Result.success(listOf(temporal(kind.style, it.value)))
            }
            is GroveTaskKind.Numeric -> numeric(task, kind, value)
            is GroveTaskKind.Choice -> (value as? GroveAnswerValue.Choice)?.let { choice(task, kind, it, inBaseLanguage) }
            is GroveTaskKind.FileAttachment -> (value as? GroveAnswerValue.Attachments)?.let {
                Result.success(it.files.map(::attachment))
            }
            is GroveTaskKind.Custom -> kind.fhirValues(value)
            is GroveTaskKind.Instructional -> null
        } ?: FhirMappingError.failure("No FHIR answer for ${value::class.simpleName} on '${task.id}'")
        return mapped.map { answers -> answers.map { Answer(value = it) } }
    }

    private fun text(
        task: GroveQuestionnaireTask,
        kind: GroveTaskKind.FreeText,
        text: String,
    ): Result<Answer.Value> {
        if (!kind.expectsUrl) return Result.success(Answer.Value.String(FhirString(value = text)))
        return try {
            URI(text)
            Result.success(Answer.Value.Uri(Uri(value = text)))
        } catch (_: URISyntaxException) {
            FhirMappingError.failure("Answer to url item '${task.id}' is not a valid URI")
        }
    }

    private fun temporal(
        style: GroveTaskKind.DateTime.Style,
        value: GroveTemporalValue,
    ): Answer.Value = when (style) {
        GroveTaskKind.DateTime.Style.Date -> Answer.Value.Date(date(value))
        GroveTaskKind.DateTime.Style.Time -> Answer.Value.Time(time(value))
        GroveTaskKind.DateTime.Style.DateAndTime -> {
            val dateTime = value.asDateTime().withNano(0)
            val offset = dateTime.atZone(timeProvider.currentZone()).offset
            Answer.Value.DateTime(
                DateTime(
                    value = FhirDateTime.DateTime(
                        dateTime = dateTime.toKotlinLocalDateTime(),
                        utcOffset = UtcOffset(seconds = offset.totalSeconds),
                    ),
                ),
            )
        }
    }

    private fun date(value: GroveTemporalValue): Date = Date(value = FhirDate.Date(value.asDate().toKotlinLocalDate()))

    private fun time(value: GroveTemporalValue): Time = Time(value = value.asTime().withNano(0).toKotlinLocalTime())

    private fun numeric(
        task: GroveQuestionnaireTask,
        kind: GroveTaskKind.Numeric,
        value: GroveAnswerValue,
    ): Result<List<Answer.Value>>? = when (value) {
        is GroveAnswerValue.Number -> if (value.value.isFinite()) number(task, kind, value.value).map(::listOf) else notFinite(task)
        is GroveAnswerValue.Quantity -> if (value.value.isFinite()) {
            Result.success(listOf(Answer.Value.Quantity(quantity(kind, value))))
        } else {
            notFinite(task)
        }
        else -> null
    }

    private fun notFinite(task: GroveQuestionnaireTask): Result<List<Answer.Value>> =
        FhirMappingError.failure("Answer to '${task.id}' is not a finite number")

    private fun number(
        task: GroveQuestionnaireTask,
        kind: GroveTaskKind.Numeric,
        value: Double,
    ): Result<Answer.Value> = when (kind.valueKind) {
        GroveTaskKind.Numeric.ValueKind.Integer -> value.toInt()
            .takeIf { it.toDouble() == value }
            ?.let { Result.success(Answer.Value.Integer(Integer(value = it))) }
            ?: FhirMappingError.failure("Answer to integer item '${task.id}' is not an integer")
        GroveTaskKind.Numeric.ValueKind.Decimal -> Result.success(Answer.Value.Decimal(decimal(value)))
        GroveTaskKind.Numeric.ValueKind.Quantity -> Result.success(
            Answer.Value.Quantity(
                Quantity(
                    `value` = decimal(value),
                    unit = FhirString(value = kind.unit.base.ifEmpty { kind.unitCode }),
                    system = kind.unitSystem?.let { Uri(value = it) },
                    code = kind.unitCode?.let { Code(value = it) },
                ),
            ),
        )
    }

    private fun decimal(value: Double): Decimal = Decimal(value = FhirDecimal.fromString(BigDecimal.valueOf(value).toPlainString()))

    private fun quantity(
        kind: GroveTaskKind.Numeric,
        value: GroveAnswerValue.Quantity,
    ): Quantity {
        val option = kind.unitOptions.firstOrNull { it.code == value.unitCode }
        return Quantity(
            `value` = decimal(value.value),
            unit = FhirString(value = option?.display?.base ?: kind.unit.base.ifEmpty { value.unitCode }),
            system = (option?.system ?: kind.unitSystem)?.let { Uri(value = it) },
            code = Code(value = value.unitCode),
        )
    }

    private fun choice(
        task: GroveQuestionnaireTask,
        kind: GroveTaskKind.Choice,
        value: GroveAnswerValue.Choice,
        inBaseLanguage: Boolean,
    ): Result<List<Answer.Value>> = value.selected.toList().mapAll { optionId ->
        kind.options.firstOrNull { it.id == optionId }
            ?.let { Result.success(optionValue(it, inBaseLanguage)) }
            ?: FhirMappingError.failure("Unknown option '$optionId' on '${task.id}'")
    }.map { picked ->
        picked + listOfNotNull(value.other?.takeIf { it.isNotEmpty() }?.let { Answer.Value.String(FhirString(value = it)) })
    }

    private fun optionValue(
        option: GroveTaskKind.Choice.Option,
        inBaseLanguage: Boolean,
    ): Answer.Value = when (val answerValue = option.answerValue) {
        is GroveTaskKind.Choice.Option.AnswerValue.Text -> Answer.Value.String(FhirString(value = answerValue.value))
        is GroveTaskKind.Choice.Option.AnswerValue.Integer -> Answer.Value.Integer(Integer(value = answerValue.value))
        is GroveTaskKind.Choice.Option.AnswerValue.Temporal -> when (val temporal = answerValue.value) {
            is GroveTemporalValue.Time -> Answer.Value.Time(time(temporal))
            else -> Answer.Value.Date(date(temporal))
        }
        null -> Answer.Value.Coding(coding(option, inBaseLanguage))
    }

    private fun coding(
        option: GroveTaskKind.Choice.Option,
        inBaseLanguage: Boolean,
    ): Coding = Coding(
        extension = listOfNotNull(
            option.weight?.let { Extension(url = FhirUrls.ITEM_WEIGHT, value = Extension.Value.Decimal(decimal(it))) },
        ),
        system = option.coding?.system?.let { Uri(value = it) },
        code = Code(value = option.coding?.code ?: option.id),
        display = option.title.base.takeIf { inBaseLanguage && it.isNotEmpty() }?.let { FhirString(value = it) },
    )

    private fun attachment(file: GroveAnswerValue.Attachments.File): Answer.Value = Answer.Value.Attachment(
        Attachment(
            id = file.id,
            contentType = Code(value = file.contentType ?: OCTET_STREAM),
            `data` = Base64Binary(value = Base64.getEncoder().encodeToString(file.data)),
            size = UnsignedInt(value = file.size),
            hash = Base64Binary(value = Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-1").digest(file.data))),
            title = FhirString(value = file.fileName),
        ),
    )

    private companion object {
        const val OCTET_STREAM = "application/octet-stream"
    }
}
