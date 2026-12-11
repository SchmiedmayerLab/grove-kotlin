//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path.conformance

import org.grovealliance.fhir.path.FhirPathBoolean
import org.grovealliance.fhir.path.FhirPathClock
import org.grovealliance.fhir.path.FhirPathEvaluationContext
import org.grovealliance.fhir.path.FhirPathEvaluationError
import org.grovealliance.fhir.path.FhirPathExpression
import org.grovealliance.fhir.path.FhirPathNode
import org.grovealliance.fhir.path.FhirPathValue
import org.grovealliance.fhir.path.internal.TemporalParser
import java.math.BigDecimal
import java.time.Instant
import java.time.ZoneOffset
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/**
 * Runs cases of the HL7 FHIRPath test suite. A case evaluates on its resource, which is also `%resource` and
 * `%rootResource`, with the suite's terminology constants defined and a fixed clock.
 *
 * The cases built to exhaust time or memory are not run: the engine sets no limits on either.
 *
 * Results compare by value, with the resource's own elements as the JSON model reads them: a FHIR `date`,
 * `code` or `id` element is a string, so it matches an expected date by the date it states and an expected code
 * or id by its text.
 */
class ConformanceRunner {
    private val resources = mutableMapOf<String, FhirPathValue>()
    private var executor = newExecutor()

    /**
     * Why [case] fails, or `null` when it passes.
     */
    fun failure(case: ConformanceCase): String? {
        if (case.name in EXHAUSTING) return "not run: built to exhaust time or memory"
        val result = outcome(case = case) ?: return "timeout"
        return result.fold(
            onSuccess = { values ->
                when {
                    case.invalid -> "expected an error, got ${render(values = values)}"
                    matches(case = case, values = values) -> null
                    else -> "expected ${case.outputs.joinToString(prefix = "[", postfix = "]") { "${it.type} ${it.text}" }}, " +
                        "got ${render(values = values)}"
                }
            },
            onFailure = { error -> if (case.invalid) null else reason(error = error) },
        )
    }

    /**
     * The result of [case], or `null` when it takes longer than the timeout.
     */
    private fun outcome(case: ConformanceCase): Result<List<FhirPathValue>>? = try {
        executor.submit<Result<List<FhirPathValue>>> { evaluate(case = case) }.get(TIMEOUT_SECONDS, TimeUnit.SECONDS)
    } catch (@Suppress("detekt:SwallowedException") timeout: TimeoutException) {
        executor.shutdownNow()
        executor = newExecutor()
        null
    }

    private fun evaluate(case: ConformanceCase): Result<List<FhirPathValue>> = runCatching {
        val resource = case.inputFile?.let { resource(file = it) }
        val root = FhirPathEvaluationContext(
            focus = listOfNotNull(resource),
            constants = constants(resource = resource),
            clock = CLOCK,
        )
        val focus = case.context?.let { FhirPathExpression.parse(source = it).getOrThrow().evaluate(context = root).getOrThrow() }
        val context = focus?.let { root.copy(focus = it) } ?: root
        val expression = FhirPathExpression.parse(source = case.expression).getOrThrow()
        if (case.predicate) {
            val condition = expression.evaluateBoolean(context = context).getOrThrow()
            listOfNotNull(
                condition.takeIf { it != FhirPathBoolean.EMPTY }?.let { FhirPathValue.BooleanValue(value = it == FhirPathBoolean.TRUE) },
            )
        } else {
            expression.evaluate(context = context).getOrThrow()
        }
    }

    private fun constants(resource: FhirPathValue?): Map<String, List<FhirPathValue>> = TERMINOLOGY
        .mapValues { listOf(FhirPathValue.StringValue(value = it.value)) } +
        listOfNotNull(resource).let { mapOf("resource" to it, "rootResource" to it) }

    private fun resource(file: String): FhirPathValue = resources.getOrPut(file) {
        val name = file.replace(".xml", ".json")
        val json = checkNotNull(javaClass.getResourceAsStream("/hl7/input/$name")) { "missing input $name" }
            .use { it.readBytes().decodeToString() }
        FhirPathValue.ObjectValue(node = FhirPathNode.parse(json = json).getOrThrow())
    }

    private fun matches(
        case: ConformanceCase,
        values: List<FhirPathValue>,
    ): Boolean {
        if (values.size != case.outputs.size) return false
        if (case.ordered) return values.zip(case.outputs).all { (value, output) -> matches(value = value, output = output) }
        val remaining = values.toMutableList()
        return case.outputs.all { output ->
            remaining.firstOrNull { matches(value = it, output = output) }?.let { remaining.remove(it) } ?: false
        }
    }

    private fun matches(
        value: FhirPathValue,
        output: ConformanceCase.Output,
    ): Boolean = when (output.type) {
        "boolean" -> value == FhirPathValue.BooleanValue(value = output.text == "true")
        "integer" -> value == output.text.toLongOrNull()?.let { FhirPathValue.IntegerValue(value = it) }
        "decimal" -> value is FhirPathValue.DecimalValue && output.text.toBigDecimalOrNull()?.compareTo(value.value) == 0
        "date", "dateTime", "time" -> TemporalParser().parse(text = output.text).let { it != null && it == value.temporalValue }
        "Quantity" -> quantity(
            value = value,
            text = output.text,
        )
        else -> value is FhirPathValue.StringValue && value.value == output.text
    }

    private fun quantity(
        value: FhirPathValue,
        text: String,
    ): Boolean {
        val match = QUANTITY.matchEntire(text.trim()) ?: return false
        val unit = match.groupValues[2].ifEmpty { match.groupValues[3] }.ifEmpty { "1" }
        val actual = value.quantityValue
        return actual != null && actual.value.compareTo(BigDecimal(match.groupValues[1])) == 0 && actual.unit == unit
    }

    private fun reason(error: Throwable): String = when (error) {
        is FhirPathEvaluationError.UnsupportedFunction -> "unsupported function ${error.name}()"
        is FhirPathEvaluationError -> error.message.orEmpty()
        else -> "crash ${error::class.simpleName}: ${error.message}"
    }.lineSequence().first().take(REASON_LENGTH)

    private fun render(values: List<FhirPathValue>): String = values.joinToString(prefix = "[", postfix = "]") {
        when (it) {
            is FhirPathValue.ObjectValue -> "object"
            else -> it.toString()
        }
    }.lineSequence().first().take(REASON_LENGTH)

    private fun newExecutor(): ExecutorService = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable).apply { isDaemon = true }
    }

    private companion object {
        const val TIMEOUT_SECONDS = 10L
        val EXHAUSTING = setOf(
            "testHackerStringJoin",
            "testHackerQuadraticUnion",
            "testHackerQuadraticSort",
            "testHackerNumberLongString",
            "testHackerStringReplace",
            "testHackerCollectionSelect",
            "testHackerCollectionDescendants",
            "testHackerTraceHuge",
        )
        const val REASON_LENGTH = 160
        val CLOCK = FhirPathClock(
            instant = Instant.parse("2026-01-01T00:00:00Z"),
            zone = ZoneOffset.UTC,
        )
        val QUANTITY = Regex("""(-?[0-9]+(?:\.[0-9]+)?)\s*(?:'([^']*)'|([a-z]+))?""")
        val TERMINOLOGY = mapOf(
            "sct" to "http://snomed.info/sct",
            "loinc" to "http://loinc.org",
            "vs-administrative-gender" to "http://hl7.org/fhir/ValueSet/administrative-gender",
            "ext-patient-birthTime" to "http://hl7.org/fhir/StructureDefinition/patient-birthTime",
        )
    }
}
