//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.fhir

/**
 * FHIR content that can't be shown or written, carried in a failed [Result].
 */
internal class FhirMappingError(message: String) : Exception(message) {

    companion object {

        /**
         * A failed result carrying a [FhirMappingError] with [message].
         */
        fun failure(message: String): Result<Nothing> = Result.failure(FhirMappingError(message))
    }
}
