//
// This source file is part of the Grove open-source project
//
// SPDX-FileCopyrightText: 2026 Stanford University and the project authors (see CONTRIBUTORS.md)
//
// SPDX-License-Identifier: MIT

import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.jetbrains.kotlin.jvm)
    antlr
}

group = providers.gradleProperty("grove.group").get()
version = providers.gradleProperty("grove.version").get()

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

kotlin {
    jvmToolchain(JavaVersion.VERSION_21.majorVersion.toInt())
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_21)
    }
}

// The antlr plugin puts the whole ANTLR tool on `api`; consumers need only the runtime.
configurations.api {
    setExtendsFrom(extendsFrom.filterNot { it.name == "antlr" })
}

tasks.generateGrammarSource {
    arguments.addAll(
        listOf(
            "-visitor",
            "-no-listener",
            "-package",
            "org.grovealliance.fhir.path.internal.grammar",
        )
    )
}

tasks.compileKotlin {
    dependsOn(tasks.generateGrammarSource)
}

tasks.compileTestKotlin {
    dependsOn(tasks.generateTestGrammarSource)
}

tasks.test {
    systemProperty("hl7.record", providers.gradleProperty("hl7.record").getOrElse("false"))
}

dependencies {
    antlr(libs.antlr)
    api(libs.kotlinx.serialization.json)
    implementation(libs.antlr.runtime)

    testImplementation(libs.junit)
    testImplementation(libs.google.truth)
}
