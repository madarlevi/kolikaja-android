---
name: android-compose-conventions
description: Use when building or changing the Android app (Kotlin, Jetpack Compose, Material 3): architecture layers, ViewModels and state, Keystore token storage, networking with the generated client, localization, photo upload and tests.
---

# Android (Kotlin / Compose) conventions

## Architecture
- Unidirectional data flow: composables receive a `UiState` data class and emit events. ViewModels expose `StateFlow<UiState>` and handle one-shot effects through a `Channel`.
- Repository per feature, the only class that calls the API client. Repositories return `Result`-like sealed types (`Success`, `Error` with a mapped user-facing reason).
- Hilt for dependency injection; modules in `core/di/`.
- Navigation Compose with type-safe routes; deep links defined for menu and meal detail.
- Information architecture and components follow madarlevi/kolikaja `docs/DESIGN.md` (four top-level sections, poster cards, one-tap rating control).

## State and errors
- Map HTTP errors and network failures to domain errors: `Offline`, `Unauthorized`, `Forbidden`, `NotFound`, `Validation`, `Server`. Map the API's `error.code` to string resources; never show `error.message` to users.
- Every screen shows loading, empty, error (with retry) and offline states.

## Token storage
- Access and refresh tokens are encrypted with an AES-GCM key in the Android Keystore. Store ciphertext in DataStore.
- Keys are non-exportable and require the app to be unlocked where practical.
- Tokens never appear in logs, crash reports, or intents.
- Logout calls `POST /auth/logout`, clears the token store and cancels pending requests.

## Networking
- Client generated from the pinned contract release into `api-client/` (`scripts/gen-client.sh`). Do not hand-write endpoints and never edit generated files.
- OkHttp interceptors: auth header injection, one refresh attempt on 401 (mutex-protected so parallel requests refresh once), request ID header, logging interceptor disabled in release builds.
- TLS: default system trust. Certificate pinning is not used (every self-hosted instance has its own certificate).
- Network security config disallows cleartext outside debug.
- The server URL is configurable so the app can connect to any compatible self-hosted instance.

## Localization and UI
- `values/strings.xml` (English) and `values-hu/strings.xml` (Hungarian). No hardcoded text in composables.
- The five rating labels are string resources with the exact text from madarlevi/kolikaja `docs/DECISIONS.md`.
- Material 3 theme with the colour tokens of `docs/DESIGN.md`; dark theme by default.
- Content descriptions for all icons and images. Touch targets 48dp.
- Photo upload with the system photo picker; downscale, strip metadata, compress to JPEG before upload; never request broad storage permission.

## Build and quality
- Gradle Kotlin DSL, version catalog in `gradle/libs.versions.toml`.
- Commands: `./gradlew ktlintCheck detekt testDebugUnitTest assembleDebug`.
- Release: R8 on, `minifyEnabled true`, ProGuard/R8 rules kept minimal and documented.
- Verification happens in GitHub Actions (JDK 17, Android SDK). Until the Gradle project exists the build job is skipped; never claim the app compiles without a green CI run.
