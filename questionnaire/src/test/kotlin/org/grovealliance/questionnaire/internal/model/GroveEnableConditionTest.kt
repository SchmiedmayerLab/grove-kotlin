//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class GroveEnableConditionTest {
    private val answered = GroveEnableConditionFixtures.createHasAnswer(taskId = "a")
    private val other = GroveEnableConditionFixtures.createHasAnswer(taskId = "b")

    @Test
    fun `simplifying drops conditions that always hold from a conjunction`() {
        // when
        val condition = (GroveEnableCondition.Always and answered and GroveEnableCondition.Always).simplified()

        // then
        assertThat(condition).isEqualTo(answered)
    }

    @Test
    fun `a conjunction with a condition that never holds never holds`() {
        // when
        val condition = (answered and GroveEnableCondition.Never).simplified()

        // then
        assertThat(condition).isEqualTo(GroveEnableCondition.Never)
    }

    @Test
    fun `a disjunction with a condition that always holds always holds`() {
        // when
        val condition = (answered or GroveEnableCondition.Always).simplified()

        // then
        assertThat(condition).isEqualTo(GroveEnableCondition.Always)
    }

    @Test
    fun `simplifying removes double negations and negated constants`() {
        // when
        val doubleNegation = (!!answered).simplified()
        val negatedAlways = (!GroveEnableCondition.Always).simplified()

        // then
        assertThat(doubleNegation).isEqualTo(answered)
        assertThat(negatedAlways).isEqualTo(GroveEnableCondition.Never)
    }

    @Test
    fun `simplifying keeps conditions that depend on answers`() {
        // when
        val condition = ((answered and other) or GroveEnableCondition.Never).simplified()

        // then
        assertThat(condition).isEqualTo(GroveEnableConditionFixtures.createAll(conditions = setOf(answered, other)))
    }
}
