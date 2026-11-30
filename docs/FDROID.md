<!-- SPDX-License-Identifier: AGPL-3.0-only -->
<!-- Copyright (C) 2026 madarlevi -->

# Publishing KoliKaja on F-Droid

Step-by-step guide for the maintainer, based on the F-Droid documentation read on 2026-11-30:
[Inclusion Policy](https://f-droid.org/docs/Inclusion_Policy/),
[Quick Start Guide](https://f-droid.org/docs/Submitting_to_F-Droid_Quick_Start_Guide/),
[Build Metadata Reference](https://f-droid.org/docs/Build_Metadata_Reference/),
[Descriptions, Graphics and Screenshots](https://f-droid.org/docs/All_About_Descriptions_Graphics_and_Screenshots/),
[Anti-Features](https://f-droid.org/docs/Anti-Features/),
[Reproducible Builds](https://f-droid.org/docs/Reproducible_Builds/).
This is a checklist, not legal advice; F-Droid's reviewers decide about inclusion.

## What is already prepared in this repository

| Requirement | State |
|---|---|
| FLOSS licence file | `LICENSE` (AGPL-3.0-only, SPDX identifier accepted by F-Droid) |
| Only FLOSS dependencies, no Google Play Services / Firebase / trackers | AndroidX, Kotlin, kotlinx, Retrofit, OkHttp from Maven Central / Google Maven (see `THIRD_PARTY_LICENSES.md`) |
| No prebuilt binaries or code generation at build time | The API client in `api-client/` is generated and committed; the build does not download tools |
| Unique application ID from a domain you control | `io.github.madarlevi.kolikaja` (`madarlevi.github.io`) |
| Plain `versionCode` / `versionName` in the `android` block | `versionCode = 300`, `versionName = "0.3.0"` in `app/build.gradle.kts` (scheme: major×10000 + minor×100 + patch) |
| Store texts in the fastlane layout | `fastlane/metadata/android/en-US/` and `hu-HU/`: `title.txt`, `short_description.txt`, `full_description.txt`, `changelogs/300.txt`, `images/icon.png` (512×512) |
| Build metadata draft | [`docs/fdroid/io.github.madarlevi.kolikaja.yml`](fdroid/io.github.madarlevi.kolikaja.yml) |

**Anti-features: none expected.** The app shows no ads, has no trackers and sends nothing anywhere except to
the server address the user enters. *NonFreeNet* and *TetheredNet* do not apply: the server is free software
(AGPL-3.0-only) that anyone can self-host, and the address is a normal setting in the app.

**Things to know before you submit**
- F-Droid's policy says apps should normally have been **actively developed for at least 3 months**. This
  repository started on 2026-11-26, so reviewers may ask you to wait or may accept it because the app is
  functional; answer honestly if they ask.
- **Release builds connect only over HTTPS** (cleartext is allowed only in debug builds). F-Droid users need a
  server behind HTTPS; the store description says so.
- **Screenshots are not included yet** (optional, but they help). Add them later as
  `fastlane/metadata/android/en-US/images/phoneScreenshots/1.png`, `2.png`, … taken on a real phone or emulator.
- **Signing:** by default F-Droid builds the app itself and signs it with its own key. That is the simplest
  path. Developer-signed reproducible builds are optional and can only be introduced before users install the
  F-Droid-signed version (Android refuses updates with a different key). The debug APK from CI has a different
  application ID (`.debug`), so it installs next to the F-Droid version.

## Step 1 – Release v0.3.0 in this repository

**Done on 2026-11-30:** PR #3 merged and `v0.3.0` tagged on `eceeb16ad7c217fcc760bc028455475dd78f41c7`. The steps
below are kept for reference.
1. Merge the pull request that prepared v0.3.0 after its CI run is green.
2. Tag the merge commit on `main` (the tag name must be `v` + `versionName`, F-Droid detects updates by tags):
   ```sh
   git switch main && git pull
   git tag -a v0.3.0 -m "KoliKaja Android 0.3.0"
   git push origin v0.3.0
   git rev-parse v0.3.0^{commit}     # full commit hash, needed in step 4
   ```

## Step 2 – GitLab account and fork
1. Create or log in to an account on https://gitlab.com.
2. Open https://gitlab.com/fdroid/fdroiddata and click **Fork** (into your own namespace).

## Step 3 – Clone your fork and create a branch
```sh
git clone https://gitlab.com/<your-gitlab-user>/fdroiddata.git
cd fdroiddata
git switch -c io.github.madarlevi.kolikaja
```

## Step 4 – Add the metadata file
1. Copy [`docs/fdroid/io.github.madarlevi.kolikaja.yml`](fdroid/io.github.madarlevi.kolikaja.yml) to
   `metadata/io.github.madarlevi.kolikaja.yml` in the fdroiddata clone and delete its comment header.
2. The commit hash is already filled in for v0.3.0 (`eceeb16ad7c217fcc760bc028455475dd78f41c7`); for later
   releases F-Droid's update bot adds new builds from the tags itself.
3. Check the category against `config/categories.yml` in fdroiddata (the draft uses `Internet`).

## Step 5 – Check it locally (optional but recommended)
The F-Droid tools run best in their build container (see the Quick Start Guide and
[Build Server Setup](https://f-droid.org/docs/Build_Server_Setup/)). In the fdroiddata clone:
```sh
fdroid readmeta
fdroid rewritemeta io.github.madarlevi.kolikaja     # formats the file the way F-Droid expects
fdroid lint io.github.madarlevi.kolikaja
fdroid checkupdates --allow-dirty io.github.madarlevi.kolikaja
fdroid build io.github.madarlevi.kolikaja           # builds the APK from source like the build server
```
If you skip this, the merge request pipeline in the next step runs the same checks for you.

## Step 6 – Commit, push and open the merge request
```sh
git add metadata/io.github.madarlevi.kolikaja.yml
git commit -m "New App: io.github.madarlevi.kolikaja"
git push -u origin io.github.madarlevi.kolikaja
```
Open the link GitLab prints (or go to your fork → **Merge requests → New**) and create a merge request from
your branch into `fdroid/fdroiddata` `master`. Fill in the template; say that you are the author. The pipeline
(lint, build) starts automatically; fix what it reports by pushing to the same branch.

(Alternative: open a "Request For Packaging" issue at https://gitlab.com/fdroid/rfp/issues and let a packager
write the metadata. The merge request route is faster because the metadata is already done.)

## Step 7 – Review and publication
- Reviewers check the licence, dependencies, binaries, anti-features and the build; answer their questions in
  the merge request.
- After the merge, the app usually appears in the F-Droid client within about **24–48 hours** (build cycle and
  signing). Build results show on the app page and in the F-Droid Monitor.

## Every later release
1. Bump `versionCode` (major×10000 + minor×100 + patch) and `versionName` in `app/build.gradle.kts`.
2. Add `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` (and `hu-HU`), at most 500 characters.
3. Merge, then tag `vX.Y.Z` on `main` and push the tag.
4. F-Droid's daily update check sees the new tag (`UpdateCheckMode: Tags`, `AutoUpdateMode: Version`), adds the
   build to the metadata and publishes it; nothing to submit by hand.
