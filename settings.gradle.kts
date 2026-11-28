// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "kolikaja-android"
include(":api-client", ":app")
