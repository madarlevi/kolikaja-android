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
Branch `feat/android-mvp`. Nothing below is verified until the CI run URL is recorded.
- [!] Gradle project (Kotlin DSL, version catalog, ktlint, detekt), `api-client` module build file (A-07, A-08, A-09)
- [!] Core: network (generated client, bearer interceptor, single-flight refresh authenticator), auth (Keystore
  AES-GCM token store in DataStore), manual DI (A-06, A-10)
- [!] MVP screens: server address (checks `GET /meta`), login/registration, dormitory list/search/join, today and
  week menus with one-tap rating and undo, meal detail (statistics, recommendation, delete rating, allergen
  disclaimer), settings/About (AGPL notice, source links of app and server, operator links), logout
- [!] Localization (Hungarian `values-hu`, English `values`), exact rating labels, dark theme (A-11)
- [!] Unit tests: server URL rules, error envelope parsing, single-flight refresh and logout on refusal, number
  formatting and error mapping
- [ ] Features from madarlevi/kolikaja SPEC §8: authentication, dormitory selection, today's menu, weekly menu,
      meal details, ratings, comments, photo upload, profiles, notifications, settings, About / Legal
- [ ] Localization (Hungarian default, English), exact rating labels, dark theme
- [ ] Tests (unit, ViewModel, UI)
- [ ] Build verification in CI (run URL)
- [ ] Security gate: CI green + `security-reviewer` subagent, no open high/critical findings
- [ ] Legal: THIRD_PARTY_LICENSES for Gradle dependencies, About screen audit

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
