# KoliKaja for Android – architecture

Moved from `docs/ARCHITECTURE.md` §14 and `apps/android/` of madarlevi/kolikaja on 2026-11-26 (repository
split, D-06 of madarlevi/kolikaja). The API, authentication, tenant rules and UI direction are defined there:
`docs/ARCHITECTURE.md` (§4 authentication and sessions, §5 authorization, §8 photo pipeline, §16 licensing
notes) and `docs/DESIGN.md`.

## 1. Stack
Kotlin, Jetpack Compose, Material 3, Hilt, Navigation Compose, Retrofit + OkHttp + kotlinx.serialization,
Coil, DataStore + Android Keystore (AES-GCM) for tokens, system photo picker. minSdk 26. Strings in `values/`
(English) and `values-hu/` (Hungarian, default for the maintainer).

## 2. Modules
- `api-client/` – Kotlin client generated from the pinned contract release (OpenAPI Generator 7.28.0,
  `kotlin` / `jvm-retrofit2` / kotlinx.serialization, package `io.github.madarlevi.kolikaja.api`). Only
  `src/main/kotlin` and `.openapi-generator/VERSION` are generated; the module's Gradle file is hand-written
  in phase 5.
- `app/` – the application (phase 5): `core/network`, `core/auth`, `core/di`, `feature/<name>`.

## 3. Contract pinning
`api-version.txt` holds the release tag (`v0.1.0`), `api-contract.sha256` the SHA-256 of the release asset
`openapi-v0.1.0.yaml`. `scripts/gen-client.sh` downloads the asset from the madarlevi/kolikaja release,
verifies the checksum and regenerates the client. CI runs it and fails on any difference.

## 4. Authentication
Native flow of the contract: `POST /auth/native/login` returns an access token (JWT, 10 minutes) and a
single-use refresh token; `POST /auth/native/refresh` rotates them. Presenting a used refresh token revokes the
whole session, so the app runs at most one refresh at a time (a `Mutex` in the OkHttp authenticator). Tokens
are encrypted with a non-exportable Keystore AES-GCM key and stored as ciphertext in DataStore. Logout calls
`POST /auth/logout` and wipes the store. No certificate pinning (self-hosted instances have their own
certificates); cleartext only in debug builds.

## 5. Photos
System photo picker; the image is downscaled, re-encoded to JPEG without metadata and uploaded with the
presigned POST policy returned by the API (multipart form to `upload.url`), then completed through the API.

## 6. UI
Four top-level sections (Ma, Hét, Értesítések, Profil), meal poster cards, one-tap 1–5 rating control with
the exact Hungarian labels, community average and count on every meal, dark theme by default — as specified
in madarlevi/kolikaja `docs/DESIGN.md`, implemented with Material 3 components and the shared colour tokens.

## 7. Application ID
`io.github.madarlevi.kolikaja` (derived from the GitHub account so no domain is invented). It becomes
permanent with the first store release; **the maintainer must confirm it** (open item in `docs/PROGRESS.md`).
