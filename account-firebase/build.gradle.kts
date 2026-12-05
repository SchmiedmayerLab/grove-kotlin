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
    namespace = "org.grovealliance.account.firebase"
    // `FirebaseAuthException` validates its error code through `android.text.TextUtils`, which the
    // unit-test android.jar only stubs out. Without this, constructing one throws "not mocked".
    testOptions.unitTests.isReturnDefaultValues = true
}

dependencies {
    api(project(":account"))
    api(project(":firebase"))
    api(libs.firebase.auth.ktx)
    api(libs.firebase.firestore.ktx)

    implementation(project(":core-coroutines"))
    implementation(project(":resources"))
    implementation(libs.googleid)

    testImplementation(project(":testing-core"))
}
