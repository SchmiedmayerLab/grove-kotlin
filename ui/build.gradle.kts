//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

plugins {
    alias(libs.plugins.grove.library)
    alias(libs.plugins.grove.compose)
}

android {
    namespace = "org.grovealliance.ui"
    testFixtures { enable = true }
}

dependencies {

    api(project(":resources"))
    api(project(":ui-theme"))
    api(project(":core-coroutines"))
    api(libs.navigation3.runtime)
    api(libs.navigation3.ui)

    implementation(project(":foundation"))
    androidTestImplementation(project(":testing-ui"))
    testFixturesImplementation(platform(libs.compose.bom))
    testFixturesImplementation(libs.compose.runtime)
    testFixturesImplementation(libs.bundles.ktx.coroutines)
}
