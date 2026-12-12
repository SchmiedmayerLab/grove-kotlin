//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.model

/**
 * Attached files for tests, with every field defaulted: an empty PDF.
 */
internal object GroveAttachmentsFileFixtures {

    fun create(
        id: String = "file",
        fileName: String = "file.pdf",
        contentType: String? = "application/pdf",
        data: ByteArray = ByteArray(0),
    ): GroveAnswerValue.Attachments.File = GroveAnswerValue.Attachments.File(
        id = id,
        fileName = fileName,
        contentType = contentType,
        data = data,
    )
}
