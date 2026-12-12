//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire

/**
 * A [QuestionnaireConfigSource] answering every id with the result set by [setResult], and
 * recording the ids it was asked for.
 */
class FakeQuestionnaireConfigSource : QuestionnaireConfigSource {
    private var result: Result<QuestionnaireConfig> = Result.failure(IllegalStateException("No configuration set."))
    private val loadedIds = mutableListOf<String>()

    /**
     * The ids asked for, in order.
     */
    val requestedIds: List<String> get() = loadedIds.toList()

    /**
     * Answers every following load with [result].
     */
    fun setResult(result: Result<QuestionnaireConfig>) {
        this.result = result
    }

    override suspend fun load(id: String): Result<QuestionnaireConfig> {
        loadedIds += id
        return result
    }
}
