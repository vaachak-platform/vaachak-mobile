# Local production signing and manual GitHub Releases

Current production identity (v2.0.0 and later): package `org.vaachak.reader.leisure`, registered RSA 3072-bit signing certificate SHA-256 `9b2047390e5aa77537b8e8875cdfd3c2c72d0a0715e172a7f77457fc4300f292`. Version 2.0.0 / code 3 was published from `97d604c6ff7cfc56936993af7130a297d89df1b9`. See [release record](product/D91_RELEASE_V2_0_0.md).

The signing identity was adopted for v2.0.0; old installations with different certificates cannot update in place. For future releases retain this registered key and package ID. Do not compare future builds against the obsolete pre-v2.0.0 certificate.

## Local build

The repository already has the interactive wrapper. From a clean, reviewed release source revision with the intended version and green CI:

```bash
bash tools/release/build-interactive-release.sh
```

Enter the existing registered keystore path (JKS or PKCS#12), its alias and passwords in the hidden prompts. Do not use the example/default path unless it identifies the correct key. No new keystore is needed. Keep protected offline backups. Do not commit or upload keys/passwords, put passwords in command-line arguments, or re-sign the output. See [interactive signing](../tools/release/INTERACTIVE_SIGNING.md).

The wrapper builds `:leisure:assembleRelease` using the existing configuration. Production is minified and not debuggable. Verify the actual artifact in `leisure/build/outputs/apk/release/`; use `output-metadata.json` to locate the intended APK if necessary.

## Verify and publish

1. Verify the exact APK using Android SDK Build Tools: `apksigner verify --verbose --print-certs <apk>`; match the registered fingerprint above. Inspect package, version and non-debuggable metadata using `aapt dump badging <apk>`.
2. Smoke-test the signed production APK (not only debug), including any changed network/serialization paths. For future same-certificate updates use `adb install -r`; preserve reading data. The v2.0.0 signature transition was an explicit exception, not a recurring fresh-install requirement.
3. Create and check `SHA256SUMS.txt` beside the intended APK: `shasum -a 256 <apk> > SHA256SUMS.txt` and `shasum -a 256 -c SHA256SUMS.txt`.
4. Create a GitHub release draft with the intended version tag, verified source commit, APK and checksum. Include actual acceptance results and limitations. Review and publish manually; verify uploaded asset digest and tag target.

## CI policy

The old automatic production signing/release workflow was removed. GitHub Actions continues to run Android, lint/static analysis, SonarCloud, CodeQL and MobSF; no production signing secret belongs in CI. Check repository/organization/environment settings for retired app-signing secrets and delete only obsolete signing credentials if still present. Do not remove required CI tokens or change quality thresholds. The project does not claim that historical secrets have been independently inspected or deleted.
