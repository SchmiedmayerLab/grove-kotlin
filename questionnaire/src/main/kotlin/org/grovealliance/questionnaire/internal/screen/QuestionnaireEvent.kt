//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//
package org.grovealliance.questionnaire.internal.screen

/**
 * What the questionnaire screen reports to its host.
 */
internal sealed interface QuestionnaireEvent {

    /**
     * The questionnaire was left without submitting.
     */
    data object Dismissed : QuestionnaireEvent
}
