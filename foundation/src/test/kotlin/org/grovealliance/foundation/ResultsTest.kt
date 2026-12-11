//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.foundation

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ResultsTest {
    private val error = IllegalStateException("broken")

    @Test
    fun `orFailure wraps a value and fails for null`() {
        // given
        val present: String? = "value"
        val absent: String? = null

        // when
        val success = present.orFailure { error }
        val failure = absent.orFailure { error }

        // then
        assertThat(success.getOrNull()).isEqualTo("value")
        assertThat(failure.exceptionOrNull()).isSameInstanceAs(error)
    }

    @Test
    fun `andThen chains successes and keeps a failure`() {
        // when
        val chained = Result.success(2).andThen { Result.success(it * 3) }
        val failed = Result.failure<Int>(error).andThen { Result.success(it * 3) }

        // then
        assertThat(chained.getOrNull()).isEqualTo(6)
        assertThat(failed.exceptionOrNull()).isSameInstanceAs(error)
    }

    @Test
    fun `mapAll stops at the first failure`() {
        // given
        val transformed = mutableListOf<Int>()

        // when
        val all = listOf(1, 2, 3).mapAll { Result.success(it * 2) }
        val stopped = listOf(1, 2, 3).mapAll { value ->
            transformed += value
            if (value == 2) Result.failure(error) else Result.success(value)
        }

        // then
        assertThat(all.getOrNull()).containsExactly(2, 4, 6).inOrder()
        assertThat(stopped.exceptionOrNull()).isSameInstanceAs(error)
        assertThat(transformed).containsExactly(1, 2).inOrder()
    }

    @Test
    fun `zip combines successes and returns the first failure`() {
        // given
        val other = IllegalArgumentException("other")

        // when
        val combined = zip(Result.success(1), Result.success("a"), Result.success(true)) { number, text, flag -> "$number$text$flag" }
        val failed = zip(Result.success(1), Result.failure<Int>(error), Result.failure<Int>(other), Result.success(4)) { a, b, c, d ->
            a + b + c + d
        }

        // then
        assertThat(combined.getOrNull()).isEqualTo("1atrue")
        assertThat(failed.exceptionOrNull()).isSameInstanceAs(error)
    }
}
