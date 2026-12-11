//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

package org.grovealliance.questionnaire.internal.fhir

import dev.ohs.fhir.model.r4.Extension
import dev.ohs.fhir.model.r4.Identifier
import dev.ohs.fhir.model.r4.Uri
import org.grovealliance.fhir.contract.BusinessIdentifier
import org.grovealliance.fhir.contract.ExtensionUrl
import dev.ohs.fhir.model.r4.String as FhirString

/**
 * The application and host that write a response. Create it with [create], which refuses empty
 * facts.
 */
@ConsistentCopyVisibility
internal data class FhirWriterContext private constructor(
    val applicationIdentifier: BusinessIdentifier,
    val applicationName: String,
    val applicationVersion: String,
    val applicationBuild: String?,
    val hostModel: String?,
    val hostOperatingSystemName: String?,
    val hostOperatingSystemVersion: String?,
    val hostOperatingSystemBuild: String?,
) {

    /**
     * This context as the Grove writer-context extension.
     */
    fun extension(): Extension {
        val identifier = Extension(
            url = "applicationIdentifier",
            value = Extension.Value.Identifier(
                Identifier(
                    system = Uri(value = applicationIdentifier.system.rawValue),
                    value = FhirString(value = applicationIdentifier.value),
                ),
            ),
        )
        val facts = listOf(
            "applicationName" to applicationName,
            "applicationVersion" to applicationVersion,
            "applicationBuild" to applicationBuild,
            "hostModel" to hostModel,
            "hostOperatingSystemName" to hostOperatingSystemName,
            "hostOperatingSystemVersion" to hostOperatingSystemVersion,
            "hostOperatingSystemBuild" to hostOperatingSystemBuild,
        ).mapNotNull { (url, value) ->
            value?.let { Extension(url = url, value = Extension.Value.String(FhirString(value = it))) }
        }
        return Extension(
            url = ExtensionUrl.Questionnaire.GROVE_QUESTIONNAIRE_WRITER_CONTEXT,
            extension = listOf(identifier) + facts,
        )
    }

    companion object {

        /**
         * The context of these facts, or a failure naming the first empty one.
         */
        @Suppress("detekt:LongParameterList")
        fun create(
            applicationIdentifier: BusinessIdentifier,
            applicationName: String,
            applicationVersion: String,
            applicationBuild: String?,
            hostModel: String?,
            hostOperatingSystemName: String?,
            hostOperatingSystemVersion: String?,
            hostOperatingSystemBuild: String?,
        ): Result<FhirWriterContext> {
            val empty = listOf(
                "applicationName" to applicationName,
                "applicationVersion" to applicationVersion,
                "applicationBuild" to applicationBuild,
                "hostModel" to hostModel,
                "hostOperatingSystemName" to hostOperatingSystemName,
                "hostOperatingSystemVersion" to hostOperatingSystemVersion,
                "hostOperatingSystemBuild" to hostOperatingSystemBuild,
            ).firstOrNull { (_, value) -> value?.isEmpty() == true }
            return empty?.let { (name, _) -> FhirMappingError.failure("Empty writer context fact '$name'") }
                ?: Result.success(
                    FhirWriterContext(
                        applicationIdentifier = applicationIdentifier,
                        applicationName = applicationName,
                        applicationVersion = applicationVersion,
                        applicationBuild = applicationBuild,
                        hostModel = hostModel,
                        hostOperatingSystemName = hostOperatingSystemName,
                        hostOperatingSystemVersion = hostOperatingSystemVersion,
                        hostOperatingSystemBuild = hostOperatingSystemBuild,
                    ),
                )
        }
    }
}
