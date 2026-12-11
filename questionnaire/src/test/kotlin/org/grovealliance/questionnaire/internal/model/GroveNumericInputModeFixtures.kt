//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

/**
 * Input modes of numeric tasks for tests, one per mode.
 */
internal object GroveNumericInputModeFixtures {

    fun createNumberPad(integer: Boolean = false): GroveTaskKind.Numeric.InputMode.NumberPad =
        GroveTaskKind.Numeric.InputMode.NumberPad(integer = integer)

    fun createSlider(step: Double = 1.0): GroveTaskKind.Numeric.InputMode.Slider = GroveTaskKind.Numeric.InputMode.Slider(step = step)
}
