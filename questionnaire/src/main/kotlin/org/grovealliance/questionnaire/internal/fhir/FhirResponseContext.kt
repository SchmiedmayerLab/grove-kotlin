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
 * Who and what a submitted response is about.
 *
 * @param id the value of the response's business identifier
 * @param writerContext the application and device that wrote the response, when known
 */
internal data class FhirResponseContext(
    val id: UUID,
    val subject: Reference?,
    val author: Reference?,
    val source: Reference?,
    val writerContext: FhirWriterContext?,
)
