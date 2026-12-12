//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

plugins {
    alias(libs.plugins.grove.library)
    alias(libs.plugins.grove.serialization)
    alias(libs.plugins.google.devtools.ksp)
}

android {
    namespace = "org.grovealliance.scheduler"
    testFixtures { enable = true }
}

dependencies {
    api(project(":core"))
    api(project(":foundation"))
    implementation(project(":core-coroutines"))
    implementation(project(":core-logging"))
    implementation(project(":core-foundation"))
    implementation(project(":resources"))
    implementation(project(":storage-local"))

    implementation(libs.androidx.core.ktx)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.bundles.ktx.coroutines)
    implementation(libs.kotlinx.serialization.json)

    testFixturesImplementation(libs.bundles.ktx.coroutines)
    testFixturesImplementation(testFixtures(project(":foundation")))
    testFixturesImplementation(testFixtures(project(":core-foundation")))

    testImplementation(libs.bundles.unit.testing)
    testImplementation(testFixtures(project(":core-foundation")))
    androidTestImplementation(libs.bundles.integration.testing)
    androidTestImplementation(libs.androidx.test.rules)
}
