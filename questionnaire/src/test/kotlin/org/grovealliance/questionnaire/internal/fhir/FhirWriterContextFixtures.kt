//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.fhir

import org.grovealliance.fhir.contract.BusinessIdentifier
import org.grovealliance.fhir.contract.IdentifierSystem

/**
 * Writer contexts for tests, with every fact defaulted: an example app on an Android phone.
 */
internal object FhirWriterContextFixtures {

    @Suppress("detekt:LongParameterList")
    fun create(
        applicationSystem: String = "https://example.org/apps",
        applicationIdentifier: String = "org.example.app",
        applicationName: String = "Example",
        applicationVersion: String = "1.0.0",
        applicationBuild: String? = "100",
        hostModel: String? = "Pixel 9",
        hostOperatingSystemName: String? = "Android",
        hostOperatingSystemVersion: String? = "16",
        hostOperatingSystemBuild: String? = null,
    ): FhirWriterContext = FhirWriterContext.create(
        applicationIdentifier = IdentifierSystem.create(applicationSystem)
            .mapCatching { BusinessIdentifier.create(it, applicationIdentifier).getOrThrow() }
            .getOrThrow(),
        applicationName = applicationName,
        applicationVersion = applicationVersion,
        applicationBuild = applicationBuild,
        hostModel = hostModel,
        hostOperatingSystemName = hostOperatingSystemName,
        hostOperatingSystemVersion = hostOperatingSystemVersion,
        hostOperatingSystemBuild = hostOperatingSystemBuild,
    ).getOrThrow()
}
