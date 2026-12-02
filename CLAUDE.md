# kolikaja-android – agent instructions

## Project
Native Android client of KoliKaja, the self-hostable multi-dormitory food menu and community rating
platform. The API, the web app, the contract and the design documents live in madarlevi/kolikaja.
This repository contains only the Android app and its generated API client.

## Source of truth (read in this order at the start of each session)
1. `docs/DECISIONS.md` – Android decisions; project-wide decisions are in madarlevi/kolikaja `docs/DECISIONS.md`
   and override this repository where they conflict.
2. `docs/ARCHITECTURE.md` – Android architecture.
3. `docs/PROGRESS.md` – current state, open items, verification status. Update after every work unit.
4. madarlevi/kolikaja: `docs/ARCHITECTURE.md` (API behaviour, auth, tenant rules), `docs/DESIGN.md` (UI
   direction), `docs/api/openapi.yaml` of the pinned release.

## Stack
Kotlin, Jetpack Compose, Material 3, Kotlin Coroutines + Flow, Retrofit with kotlinx.serialization (generated
client in `api-client/`), Hilt for DI, Navigation Compose, Coil for images, Android Keystore for token storage.
minSdk 26. Gradle Kotlin DSL with a version catalog in `gradle/libs.versions.toml`.

## Layout (feature-first, MVVM with UDF)
```
api-client/                        generated Kotlin client (src/main/kotlin, never edit) + hand-written build file
app/src/main/java/io/github/madarlevi/kolikaja/
  core/network/      Retrofit/OkHttp setup, interceptors, error mapping (wraps api-client)
  core/auth/         token store (Keystore-backed), session manager
  core/di/           Hilt modules
  feature/<name>/    ui/ (composables), vm/ (ViewModel), data/ (repository), model/
app/src/main/res/values/ (English), values-hu/ (Hungarian)
scripts/gen-client.sh  regenerates api-client from the pinned contract release
api-version.txt, api-contract.sha256  pinned contract release and its checksum
```

## Rules
- **Contract:** the API contract comes only from a madarlevi/kolikaja release pinned in `api-version.txt`
  (checksum in `api-contract.sha256`). Use the `api-contract` skill. Never hand-edit `api-client/src`.
- **Tokens:** encrypted with a Keystore-backed AES-GCM key, ciphertext in DataStore. Never in plain
  SharedPreferences, logs, crash reports or intents. Refresh tokens rotate; run at most one refresh at a time.
- **No secrets in the app.** Never embed an API key or any credential; the app is public software.
- Every screen has loading, empty, error and offline states.
- All user-visible text is in `res/values` and `res/values-hu`. Hungarian is the default for the maintainer.
  The five rating labels must match `docs/DECISIONS.md` of madarlevi/kolikaja exactly (UTF-8).
- Material 3 theming with dark theme default and the colour tokens of madarlevi/kolikaja `docs/DESIGN.md`.
- Photo upload uses the Android photo picker (`ActivityResultContracts.PickVisualMedia`); downscale and
  re-encode to JPEG without metadata before upload.
- Network security config: cleartext traffic is disallowed except for local debug builds.
- Release builds: R8 enabled, no debug logging.
- **No telemetry**, analytics or crash-reporting SDKs without explicit user consent.
- Out of scope: push notifications (extension point only), payments, AI features.

## Git workflow
Conventional Commits. Push only to madarlevi/kolikaja-android (GitHub, primary) and to the backup gitlab.com/madarlevi/kolikaja-android, and the latter only through `.github/workflows/mirror.yml` or for the initial copy (A-16). CI secrets: `GITHUB_TOKEN`, `GITLAB_MIRROR_TOKEN` (mirror workflow only) and the release signing key `ANDROID_KEYSTORE_BASE64` + `ANDROID_KEYSTORE_PASSWORD` (release workflow only, A-19); never print them or write the key into the repository. The first commit on the empty default branch
went directly to `main`; every later change goes through a feature branch and a pull request, squash-merged
after CI is green. Never force-push, rewrite published history, delete branches, tags, releases or the
repository, or change repository settings beyond description and topics.

## Commands
- `scripts/gen-client.sh` – regenerate the client (CI fails if the committed client differs).
- `./gradlew ktlintCheck detekt testDebugUnitTest assembleDebug` – once the Gradle project exists (phase 5).
- The local environment has no Android SDK; GitHub Actions (`.github/workflows/ci.yml`) is the verification
  environment. Never claim the app builds without a green CI run whose URL is recorded in `docs/PROGRESS.md`.

## Security gate
At the end of every phase: CI green (including gitleaks and the client check), and the `security-reviewer`
subagent has reviewed the changes. No high or critical finding may stay open; medium and low findings are
fixed or recorded with a reason in `docs/DECISIONS.md`.

## Licensing and legal
- License: GNU AGPL-3.0-only. `LICENSE` is the unmodified FSF text (SHA-256 recorded in `docs/PROGRESS.md`).
- Every source file that supports comments starts with `SPDX-License-Identifier: AGPL-3.0-only` and
  `Copyright (C) <year> madarlevi`. Generated client files are listed in `api-client/README.md` instead.
- About / Legal screen: copyright, AGPL notice, the instance's `source_code_url` from `GET /meta`, and a link
  to `TRADEMARKS.md` of madarlevi/kolikaja. Do not invent contacts or legal entities; use `TODO(operator)`.
- Use the `legal-audit` skill when licensing, headers, dependencies or the About screen change.
