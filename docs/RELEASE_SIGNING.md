# Local production signing and manual GitHub Releases

## Signing key replacement (December 2026)

The password for the v2.0.0 keystore (certificate SHA-256 `9b2047390e5aa77537b8e8875cdfd3c2c72d0a0715e172a7f77457fc4300f292`) was lost. Without it that key cannot sign anything, so the next release (versionCode 4 and later) is signed with a **new** key.

What this means:

- Leisure ships only as an APK on GitHub Releases, not Google Play, so there is no Play App Signing upload-key reset, and APK Signature Scheme v3 rotation is impossible because it must be signed by the old key.
- The maintainer confirmed on 2026-12-16 that v2.0.0 had no installs, so no users need to uninstall and reinstall. Anyone who did sideload v2.0.0 would have to uninstall it before installing a later release.
- The package ID `org.vaachak.reader.leisure` is kept.
- If the package is registered for Android developer verification, add the new certificate to the package in the Android Developer Console before publishing. The console allows more than one signing key per package.
- Treat `9b2047…f292` as **retired**. Do not compare new builds against it.

### Create the new key (once, on the maintainer's computer)

```bash
bash tools/release/generate-release-keystore.sh
```

It prompts for a path (default `~/.config/vaachak/signing/vaachak-release-2026.p12`), alias (default `vaachak-release-2026`) and a password (at least 6 characters, which keytool requires; choose one you will remember), creates an RSA 3072-bit PKCS#12 key valid for 30 years, checks that the password opens it, exports the public certificate (`.cer`) beside it, and prints the SHA-256 fingerprint. It refuses to overwrite an existing file or write inside the repository. Passwords are passed to `keytool` through the environment, never on the command line.

Before building anything with it:

1. Save the password in a password manager **before** running the script.
2. Back up the `.p12` file to at least two separate offline places. The password alone cannot recreate the key, and the file alone is useless without the password.
3. Record the fingerprint below in a reviewed commit.
4. On a Mac, also keep the password in your login Keychain. macOS prompts for it, so it stays out of shell history:

   ```bash
   security add-generic-password -a "$USER" -s vaachak-release-2026 -l "Vaachak release keystore" -w
   ```

   `build-interactive-release.sh` reads the Keychain item `vaachak-release-2026` automatically and only prompts if it is missing. To view it later: `security find-generic-password -s vaachak-release-2026 -w`, or open Keychain Access and search for "Vaachak". The Keychain is not a backup by itself; keep the password manager copy too.

Current production identity (versionCode 4 and later): package `org.vaachak.reader.leisure`, RSA 3072-bit signing certificate SHA-256 `8571718ef15beb7434042fa83846a3a2aba2469487b5f3f99f9326e5453af881` (created 2026-12-16, valid until 2056-12-08, file `~/.config/vaachak/signing/vaachak-leisure.p12`, alias `vaachak-leisure`).

Previous identity (v2.0.0, versionCode 3, retired): certificate SHA-256 `9b2047390e5aa77537b8e8875cdfd3c2c72d0a0715e172a7f77457fc4300f292`, published from `97d604c6ff7cfc56936993af7130a297d89df1b9`. See [release record](product/D91_RELEASE_V2_0_0.md).

## Release a version

From a clean, up-to-date `main` with green CI, the version bumped in `gradle/libs.versions.toml` and release notes in `docs/releases/v<version>.md`:

```bash
bash tools/release/publish-release.sh 3.0.0
```

The script:

1. Refuses to run unless you are on `main`, the tree is clean and matches `origin/main`, the tag does not exist yet, the version matches `gradle/libs.versions.toml` and the notes file exists.
2. Builds `:leisure:assembleRelease` through `build-interactive-release.sh` (keystore password from the macOS Keychain or a hidden prompt; see [interactive signing](../tools/release/INTERACTIVE_SIGNING.md)).
3. Verifies with `apksigner` that the APK has exactly one signer whose certificate matches the **Current production identity** fingerprint above, and with `aapt` that package, versionName and versionCode are right and the APK is not debuggable. Any mismatch stops the release.
4. Copies the APK to `dist/v<version>/` (git-ignored), writes and checks `SHA256SUMS.txt`, and prints the values for the release record.
5. Asks before creating a **draft** GitHub release (`gh release create --draft`) tagged at the verified commit with the APK, checksum and notes. Publishing the draft is a manual step.

Then:

- Smoke-test the exact APK from `dist/` on a phone and an e-ink device, including changed network/serialization paths. For same-certificate updates use `adb install -r` and confirm reading data is preserved.
- Review and publish the draft on GitHub; check the uploaded asset digest and tag target.
- Fill in the release record (`docs/product/D92_RELEASE_V3_0_0.md` for v3.0.0) and commit it.

`build-interactive-release.sh` on its own still builds a signed APK without the checks. Do not re-sign the output.

## CI policy

The old automatic production signing/release workflow was removed. GitHub Actions continues to run Android, lint/static analysis, SonarCloud, CodeQL and MobSF; no production signing secret belongs in CI. Check repository/organization/environment settings for retired app-signing secrets and delete only obsolete signing credentials if still present. Do not remove required CI tokens or change quality thresholds. The project does not claim that historical secrets have been independently inspected or deleted.
