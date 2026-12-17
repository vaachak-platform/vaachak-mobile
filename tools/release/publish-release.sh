#!/usr/bin/env bash
# Build, verify and stage a Vaachak Leisure release on the maintainer's machine.
#
#   bash tools/release/publish-release.sh 3.0.0
#
# Steps: check the source tree, build the signed APK (via build-interactive-release.sh),
# verify signer certificate, package, version and non-debuggable flag, write SHA256SUMS.txt
# into dist/v<version>/, and optionally create a DRAFT GitHub release with the APK, checksum
# and docs/releases/v<version>.md as notes. Publishing the draft stays a manual step.
# Never stores or prints passwords. Never run in CI.
set -euo pipefail
umask 022

die() { echo "ERROR: $*" >&2; exit 1; }
step() { printf '\n==> %s\n' "$*"; }

[[ $# -eq 1 ]] || die "usage: bash tools/release/publish-release.sh <version>   (e.g. 3.0.0)"
version="$1"
[[ "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || die "version must look like 3.0.0"
tag="v$version"
[[ -t 0 ]] || die 'run this in a terminal; the signing step prompts for the keystore password.'

repo_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd -P)"
cd "$repo_root"

APP_ID="org.vaachak.reader.leisure"
notes="docs/releases/$tag.md"
apk_name="LeisureVaachak-$tag-release.apk"
apk_built="leisure/build/outputs/apk/release/$apk_name"
dist="dist/$tag"

# ---------------------------------------------------------------- 1. source checks
step "Checking the source tree"
branch="$(git rev-parse --abbrev-ref HEAD)"
[[ "$branch" == "main" ]] || die "check out main first (on $branch)."
[[ -z "$(git status --porcelain)" ]] || die "working tree has uncommitted changes."
git fetch -q origin main
[[ "$(git rev-parse HEAD)" == "$(git rev-parse origin/main)" ]] || die "local main differs from origin/main; pull first."
if git rev-parse -q --verify "refs/tags/$tag" >/dev/null || git ls-remote --exit-code --tags origin "$tag" >/dev/null 2>&1; then
  die "tag $tag already exists."
fi
toml_name="$(sed -nE 's/^app-versionName = "([^"]+)".*/\1/p' gradle/libs.versions.toml)"
toml_code="$(sed -nE 's/^app-versionCode = "([^"]+)".*/\1/p' gradle/libs.versions.toml)"
[[ "$toml_name" == "$version" ]] || die "gradle/libs.versions.toml has versionName $toml_name, not $version."
[[ -f "$notes" ]] || die "release notes $notes are missing."
expected_cert="$(sed -nE 's/^Current production identity.*SHA-256 `([0-9a-f]{64})`.*/\1/p' docs/RELEASE_SIGNING.md)"
[[ ${#expected_cert} -eq 64 ]] || die "could not read the current certificate fingerprint from docs/RELEASE_SIGNING.md."
commit="$(git rev-parse HEAD)"
echo "Version $version (code $toml_code), commit $commit"
echo "Expected signing certificate SHA-256: $expected_cert"

# ---------------------------------------------------------------- 2. Android tools
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [[ -z "$sdk" && -f local.properties ]]; then
  sdk="$(sed -nE 's/^sdk\.dir=(.*)/\1/p' local.properties)"
fi
[[ -z "$sdk" && -d "$HOME/Library/Android/sdk" ]] && sdk="$HOME/Library/Android/sdk"
[[ -z "$sdk" && -d "$HOME/Android/Sdk" ]] && sdk="$HOME/Android/Sdk"
[[ -n "$sdk" && -d "$sdk/build-tools" ]] || die "Android SDK not found; set ANDROID_HOME."
bt="$(ls -d "$sdk"/build-tools/*/ | sort -V | tail -1)"
apksigner="${bt}apksigner"
aapt="${bt}aapt"
[[ -x "$apksigner" && -x "$aapt" ]] || die "apksigner/aapt not found in $bt"
if command -v sha256sum >/dev/null 2>&1; then sha=(sha256sum); else sha=(shasum -a 256); fi

# ---------------------------------------------------------------- 3. build and sign
step "Building the signed release APK"
rm -f "$apk_built"
bash tools/release/build-interactive-release.sh
[[ -f "$apk_built" ]] || die "expected $apk_built after the build."

# ---------------------------------------------------------------- 4. verify
step "Verifying the APK"
cert_out="$("$apksigner" verify --verbose --print-certs "$apk_built" 2>&1 | tr -d '\r')" \
  || { printf '%s\n' "$cert_out" >&2; die "apksigner could not verify the APK."; }
grep -qiE 'Verified using v2 scheme.*: true' <<<"$cert_out" \
  || { printf '%s\n' "$cert_out" >&2; die "APK is not signed with signature scheme v2."; }
# apksigner labels signers differently across build-tools versions ("Signer #1", "Signer (minSdkVersion=..)"),
# so collect every certificate digest it prints, whatever the label.
digests="$(grep -oiE 'certificate SHA-256 digest: [0-9a-f]{64}' <<<"$cert_out" | awk '{print tolower($NF)}' | sort -u)"
signers="$(grep -c . <<<"$digests" || true)"
if [[ "$signers" -ne 1 ]]; then
  printf '%s\n' "$cert_out" >&2
  die "expected exactly one signing certificate, found $signers (apksigner output above)."
fi
actual_cert="$digests"
[[ "$actual_cert" == "$expected_cert" ]] || die "signer certificate $actual_cert does not match $expected_cert. Wrong keystore?"
echo "Signer certificate matches."

badging="$("$aapt" dump badging "$apk_built")"
pkg_line="$(head -1 <<<"$badging")"
[[ "$pkg_line" == *"name='$APP_ID'"* ]] || die "unexpected package: $pkg_line"
[[ "$pkg_line" == *"versionCode='$toml_code'"* ]] || die "unexpected versionCode: $pkg_line"
[[ "$pkg_line" == *"versionName='$version'"* ]] || die "unexpected versionName: $pkg_line"
! grep -q "application-debuggable" <<<"$badging" || die "APK is debuggable."
echo "Package, version and non-debuggable flag verified."

# ---------------------------------------------------------------- 5. stage
step "Staging $dist"
rm -rf "$dist"
mkdir -p "$dist"
cp "$apk_built" "$dist/$apk_name"
( cd "$dist" && "${sha[@]}" "$apk_name" > SHA256SUMS.txt && "${sha[@]}" -c SHA256SUMS.txt )
apk_sha="$(cut -d' ' -f1 "$dist/SHA256SUMS.txt")"
apk_size="$(wc -c < "$dist/$apk_name" | tr -d ' ')"

cat <<EOF

Release artifact (copy into docs/product/ release record):
  Source commit / $tag tag : $commit
  Application ID           : $APP_ID
  Version                  : $version / code $toml_code
  APK                      : $apk_name ($apk_size bytes)
  APK SHA-256              : $apk_sha
  Certificate SHA-256      : $actual_cert

Before publishing, install $dist/$apk_name on your test devices and run the acceptance checks.
EOF

# ---------------------------------------------------------------- 6. draft release
command -v gh >/dev/null 2>&1 || { echo 'gh CLI not found; create the draft release on github.com.'; exit 0; }
printf '\nCreate a DRAFT GitHub release %s at %s now? [y/N] ' "$tag" "${commit:0:12}"
IFS= read -r answer
if [[ "$answer" =~ ^[Yy]$ ]]; then
  gh release create "$tag" --draft --target "$commit" --title "Vaachak $tag" \
    --notes-file "$notes" "$dist/$apk_name" "$dist/SHA256SUMS.txt"
  cat <<EOF

Draft created. To finish:
  1. Open it on GitHub, review the notes and assets, then Publish.
  2. Check the uploaded asset digest: gh release download $tag -p SHA256SUMS.txt -p '$apk_name' -D /tmp/check-$tag && (cd /tmp/check-$tag && ${sha[*]} -c SHA256SUMS.txt)
  3. Fill in the release record and commit it.
EOF
else
  echo "Skipped. Re-run the gh release create step later, or upload $dist manually."
fi
