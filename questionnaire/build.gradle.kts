//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT
//

plugins {
    alias(libs.plugins.grove.library)
    alias(libs.plugins.grove.desugaring)
    alias(libs.plugins.grove.compose)
}

android {
    namespace = "org.grovealliance.questionnaire"
    testFixtures { enable = true }
    testOptions.unitTests.all {
        it.systemProperty(
            "questionnaire.goldens.record",
            providers.gradleProperty("questionnaire.goldens.record").getOrElse("false"),
        )
    }
}

dependencies {
    api(project(":core"))
    implementation(project(":foundation"))
    implementation(project(":fhir-contract"))
    implementation(project(":fhir-path"))
    api(libs.fhir.model.r4)
    implementation(libs.kotlinx.serialization.json)

    implementation(project(":core-coroutines"))
    implementation(project(":core-foundation"))
    implementation(project(":core-logging"))
    implementation(project(":core-viewmodel"))
    api(project(":ui-questionnaire"))

    testFixturesImplementation(platform(libs.compose.bom))
    testFixturesImplementation(libs.compose.runtime)

    testImplementation(project(":testing-concurrency"))
    testImplementation(project(":testing-core"))
    testImplementation(testFixtures(project(":core-foundation")))
}
