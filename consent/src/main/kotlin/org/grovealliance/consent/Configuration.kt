//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

package org.grovealliance.consent

import org.grovealliance.consent.internal.ConsentDocumentDataSource
import org.grovealliance.consent.internal.ConsentDocumentDataSourceImpl
import org.grovealliance.consent.internal.ConsentLayoutMapper
import org.grovealliance.consent.internal.ConsentLayoutMapperImpl
import org.grovealliance.consent.internal.ConsentSignatureMetadataSource
import org.grovealliance.consent.internal.ConsentSignatureMetadataSourceImpl
import org.grovealliance.consent.internal.ConsentViewModel
import org.grovealliance.core.ConfigurationBuilder
import org.grovealliance.core.DependencyFactory
import org.grovealliance.core.GroveDsl
import org.grovealliance.core.SuspendDependencyFactory
import org.grovealliance.core.viewmodel.viewModel

/**
 * Registers the consent module within a Grove [ConfigurationBuilder].
 *
 * Example usage:
 * ```kotlin
 * consent {
 *     document { ConsentDocument.Asset("consent.md") }
 *     initialSignatureMetadata {
 *         val user = dependency<UserRepository>().currentUser()
 *         SignatureMetadata(
 *             givenName = user.givenName,
 *             familyName = user.familyName,
 *             strokes = emptyList(),
 *             canvasSize = null,
 *         )
 *     }
 * }
 * ```
 */
fun ConfigurationBuilder.consent(
    builder: ConsentConfigurationBuilder.() -> Unit,
) {
    val configuration = ConsentConfigurationBuilder().apply(builder).build()
    singleton { configuration }
    viewModel {
        ConsentViewModel(
            signatureMetadata = dependency(),
            mapper = dependency(),
            dataSource = dependency(),
        )
    }
    factory<ConsentLayoutMapper> {
        ConsentLayoutMapperImpl(
            dateFormatter = dependency(),
            timeProvider = dependency(),
        )
    }

    factory<ConsentSignatureMetadataSource> {
        ConsentSignatureMetadataSourceImpl(
            graph = this,
            configuration = dependency(),
        )
    }

    factory<ConsentDocumentDataSource> {
        ConsentDocumentDataSourceImpl(
            context = appContext(),
            graph = this,
            configuration = dependency(),
            concurrency = dependency(),
        )
    }
}

/**
 * Configures the consent module before it is registered.
 *
 * At minimum, a [document] must be supplied. Initial signature metadata is optional and
 * pre-populates signature fields.
 */
@GroveDsl
class ConsentConfigurationBuilder {
    private var document: SuspendDependencyFactory<ConsentDocument>? = null
    private var initialSignatureMetadata: DependencyFactory<SignatureMetadata> = { SignatureMetadata.Empty }

    /**
     * The source from which a consent document is loaded.
     *
     * Resolved when the document is first shown, with the dependency graph as receiver, so it may wait
     * on content that is still loading.
     */
    fun document(document: SuspendDependencyFactory<ConsentDocument>) {
        this.document = document
    }

    /**
     * Provides signature metadata to pre-populate signature elements, with the dependency graph as
     * receiver. Resolved each time the consent form is opened.
     */
    fun initialSignatureMetadata(metadata: DependencyFactory<SignatureMetadata>) {
        this.initialSignatureMetadata = metadata
    }

    internal fun build(): ConsentConfiguration {
        return ConsentConfiguration(
            document = requireNotNull(document) { "A consent document must be provided." },
            initialSignatureMetadata = initialSignatureMetadata,
        )
    }
}

internal data class ConsentConfiguration(
    val document: SuspendDependencyFactory<ConsentDocument>,
    val initialSignatureMetadata: DependencyFactory<SignatureMetadata>,
)
