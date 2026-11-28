#!/usr/bin/env bash
# SPDX-License-Identifier: AGPL-3.0-only
# Copyright (C) 2026 madarlevi
#
# Regenerates the Kotlin API client in api-client/ from the KoliKaja contract release
# pinned in api-version.txt. The release asset must match api-contract.sha256.
#
#   scripts/gen-client.sh                        download the release asset, verify, regenerate
#   KOLIKAJA_SPEC=<file> scripts/gen-client.sh   use a local copy (still checksum-verified)
#
# Only api-client/src/main/kotlin and api-client/.openapi-generator/VERSION are generated
# and committed (after the import de-duplication below); the Gradle build of the module is
# written by hand.
# Never edit generated files; change the contract in madarlevi/kolikaja, release it, bump
# api-version.txt and api-contract.sha256, and run this script.
set -euo pipefail
cd "$(dirname "$0")/.."

generator_cli_version="$(sed -n 's/.*"cliVersion": *"\([^"]*\)".*/\1/p' openapitools.json)"
version="$(tr -d '[:space:]' < api-version.txt)"
if ! [[ "$version" =~ ^v[0-9]+\.[0-9]+\.[0-9]+$ ]]; then
  echo "api-version.txt must contain a release tag vX.Y.Z, got '$version'" >&2
  exit 1
fi
asset="openapi-${version}.yaml"
spec="${KOLIKAJA_SPEC:-build/contract/${asset}}"
mkdir -p build/contract
if [ -z "${KOLIKAJA_SPEC:-}" ]; then
  curl -fsSL --retry 3 -o "$spec" \
    "https://github.com/madarlevi/kolikaja/releases/download/${version}/${asset}"
fi

expected="$(awk '{print $1}' api-contract.sha256)"
actual="$(sha256sum "$spec" | awk '{print $1}')"
if [ "$expected" != "$actual" ]; then
  echo "contract checksum mismatch for ${asset}: expected ${expected}, got ${actual}" >&2
  exit 1
fi

tmp="build/generated-client"
rm -rf "$tmp"
npx --yes "@openapitools/openapi-generator-cli@${generator_cli_version}" generate \
  --input-spec "$spec" \
  --generator-name kotlin \
  --library jvm-retrofit2 \
  --output "$tmp" \
  --package-name io.github.madarlevi.kolikaja.api \
  --global-property apiDocs=false,modelDocs=false,apiTests=false,modelTests=false \
  --additional-properties serializationLibrary=kotlinx_serialization,useCoroutines=true,enumPropertyNaming=UPPERCASE,sourceFolder=src/main/kotlin,hideGenerationTimestamp=true \
  > build/generate-client.log 2>&1 || { cat build/generate-client.log >&2; exit 1; }

rm -rf api-client/src/main/kotlin api-client/.openapi-generator
mkdir -p api-client/src/main api-client/.openapi-generator
cp -R "$tmp/src/main/kotlin" api-client/src/main/
cp "$tmp/.openapi-generator/VERSION" api-client/.openapi-generator/VERSION

# Post-processing (docs/DECISIONS.md A-12), deterministic so CI's comparison stays exact:
# 1. The generator repeats identical import lines (one per security scheme in ApiClient.kt);
#    Kotlin 2.4 rejects them as conflicting imports. Exact duplicates of import lines are dropped.
# 2. Free-form JSON objects (`additionalProperties: true`) become Map<String, Any>, which the
#    kotlinx.serialization compiler plugin cannot handle (it crashes); they are typed as
#    kotlinx.serialization.json.JsonObject instead.
find api-client/src/main/kotlin -name '*.kt' -print0 | sort -z | while IFS= read -r -d '' f; do
  awk '!/^import / || !seen[$0]++' "$f" \
    | sed 's/kotlin\.collections\.Map<kotlin\.String, kotlin\.Any>/kotlinx.serialization.json.JsonObject/g' \
    > "$f.post" && mv "$f.post" "$f"
done
echo "regenerated api-client from ${asset} (sha256 ${actual}), generator $(cat api-client/.openapi-generator/VERSION)"
