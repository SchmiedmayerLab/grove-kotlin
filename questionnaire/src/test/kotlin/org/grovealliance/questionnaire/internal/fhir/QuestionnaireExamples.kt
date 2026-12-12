//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.fhir

import dev.ohs.fhir.model.r4.Questionnaire
import kotlinx.serialization.json.Json
import java.io.File

/**
 * The example questionnaires in the test resources.
 */
internal object QuestionnaireExamples {

    /**
     * The example questionnaire files in test resources, without `.json`, such as `showcase+en-US`.
     */
    val exampleFiles: List<String> = requireNotNull(javaClass.getResource("/questionnaires")) { "No questionnaire fixtures" }
        .let { File(it.toURI()).list().orEmpty() }
        .filter { it.endsWith(".json") }
        .map { it.removeSuffix(".json") }
        .sorted()

    /**
     * The example questionnaire in the file [name], without `.json`.
     */
    fun example(name: String): Questionnaire = Json.decodeFromString(
        Questionnaire.serializer(),
        requireNotNull(javaClass.getResourceAsStream("/questionnaires/$name.json")) { "No fixture $name" }.reader().readText(),
    )
}
