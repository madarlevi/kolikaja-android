// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi
//
// Hand-written build file of the generated client (src/main/kotlin is generated, never edited).

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    jvmToolchain(libs.versions.jvmTarget.get().toInt())
}

dependencies {
    api(libs.retrofit)
    api(libs.okhttp)
    api(libs.kotlinx.serialization.json)
    implementation(libs.retrofit.converter.scalars)
    implementation(libs.retrofit.converter.kotlinx.serialization)
    // Referenced by the generated ApiClient's default client only; the app passes its own
    // OkHttpClient without a logging interceptor, so request bodies and tokens are never logged.
    implementation(libs.okhttp.logging.interceptor)
}
