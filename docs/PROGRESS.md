# KoliKaja for Android – progress

Status legend: `[ ]` not started · `[~]` in progress · `[x]` done and verified · `[!]` done but NOT verified (reason given)

## Phase 0 – Repository setup (2026-11-26)
- [x] Repository created from `apps/android` of madarlevi/kolikaja (D-06): `CLAUDE.md`, skills
      (`android-compose-conventions`, `api-contract`, `legal-audit`), `security-reviewer` subagent, settings and
      secret-file hook, README, SECURITY.md (contact `TODO(operator)`), `.gitignore`, `.gitattributes`.
- [x] LICENSE: official GNU AGPL-3.0 text downloaded with curl from https://www.gnu.org/licenses/agpl-3.0.txt
      (34 523 bytes, SHA-256 `0d96a4ff68ad6d4b6f1f30f713b18d5184912ba8dd389f86aa7710db079abcb0`, identical in
      all three repositories).
- [x] Agent permissions: `.claude/settings.json` allows no `git push`, `cat` or `find` shortcuts and denies force
      pushes, branch/refspec deletion, remote rewiring and repository/release deletion (madarlevi/kolikaja D-12,
      tightened after the security re-run of 2026-11-28).
- [x] Contract pinned: `api-version.txt` = `v0.1.0`, `api-contract.sha256` =
      `90dc14413a731e0b943d4987c515d3db703b733915d50e4ac08f77c4e2a1f859`.
- [x] Generated Kotlin client in `api-client/` (OpenAPI Generator 7.28.0; 182 source files); generation
      verified deterministic locally.
- [x] CI (`.github/workflows/ci.yml`): contract download + checksum + regeneration diff, gitleaks, actionlint
      verified green (verification log); Android build job (JDK 17, Android SDK, ktlint, detekt, unit tests,
      assembleDebug, APK artifact) skipped until the Gradle project exists.

## Phase 5 – Android application (MVP started 2026-11-28 at the maintainer's request, kolikaja D-13)
Branch `feat/android-mvp`, PR #2. Verified by CI run https://github.com/madarlevi/kolikaja-android/actions/runs/46152970032 (ktlint, detekt, unit tests, debug APK,
unsigned R8 release build; debug APK uploaded as the `kolikaja-debug-apk` artifact, 12 993 417 bytes).
- [x] Gradle project (Kotlin DSL, version catalog, ktlint, detekt), `api-client` module build file (A-07, A-08, A-09)
- [x] Core: network (generated client, bearer interceptor, single-flight refresh authenticator), auth (Keystore
  AES-GCM token store in DataStore), manual DI (A-06, A-10)
- [x] MVP screens: server address (checks `GET /meta`), login/registration, dormitory list/search/join, today and
  week menus with one-tap rating and undo, meal detail (statistics, recommendation, delete rating, allergen
  disclaimer), settings/About (AGPL notice, source links of app and server, operator links), logout
- [x] Localization (Hungarian `values-hu`, English `values`), exact rating labels, dark theme (A-11)
- [x] Unit tests: server URL rules, error envelope parsing, single-flight refresh and logout on refusal, session
  races (logout/login during a refresh, session for another server), failed-refresh back-off, external link
  rules, number formatting and error mapping; MockWebServer test of the real OkHttp stack (6 parallel 401s → one
  refresh; refused refresh logs out; 5xx keeps the session)

