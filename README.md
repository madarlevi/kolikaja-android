<!-- SPDX-License-Identifier: AGPL-3.0-only -->
<!-- Copyright (C) 2026 madarlevi -->

# KoliKaja for Android

Native Android client (Kotlin, Jetpack Compose, Material 3) of **KoliKaja**, the self-hostable,
open-source food menu and community rating platform for dormitories.

> **Status: MVP for testing (0.1.0).** Connect to a KoliKaja server, register or log in, pick or join a
> dormitory, see today's and this week's menu, rate meals with one tap (1–5) and recommend them. Comments,
> photos, invitations and notifications come later.

## Try it (debug APK)
1. Start a server: follow the quick start in
   [madarlevi/kolikaja](https://github.com/madarlevi/kolikaja#quick-start-docker) (`docker compose up -d --build`),
   then optionally load the demo dormitory with `docker compose exec api /app/admin demo-data --owner-email <you>`.
2. Download the APK: open the latest successful run of the
   [CI workflow](https://github.com/madarlevi/kolikaja-android/actions/workflows/ci.yml) and download the
   `kolikaja-debug-apk` artifact (a ZIP with the APK; you need to be signed in to GitHub).
3. Install it (allow installing from this source when Android asks, or `adb install app-debug.apk`). The debug
   build is installed as "KoliKaja" with the ID `io.github.madarlevi.kolikaja.debug` next to future releases.
4. Enter the server address: `http://10.0.2.2:8080` in the Android emulator, or
   `http://<computer's LAN IP>:8080` on a phone on the same Wi-Fi (start the server with
   `HTTP_BIND=0.0.0.0 docker compose up -d`). Debug builds accept plain `http://` for such test servers;
   release builds will require `https://`.

## F-Droid

The repository is prepared for F-Droid: store texts and icon in `fastlane/metadata/android/`, a draft build
metadata file in `docs/fdroid/`, and the step-by-step submission guide in [docs/FDROID.md](docs/FDROID.md).

## How it fits together
- The API, web app, deployment and the API contract live in
  [madarlevi/kolikaja](https://github.com/madarlevi/kolikaja).
- This app talks to any compatible self-hosted KoliKaja server; the server address is configurable.
- The contract is pinned in [`api-version.txt`](api-version.txt) and verified by
  [`api-contract.sha256`](api-contract.sha256). CI downloads the release asset `openapi-<version>.yaml`,
  regenerates the client in [`api-client/`](api-client/) with `scripts/gen-client.sh` and fails if the
  committed client differs.

## Development
- Requirements: JDK 17, Android SDK (compileSdk 36), Gradle 8.14.3 (pinned in
  `gradle/wrapper/gradle-wrapper.properties`; Android Studio uses it), Node.js for the pinned OpenAPI
  Generator wrapper.
- Regenerate the client: `scripts/gen-client.sh`
- Build and checks: `gradle ktlintCheck detekt testDebugUnitTest assembleDebug` (the wrapper scripts are added
  later, see `docs/DECISIONS.md` A-09).
- GitHub Actions is the verification environment; see [`docs/PROGRESS.md`](docs/PROGRESS.md) for CI run links.

## Security
Please report vulnerabilities privately as described in [SECURITY.md](SECURITY.md).

## License
Copyright (C) 2026 madarlevi.

This program is free software: you can redistribute it and/or modify it under the terms of the
**GNU Affero General Public License, version 3** (`AGPL-3.0-only`), as published by the Free Software
Foundation. It is distributed WITHOUT ANY WARRANTY; see [LICENSE](LICENSE) for details. Commercial use is
permitted under the terms of the license.

The app contains third-party open-source components; see [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md).
Their licence texts are also shown in the app under "About and licences".

The AGPL licenses the code, not the name "KoliKaja". The rules for the name will be published in
`TRADEMARKS.md` of madarlevi/kolikaja; they do not restrict any right the AGPL grants. Forks are welcome
under a different name.
