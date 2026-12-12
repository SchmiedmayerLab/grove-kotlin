//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.core

/**
 * Creates a [T] with the [DependenciesGraph] as receiver, so other registered dependencies can be
 * resolved through [DependenciesGraph.dependency].
 */
typealias DependencyFactory<T> = DependenciesGraph.() -> T

/**
 * Creates a [T] with the [DependenciesGraph] as receiver, like [DependencyFactory], and may suspend
 * while doing so.
 */
typealias SuspendDependencyFactory<T> = suspend DependenciesGraph.() -> T
