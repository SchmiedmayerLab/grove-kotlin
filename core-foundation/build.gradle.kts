//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

plugins {
    alias(libs.plugins.grove.library)
}

android {
    namespace = "org.grovealliance.core.foundation"
    testFixtures { enable = true }
}

dependencies {
    api(project(":core"))

    testFixturesImplementation(project(":foundation"))
    testFixturesImplementation(testFixtures(project(":foundation")))
}
