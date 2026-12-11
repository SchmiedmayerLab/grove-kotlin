//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.consent.internal

import org.grovealliance.consent.ConsentConfiguration
import org.grovealliance.consent.SignatureMetadata
import org.grovealliance.core.DependenciesGraph

/**
 * Supplies the signature metadata that pre-populates signature elements.
 */
internal interface ConsentSignatureMetadataSource {

    /**
     * The metadata signature elements start with.
     */
    fun initialMetadata(): SignatureMetadata
}

/**
 * Resolves the configured initial signature metadata against the dependency graph.
 */
internal class ConsentSignatureMetadataSourceImpl(
    private val graph: DependenciesGraph,
    private val configuration: ConsentConfiguration,
) : ConsentSignatureMetadataSource {

    override fun initialMetadata(): SignatureMetadata = configuration.initialSignatureMetadata(graph)
}
