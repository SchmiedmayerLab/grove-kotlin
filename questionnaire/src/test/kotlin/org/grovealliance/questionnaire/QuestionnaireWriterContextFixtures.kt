//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire

/**
 * Questionnaire writer contexts for tests, with every field defaulted.
 */
object QuestionnaireWriterContextFixtures {
    fun create(
        applicationIdentifierSystem: String = "https://example.org/apps",
        applicationIdentifier: String = "org.example.app",
        applicationName: String = "Example",
        applicationVersion: String = "1.0.0",
        applicationBuild: String? = "100",
        hostModel: String? = "Pixel 9",
        hostOperatingSystemName: String? = "Android",
        hostOperatingSystemVersion: String? = "16",
        hostOperatingSystemBuild: String? = "BP2A.250605.031",
    ): QuestionnaireWriterContext = QuestionnaireWriterContext(
        applicationIdentifierSystem = applicationIdentifierSystem,
        applicationIdentifier = applicationIdentifier,
        applicationName = applicationName,
        applicationVersion = applicationVersion,
        applicationBuild = applicationBuild,
        hostModel = hostModel,
        hostOperatingSystemName = hostOperatingSystemName,
        hostOperatingSystemVersion = hostOperatingSystemVersion,
        hostOperatingSystemBuild = hostOperatingSystemBuild,
    )
}
