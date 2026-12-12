//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.foundation

/**
 * This value as a success, or a failure with the error [error] gives when it is `null`.
 *
 * ```kotlin
 * item.linkId.orFailure { IllegalArgumentException("Item without linkId") }
 * ```
 */
inline fun <T : Any> T?.orFailure(error: () -> Throwable): Result<T> =
    if (this != null) Result.success(this) else Result.failure(error())

/**
 * The result of [transform] on the value of this success, or this failure unchanged.
 *
 * ```kotlin
 * readText(file).andThen { text -> parse(text) }
 * ```
 */
inline fun <T, R> Result<T>.andThen(transform: (T) -> Result<R>): Result<R> =
    fold(onSuccess = transform, onFailure = { Result.failure(it) })

/**
 * The values of [transform] on every element, in order, or the first failure; elements after a
 * failure are not transformed.
 */
inline fun <T, R> Iterable<T>.mapAll(transform: (T) -> Result<R>): Result<List<R>> {
    val values = mutableListOf<R>()
    for (element in this) {
        values += transform(element).getOrElse { return Result.failure(it) }
    }
    return Result.success(values)
}

/**
 * [transform] applied to the values of [first] and [second], or the first of their failures.
 */
inline fun <A, B, R> zip(
    first: Result<A>,
    second: Result<B>,
    transform: (A, B) -> R,
): Result<R> = first.andThen { a -> second.map { b -> transform(a, b) } }

/**
 * [transform] applied to the values of [first], [second] and [third], or the first of their failures.
 */
inline fun <A, B, C, R> zip(
    first: Result<A>,
    second: Result<B>,
    third: Result<C>,
    transform: (A, B, C) -> R,
): Result<R> = first.andThen { a -> zip(second, third) { b, c -> transform(a, b, c) } }

/**
 * [transform] applied to the values of four results, or the first of their failures.
 */
inline fun <A, B, C, D, R> zip(
    first: Result<A>,
    second: Result<B>,
    third: Result<C>,
    fourth: Result<D>,
    transform: (A, B, C, D) -> R,
): Result<R> = first.andThen { a -> zip(second, third, fourth) { b, c, d -> transform(a, b, c, d) } }
