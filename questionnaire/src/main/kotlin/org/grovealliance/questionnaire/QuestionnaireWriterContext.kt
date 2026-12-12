//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire

/**
 * The application and device that write submitted questionnaire responses. Empty texts are
 * refused when submitting.
 *
 * @param applicationIdentifierSystem the absolute URI of the system [applicationIdentifier] is
 *   unique in
 * @param applicationBuild such as the version code
 */
data class QuestionnaireWriterContext(
    val applicationIdentifierSystem: String,
    val applicationIdentifier: String,
    val applicationName: String,
    val applicationVersion: String,
    val applicationBuild: String? = null,
    val hostModel: String? = null,
    val hostOperatingSystemName: String? = null,
    val hostOperatingSystemVersion: String? = null,
    val hostOperatingSystemBuild: String? = null,
)
