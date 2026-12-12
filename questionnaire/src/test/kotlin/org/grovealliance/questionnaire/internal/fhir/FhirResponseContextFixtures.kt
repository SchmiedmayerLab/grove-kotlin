//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.fhir

import dev.ohs.fhir.model.r4.Reference
import java.util.UUID

/**
 * Response contexts for tests, with every field defaulted: a fixed id and no references.
 */
internal object FhirResponseContextFixtures {

    fun create(
        id: UUID = UUID.fromString("0D3F2C1A-0000-4000-8000-000000000001"),
        subject: Reference? = null,
        author: Reference? = null,
        source: Reference? = null,
        writerContext: FhirWriterContext? = null,
    ): FhirResponseContext = FhirResponseContext(
        id = id,
        subject = subject,
        author = author,
        source = source,
        writerContext = writerContext,
    )
}
