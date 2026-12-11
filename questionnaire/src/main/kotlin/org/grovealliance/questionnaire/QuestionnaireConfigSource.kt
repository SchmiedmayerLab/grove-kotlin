//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire

/**
 * Supplies the configuration of the questionnaire a [QuestionnaireScreen] shows. The screen keeps
 * only the id across process death and loads its configuration again afterwards, so the id must
 * keep naming the same questionnaire. It is given to the module through
 * [QuestionnaireConfigurationBuilder.configSource].
 */
interface QuestionnaireConfigSource {

    /**
     * The configuration of the questionnaire named [id].
     */
    suspend fun load(id: String): Result<QuestionnaireConfig>
}
