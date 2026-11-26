---
name: api-contract
description: Use when the app needs a new or changed API operation, when bumping api-version.txt, or when the generated client in api-client/ changes. Covers the pinned contract release, checksum, client regeneration and the CI diff check.
---

# API contract (consumer side)

The contract is owned by madarlevi/kolikaja (`docs/api/openapi.yaml`, OpenAPI 3.1). This repository only
consumes released versions (decision D-09 of madarlevi/kolikaja).

## Files
- `api-version.txt` – the pinned release tag, for example `v0.1.0`.
- `api-contract.sha256` – SHA-256 of the release asset `openapi-<version>.yaml`.
- `openapitools.json` – pinned OpenAPI Generator (`generator-cli.version`) and npm wrapper (`cliVersion`).
- `scripts/gen-client.sh` – downloads the asset, verifies the checksum, regenerates `api-client/`.
- `api-client/src/main/kotlin/**`, `api-client/.openapi-generator/VERSION` – generated; never edit.

## CI
`.github/workflows/ci.yml` (job `contract`) runs `scripts/gen-client.sh` and fails if the result differs from
the committed client, or if the checksum does not match.

## Need an API change?
1. Change the contract in madarlevi/kolikaja first (spec → authorization matrix → server), via a pull request.
2. Release it there (tag `vX.Y.Z`; the release attaches `openapi-vX.Y.Z.yaml` and its `.sha256`).
3. Here: update `api-version.txt`, write the published checksum into `api-contract.sha256`, run
   `scripts/gen-client.sh`, fix compile errors, and commit the regenerated client with the bump in one PR.

## Conventions the app relies on
- Errors use one envelope `{ "error": { "code", "message", "details", "request_id" } }`. Map `code` to string
  resources; show `request_id` in error views; never show `message` to users.
- Ratings are integers 1–5; the app shows the exact Hungarian labels from string resources.
- Lists use cursor pagination (`next_cursor`, `cursor`, `limit` ≤ 100).
- Native auth: `/auth/native/login` and `/auth/native/refresh`; bearer access token; the refresh token goes in
  the request body only. Using a refresh token twice revokes the session.
- Dates are RFC 3339 UTC; menu dates are `YYYY-MM-DD` in the dormitory's time zone.