### Legal audit (2026-11-28, Android MVP)
`legal-auditor` subagent on commit 501e2ef (it also inspected the CI-built debug APK): 0 critical, 0 high, 3 medium,
3 low; PASS for LICENSE, identifier, copyright, placeholders, claims, rating labels (byte-identical), README, generated
code and third-party trademarks. Fixed (A-14): third-party notices and licence texts in the app and next to the APK,
`THIRD_PARTY_LICENSES.md` (medium); privacy and terms links before registration (medium); About and licences reachable
without a session, licence text viewable, redistribution statement (medium); header on `gradle-wrapper.properties`,
trademark and warranty wording, no exclusion of dependency licence files (low). Open: `TRADEMARKS.md` of
madarlevi/kolikaja does not exist yet (the server's `trademarks_url` is shown when set); release APK contents and the
About screen on a device not checked (no Android SDK locally); maintainer review of the Hungarian legal wording.

### Security review (2026-11-28, Android MVP)
`security-reviewer` subagent on commit c80bb7d: 1 high, 2 medium, 5 low, 7 info. All fixed in this branch
except the items recorded in A-13; not re-reviewed by the subagent, the CI run is the verification.

| Sev | Finding | Resolution |
|-----|---------|------------|
| high | H-1 login could go to the previous server after "Change server"; tokens of server A could be stored for server B; login form kept the previous user's input | The login screen is created per server and reads it at submit time; `startSession` stores tokens only for the server the login went to; screens reset after success; ViewModels outside the navigation graph are keyed by server and user |
| medium | M-1 shared OkHttp dispatcher could deadlock the refresh | Unauthenticated calls (refresh, login, meta, logout) use their own dispatcher; MockWebServer test with 6 parallel 401s |
| medium | M-2 a late refresh result could restore a logged-out session or overwrite a newer one | Results applied only if server and refresh token are unchanged; tests for logout and new login during a refresh |
| low | L-1 logout could be cancelled by leaving the screen | Local session cleared first; server revocation in the application scope |
| low | L-2 server-provided links opened any scheme | Only https (http in debug) with a host; failures ignored; test |
| low | L-3 previous user's dormitory list after a user change | ViewModels keyed by server and user |
| low | L-4 storage failure during refresh could crash the OkHttp thread or lose a token | Disk written before memory; authenticator catches failures |
| low | L-5 redirects could resend passwords or refresh tokens | `followRedirects(false)`, `followSslRedirects(false)` |
| info | I-1 rating outside 1–5 crashed; I-2 corrupt DataStore crashed; I-3 immediate retry with a failed refresh token; I-4 broad R8 keep; I-6 `toString` of the login state; I-7 bearer token to foreign hosts | Fixed (clamp, `ReplaceFileCorruptionHandler`, 10 s back-off, narrowed keep rules, `toString` override, host check) |
| info | I-5 release build not built in CI; no wrapper/verification metadata | `assembleRelease` (unsigned) added to CI; wrapper and verification metadata recorded in A-09/A-13 |
- [~] Features from madarlevi/kolikaja SPEC §8 (MVP above covers authentication, dormitory selection, menus and rating; the rest is open): authentication, dormitory selection, today's menu, weekly menu,
      meal details, ratings, comments, photo upload, profiles, notifications, settings, About / Legal
- [x] Localization (Hungarian default, English), exact rating labels, dark theme (MVP, A-11)
- [~] Tests: unit and MockWebServer tests exist (MVP); ViewModel and UI tests open
- [x] Build verification in CI: https://github.com/madarlevi/kolikaja-android/actions/runs/46152970032
- [x] Security gate: CI green + `security-reviewer` subagent; the high finding and all medium/low findings fixed (A-13)
- [x] Legal: THIRD_PARTY_LICENSES for the APK components, About screen audit (A-14; legal audit 2026-11-28)

## Contract 0.3.0 and version 0.3.0 (2026-11-30)
- [x] Client regenerated from contract v0.3.0 (`api-version.txt`, `api-contract.sha256`); app updated: setup-required
  state on the server screen, `setup_required` registration message, `versionCode = 300` / `versionName = "0.3.0"`
  (A-15), unit tests `ServerMetaTest` and the extended `FormatTest`.
- Verified by CI (not compiled locally, no Android SDK): https://github.com/madarlevi/kolikaja-android/actions/runs/46473558617
  – contract check, gitleaks, actionlint, ktlint, detekt, unit tests (incl. `ServerMetaTest`), assembleDebug, assembleRelease.

- [x] F-Droid preparation (2026-11-30): fastlane metadata (`fastlane/metadata/android/en-US`, `hu-HU`: title,
  short and full description, `changelogs/300.txt`, 512×512 icon rendered from the launcher vector), draft build
  metadata `docs/fdroid/io.github.madarlevi.kolikaja.yml`, guide `docs/FDROID.md` (based on the F-Droid
  documentation read on 2026-11-30). Screenshots not included yet. Submission to fdroiddata is the maintainer's
  step (GitLab account). Released: tag `v0.3.0` on `eceeb16ad7c217fcc760bc028455475dd78f41c7` (2026-11-30, maintainer
  approved); the draft metadata carries that commit.
## GitLab backup mirror and GitLab CI (2026-11-30, A-16)
- [x] `.github/workflows/mirror.yml` pushes each pushed branch and tag to gitlab.com/madarlevi/kolikaja-android with the
  repository secret `GITLAB_MIRROR_TOKEN`; `.gitlab-ci.yml` mirrors the Linux-capable CI jobs (contract, gitleaks, actionlint, Android build).
- Lint: GitLab CI lint API (`projects/madarlevi%2Fkolikaja-android/ci/lint`) answers `valid: true`; actionlint passes on the GitHub workflows.
- **Not verified** until the maintainer verifies the GitLab account (identity verification) and adds `GITLAB_MIRROR_TOKEN`;
  no GitLab pipeline or mirror push has run yet.
- The Android SDK package versions (cmdline-tools 11076708, platforms;android-36, build-tools;36.0.0) are the implied GitHub setup, not run on GitLab yet.

## Internet photos, v0.4.0 (2026-11-30, A-17)
- [x] Contract v0.4.0 pinned (`api-version.txt`, checksum, regenerated `api-client/`).
- [x] Coil 3.4.0 (`coil-compose`, `coil-network-okhttp`; OkHttp 4.12.0 stays the single OkHttp), `core/network/StockImageLoader.kt`, `core/ui/StockPhotos.kt` (guards, `choosePhoto`), `core/ui/MealPhoto.kt` (photo, badge, credit) used by `MealCard` and `MealScreen`.
- [x] Unit tests `StockPhotosTest` (URL guards, colour, cover -> stock -> none). Strings in `values` and `values-hu`. Version 0.4.0 (versionCode 400), fastlane changelog 400 and privacy text, `THIRD_PARTY_LICENSES.md`.
- Not done: user photos (`cover_photo`, need the auth header) are skipped with `TODO(Round 2)`; no UI for the dormitory or instance settings (`stock_photos_enabled`, `stock_photos_available`); no on-device check (no emulator here). Build, lint and tests: see the verification log (CI run URL).

## User photos, v0.5.0 (2026-12-01, A-18)
- [x] Contract v0.5.0 pinned from the draft (`api-version.txt`, `api-contract.sha256`; to be verified against the real release asset), client regenerated.
- [x] Show: user cover on cards and meal screen (badge "Felhasználói fotó"), authenticated Coil loader (`core/network/UserPhotoImageLoader.kt`, `OriginBearerInterceptor.kt`), gallery with author, review chip and votes (`feature/meal/MealPhotos.kt`).
- [x] Upload: photo picker and camera (FileProvider), `core/photo/` (orientation, downscale to 2048 px, JPEG 85, progress body), error messages.
- [x] Report: `core/report/` (target mapping, bottom sheet, flag button) on every photo shown.
- [x] Tests: `ImageGeometryTest`, `OriginBearerInterceptorTest`, `ReportTargetTest`, `UserPhotosTest`; `StockPhotosTest` adapted to the new `PhotoRef.review`.
- [x] Strings in `values` and `values-hu`, fastlane changelog 500 (en-US, hu-HU), store privacy text, `THIRD_PARTY_LICENSES.md` (exifinterface).
- **Not verified:** no Gradle, no Android SDK locally, so ktlint, detekt, lint, unit tests and the build have not run; CI run URL to be recorded here. Not run on a device or emulator (picker, camera, bitmap handling, bottom sheet untested at runtime). The Bitmap code of `ImagePreparer.kt` has no unit test (it needs Android); its geometry is tested in `ImageGeometryTest`.

## Date navigation, comments, photo sources and admin panel, v0.6.0 (2026-12-02, A-20)
- [x] Contract v0.6.0 pinned to the released contract (sha256 `51b5d8af…`; the review fixes changed only descriptions after the draft), client regenerated.
- [x] Menu screen: week strip with arrows, swipe between days, date picker, one day grouped by meal period, per-week cache, selected date in `SavedStateHandle`, empty-day text, pull-to-refresh (`feature/menu/`).
- [x] Hidden meal periods: settings screen per dormitory and the "N étkezés elrejtve" chip (`feature/settings/PreferencesScreen.kt`).
- [x] Comments on the meal screen (`feature/meal/Comments*.kt`).
- [x] Internet photo sources, licence credit, `cover_mode` (`core/ui/StockPhotos.kt`, `MealPhoto.kt`).
- [x] Admin panel (`feature/admin/`) and the photo picker (`feature/meal/CoverPicker*.kt`).
- [x] Tests: `MenuLogicTest` (week maths, grouping, hidden periods), `CommentsLogicTest`, `AdminLogicTest` (source order, role rules), `StockPhotosTest` rewritten for the new sources.
- [x] Strings in `values` and `values-hu`, fastlane changelog 600 and descriptions, version 0.6.0 (versionCode 600).
- [x] CI on PR #10: the first run https://github.com/madarlevi/kolikaja-android/actions/runs/46948926404 compiled, passed the unit tests and built both APKs but FAILED on two detekt `MatchingDeclarationName` and two ktlint wrapping findings (fixed: `PreferencesViewModel.kt`, `AdminNavigation.kt`); run https://github.com/madarlevi/kolikaja-android/actions/runs/46950770224: PASS (contract v0.6.0 checksum and client, gitleaks, actionlint, ktlint, detekt, unit tests, assembleDebug, assembleRelease).
- [x] Release v0.6.0 (tag on d74c6b8), run https://github.com/madarlevi/kolikaja-android/actions/runs/46951788903: signed `kolikaja-v0.6.0.apk` and its `.sha256` on GitHub Releases; apksigner: v2 signer certificate SHA-256 `ca86a9fff267de3552e0c83b8a89d534c619da1c05839ee9e6869c6cdea91f89` (the release keystore); the checksum was checked after download.
- **Not verified:** not run on a device or emulator (no Android SDK here): swipe gesture, date picker, bottom-sheet picker, thumbnails of server-served internet photos, admin screens against the live 0.6 server.

## Unsplash credit and clearer limits, v0.6.1 (2026-12-02)
- [x] Unsplash photos are credited as "Photo by <name> on Unsplash" (Hungarian "Fotó: <név> – Unsplash"), both linked, as
  Unsplash's API guidelines ask (needed for its production rate limit; kolikaja T-76). Other sources keep
  "<author> / <source> · <licence>".
- [x] Photo picker: a 429 from the search names the source whose hourly allowance is used up and suggests another one.
- [x] Version 0.6.1 (versionCode 601), fastlane changelogs 601.
- [x] PR #12, CI run https://github.com/madarlevi/kolikaja-android/actions/runs/46957152100: PASS (ktlint, detekt, unit tests, assembleDebug, assembleRelease). Release v0.6.1, run https://github.com/madarlevi/kolikaja-android/actions/runs/46958801142: signed `kolikaja-v0.6.1.apk`, v2 signer certificate SHA-256 `ca86a9ff…1f89` (the release keystore).
- **Not verified:** not run on a device.

## Open items for the maintainer
1. Confirm the application ID `io.github.madarlevi.kolikaja` before the first store release (A-04).
2. Security contact for SECURITY.md (`TODO(operator)`).
3. `jq` is needed for `.claude/hooks/block-secret-files.sh`; without it the hook does nothing.

## Verification log
| Date | Step | Result |
|------|------|--------|
| 2026-11-26 | Client generation (local, Windows, OpenAPI Generator 7.28.0) | PASS: 182 Kotlin files + VERSION; repeated run gives an identical tree hash; no CR line endings; no timestamps. |
| 2026-11-26 | Android build | NOT VERIFIED: no Gradle project yet (phase 5); local environment has no Android SDK. |
| 2026-11-28 | First CI run (initial push to `main`): https://github.com/madarlevi/kolikaja-android/actions/runs/46130330759 | Contract job PASS: downloaded `openapi-v0.1.0.yaml` from the madarlevi/kolikaja release, checksum matches, the client regenerated on Linux is identical to the committed `api-client/` (generated on Windows), so generation is deterministic across platforms; actionlint PASS; Android build job skipped (no Gradle project yet). gitleaks could not run: on the first push to an empty repository gitleaks-action scans `<first commit>^..<head>` and the root commit has no parent (git error; "no leaks found in partial scan"). |
| 2026-11-28 | Full CI run (`workflow_dispatch`, whole history): https://github.com/madarlevi/kolikaja-android/actions/runs/46130434700 | PASS: gitleaks over the whole history, contract and client check, actionlint; Android build job skipped (no Gradle project yet). Later pushes have a valid range, so the first-push problem does not recur. |
| 2026-11-28 | Android MVP, PR #2, CI runs 46150914500, 46151304259, 46152008865, 46152429433 | FAIL while bringing the build up: ktlint import layout and argument wrapping, detekt file names, generated client (duplicate imports, serialization plugin crash on `Map<String, Any>`; A-12), test call sites. Fixed one by one. |
| 2026-11-28 | Android MVP, PR #2, CI run https://github.com/madarlevi/kolikaja-android/actions/runs/46152970032 | PASS: contract check, gitleaks, actionlint, ktlint, detekt, unit tests, `assembleDebug`, `assembleRelease` (R8); `kolikaja-debug-apk` artifact uploaded. Not run on a device or emulator by the agent (no Android SDK locally). |
| 2026-11-30 | v0.3.0 + F-Droid preparation, PR #3, CI run https://github.com/madarlevi/kolikaja-android/actions/runs/46473558617 | PASS: contract v0.3.0 checksum + client regeneration diff, gitleaks, actionlint, ktlint, detekt, unit tests, assembleDebug, assembleRelease. On-device check against a fresh server: not done (no emulator here). |
| 2026-11-30 | Internet photos 0.4.0, PR #6, CI run https://github.com/madarlevi/kolikaja-android/actions/runs/46526897641 | PASS: contract check, gitleaks, actionlint, ktlint, detekt, unit tests, assembleDebug, assembleRelease (Coil 3.4.0). First attempt (run 46526222682, Coil 3.6.3) FAILED: needs compileSdk 37 and Compose 1.12 (AGP 9.1+), and detekt MagicNumber. Not run on a device or emulator. |
| 2026-12-02 | Round 3, PR #10, CI run https://github.com/madarlevi/kolikaja-android/actions/runs/46950770224; release v0.6.0 https://github.com/madarlevi/kolikaja-android/actions/runs/46951788903 | PASS: contract v0.6.0, gitleaks, actionlint, ktlint, detekt, unit tests, assembleDebug, assembleRelease; signed APK on Releases (v2 signature, release certificate). The first run (46948926404) failed on detekt/ktlint style only. Not run on a device or emulator. |
| 2026-12-02 | 0.6.1, PR #12, CI run https://github.com/madarlevi/kolikaja-android/actions/runs/46957152100; release https://github.com/madarlevi/kolikaja-android/actions/runs/46958801142 | PASS: ktlint, detekt, unit tests, assembleDebug, assembleRelease; signed APK on Releases (release certificate). Not run on a device. |
| 2026-12-22 | AGP 9 / Gradle 9 upgrade (A-21), PR #21, CI run https://github.com/madarlevi/kolikaja-android/actions/runs/51015596318 (first commit, BOM 2025.10.00) and https://github.com/madarlevi/kolikaja-android/actions/runs/51017035300 (BOM 2026.09.00, docs) | PASS, both runs: contract and generated client, ktlint, detekt, unit tests, debug APK, unsigned R8 release build, gitleaks, actionlint. Locally (Gradle 9.9.3, no Android SDK): ktlintCheck and detekt pass with BOM 2026.09.00, dependency tree resolved for THIRD_PARTY_LICENSES.md. |
