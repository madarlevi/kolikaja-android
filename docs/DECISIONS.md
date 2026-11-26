# KoliKaja for Android – decision log

Project-wide decisions are in madarlevi/kolikaja `docs/DECISIONS.md` (D-01…D-11, T-01…) and override this
file where they conflict. Android-specific decisions are added here with a date and a reason.

| # | Date | Decision | Reason |
|---|------|----------|--------|
| A-01 | 2026-11-26 | The Android app lives in this repository (moved from `apps/android` of madarlevi/kolikaja). | Maintainer decision D-06 (repository split). |
| A-02 | 2026-11-26 | Contract pinned by release tag (`api-version.txt`) **and** SHA-256 (`api-contract.sha256`). | D-09 pins the version; the checksum also detects a replaced release asset. |
| A-03 | 2026-11-26 | OpenAPI Generator 7.28.0 via the npm wrapper 2.44.0 (`openapitools.json`), generator `kotlin`, library `jvm-retrofit2`, kotlinx.serialization, coroutines, package `io.github.madarlevi.kolikaja.api`; only `src/main/kotlin` and `VERSION` are committed. | Matches the Retrofit + kotlinx.serialization choice (madarlevi/kolikaja T-24); generating into a temporary directory and copying only sources is deterministic (verified locally: identical tree hash on repeated runs). |
| A-04 | 2026-11-26 | minSdk 26; application ID `io.github.madarlevi.kolikaja` – **to be confirmed by the maintainer**. | java.time and Keystore AES-GCM available; no invented domain. |
| A-05 | 2026-11-26 | CI build job is skipped until `settings.gradle.kts` exists; the contract job runs from the first commit. | The workflow stays green before the Gradle project exists while the client check is active. |
