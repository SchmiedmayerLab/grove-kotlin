//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

import org.grovealliance.questionnaire.QuestionKind

/**
 * The app-defined [kinds] of question questionnaires may ask, in the order they were registered. Where
 * several claim an item, the first one wins.
 */
internal data class QuestionKinds(val kinds: List<QuestionKind<*, *>> = emptyList())
