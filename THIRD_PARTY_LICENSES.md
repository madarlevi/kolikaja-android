<!-- SPDX-License-Identifier: AGPL-3.0-only -->
<!-- Copyright (C) 2026 madarlevi -->

# Third-party licences

KoliKaja for Android is licensed under the GNU Affero General Public License v3.0 only
([LICENSE](LICENSE)). The APK contains the third-party components below. Their licence texts ship
inside the app (`app/src/main/assets/licenses/`, shown under "About and licences") and are uploaded
next to the debug APK in CI. Compiled from the dependency metadata and the CI-built APK on
2026-11-28 (legal audit), Coil rows added 2026-11-30 from its Gradle module metadata, versions updated 2026-12-22 from `gradle :app:dependencies --configuration releaseRuntimeClasspath` (A-21); update it whenever `gradle/libs.versions.toml` changes. This is a list of
notices, not legal advice.

## Apache License 2.0 (`Apache-2.0.txt`)

| Component | Version |
|---|---|
| AndroidX activity, activity-compose | 1.11.0 |
| AndroidX annotation / annotation-experimental | 1.10.0 / 1.4.1 |
| AndroidX arch-core, autofill, collection | 2.2.0, 1.0.0, 1.6.0 |
| AndroidX Compose runtime, runtime-retain, ui, foundation, animation, material-ripple | 1.12.1 (BOM 2026.09.00) |
| AndroidX Compose material3 | 1.4.0 |
| AndroidX concurrent-futures, core, core-ktx, core-viewtree | 1.1.0, 1.17.0, 1.17.0, 1.0.0 |
| AndroidX customview-poolingcontainer, emoji2, graphics-path, interpolator | 1.0.0, 1.4.0, 1.0.1, 1.0.0 |
| AndroidX datastore, datastore-preferences | 1.3.0 |
| AndroidX lifecycle | 2.9.4 |
| AndroidX navigation | 2.9.5 |
| AndroidX profileinstaller, savedstate, savedstate-compose, startup-runtime, tracing, versionedparcelable | 1.4.1, 1.4.0, 1.4.0, 1.2.0, 2.0.1, 1.1.1 |
| AndroidX window, window-core (via Compose) | 1.5.0 |
| Kotlin standard library | 2.4.21 |
| kotlinx.coroutines | 1.11.0 |
| kotlinx.serialization | 1.13.0 |
| Retrofit, converter-scalars, converter-kotlinx-serialization | 3.0.0 |
| OkHttp (okhttp, okhttp-android), logging-interceptor | 5.5.1 |
| Okio | 3.18.1 |
| Coil (coil-compose, coil-compose-core, coil, coil-core, coil-network-core, coil-network-okhttp) | 3.6.3 |
| JetBrains Compose Multiplatform (org.jetbrains.compose animation, animation-core, foundation, foundation-layout, runtime, runtime-saveable, ui, ui-geometry, ui-graphics, ui-text, ui-unit, ui-util; via Coil, Android artifacts) | 1.12.0 |
| JetBrains AndroidX lifecycle, savedstate (org.jetbrains.androidx; via Coil) | 2.9.6, 1.3.6 |
| Accompanist drawablepainter (via Coil) | 0.37.3 |
| AndroidX appcompat-resources (via Coil) | 1.7.1 |
| AndroidX exifinterface (direct since 0.5.0, EXIF orientation of upload photos; also required by Coil) | 1.4.2 |
| Guava listenablefuture | 1.0 |
| JSpecify | 1.0.0 |
| JetBrains annotations | 23.0.0 |

## BSD 3-Clause License (`protobuf-BSD-3-Clause.txt`)

| Component | Version |
|---|---|
| Protocol Buffers (relocated in `androidx.datastore:datastore-preferences-external-protobuf`) | 1.3.0 |

## Mozilla Public License 2.0

| Component | Notes |
|---|---|
| Public Suffix List data in OkHttp (`okhttp3/internal/publicsuffix`) | Source form: https://publicsuffix.org/list/public_suffix_list.dat |

## Build and test only (not in the APK)

Android Gradle Plugin, Kotlin Gradle plugins, ktlint-gradle, detekt (Apache-2.0); JUnit 4 (EPL-1.0);
MockWebServer, kotlinx-coroutines-test (Apache-2.0).
