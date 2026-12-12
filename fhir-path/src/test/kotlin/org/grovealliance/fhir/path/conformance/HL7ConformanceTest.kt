//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.fhir.path.conformance

import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test
import java.io.File

class HL7ConformanceTest {
    private val suite = ConformanceSuite()
    private val runner = ConformanceRunner()

    @Test
    fun `fails only the known cases of the HL7 suite`() {
        // given
        val cases = suite.load()
        val known = knownFailures()

        // when
        val failures = cases.mapNotNull { case -> runner.failure(case = case)?.let { case.name to it } }

        // then
        report(
            total = cases.size,
            failures = failures,
        )
        if (System.getProperty("hl7.record") == "true") {
            File(KNOWN_FAILURES).writeText(failures.joinToString(separator = "") { (name, reason) -> "$name\t$reason\n" })
            return
        }
        val failed = failures.toMap()
        val unexpected = failed.filterKeys { it !in known }.map { (name, reason) -> "$name: $reason" }
        val fixed = known.filter { it !in failed }
        assertWithMessage("cases failing that are not listed in $KNOWN_FAILURES").that(unexpected).isEmpty()
        assertWithMessage("cases listed in $KNOWN_FAILURES that now pass").that(fixed).isEmpty()
    }

    private fun knownFailures(): Set<String> = File(KNOWN_FAILURES).takeIf { it.exists() }
        ?.readLines()
        ?.filter { it.isNotBlank() }
        ?.map { it.substringBefore(delimiter = '\t') }
        ?.toSet()
        .orEmpty()

    private fun report(
        total: Int,
        failures: List<Pair<String, String>>,
    ) {
        val categories = failures.groupingBy { (_, reason) -> category(reason = reason) }.eachCount()
            .entries
            .sortedByDescending { it.value }
            .joinToString(separator = "") { (category, count) -> "%5d  %s\n".format(count, category) }
        File(REPORT).apply { parentFile.mkdirs() }.writeText(
            "passed ${total - failures.size} of $total\n\n$categories",
        )
    }

    private fun category(reason: String): String = when {
        reason.startsWith("unsupported function") -> reason
        reason.startsWith("expected an error") -> "expected an error"
        reason.startsWith("expected") -> "different result"
        else -> reason.substringBefore(delimiter = ':')
    }

    private companion object {
        const val KNOWN_FAILURES = "src/test/resources/hl7/known-failures.txt"
        const val REPORT = "build/reports/hl7-conformance.txt"
    }
}
