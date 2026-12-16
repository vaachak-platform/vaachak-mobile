# Local production signing and manual GitHub Releases

## Signing key replacement (December 2026)

The password for the v2.0.0 keystore (certificate SHA-256 `9b2047390e5aa77537b8e8875cdfd3c2c72d0a0715e172a7f77457fc4300f292`) was lost. Without it that key cannot sign anything, so the next release (versionCode 4 and later) is signed with a **new** key.

What this means:

- Leisure ships only as an APK on GitHub Releases, not Google Play, so there is no Play App Signing to reset an upload key, and no APK Signature Scheme v3 rotation is possible because rotation must be signed by the old key.
- Android refuses to install an APK over an existing one signed by a different certificate. Everyone on v2.0.0 or earlier must **uninstall and then install** the next release. Uninstalling deletes app-private data (profiles, imported media, local reading state, saved provider credentials). Sync covers supported reading state only; it is not a full backup. Release notes must say this prominently.
- The package ID `org.vaachak.reader.leisure` is kept.
- If the package is registered for Android developer verification, add the new certificate to the package in the Android Developer Console before publishing, so installs on certified devices are not blocked. The console allows more than one signing key per package.
- Treat `9b2047…f292` as **retired**. Do not compare new builds against it.

### Create the new key (once, on the maintainer's computer)

```bash
bash tools/release/generate-release-keystore.sh
```

It prompts for a path (default `~/.config/vaachak/signing/vaachak-release-2026.p12`), alias (default `vaachak-release-2026`) and a 16+ character password, creates an RSA 3072-bit PKCS#12 key valid for 30 years, checks that the password opens it, exports the public certificate (`.cer`) beside it, and prints the SHA-256 fingerprint. It refuses to overwrite an existing file or write inside the repository. Passwords are passed to `keytool` through the environment, never on the command line.

Before building anything with it:

1. Save the password in a password manager **before** running the script.
2. Back up the `.p12` file to at least two separate offline places. The password alone cannot recreate the key, and the file alone is useless without the password.
3. Record the fingerprint below in a reviewed commit.

Current production identity (versionCode 4 and later): package `org.vaachak.reader.leisure`, RSA 3072-bit signing certificate SHA-256 `TO BE RECORDED after generating the key`.

Previous identity (v2.0.0, versionCode 3, retired): certificate SHA-256 `9b2047390e5aa77537b8e8875cdfd3c2c72d0a0715e172a7f77457fc4300f292`, published from `97d604c6ff7cfc56936993af7130a297d89df1b9`. See [release record](product/D91_RELEASE_V2_0_0.md).

## Local build

The repository already has the interactive wrapper. From a clean, reviewed release source revision with the intended version and green CI:

```bash
bash tools/release/build-interactive-release.sh
```

Enter the current production keystore path, its alias and password in the hidden prompts (the defaults match the 2026 key created above). Keep protected offline backups. Do not commit or upload keys/passwords, put passwords in command-line arguments, or re-sign the output. See [interactive signing](../tools/release/INTERACTIVE_SIGNING.md).

The wrapper builds `:leisure:assembleRelease` using the existing configuration. Production is minified and not debuggable. Verify the actual artifact in `leisure/build/outputs/apk/release/`; use `output-metadata.json` to locate the intended APK if necessary.

## Verify and publish

1. Verify the exact APK using Android SDK Build Tools: `apksigner verify --verbose --print-certs <apk>`; match the current production fingerprint above. Inspect package, version and non-debuggable metadata using `aapt dump badging <apk>`.
2. Smoke-test the signed production APK (not only debug), including any changed network/serialization paths. For the first release with the 2026 key, test the uninstall-then-install path from v2.0.0 and confirm the release notes warn about data loss. For later same-certificate updates use `adb install -r` and confirm reading data is preserved.
3. Create and check `SHA256SUMS.txt` beside the intended APK: `shasum -a 256 <apk> > SHA256SUMS.txt` and `shasum -a 256 -c SHA256SUMS.txt`.
4. Create a GitHub release draft with the intended version tag, verified source commit, APK and checksum. Include actual acceptance results and limitations. Review and publish manually; verify uploaded asset digest and tag target.

## CI policy

The old automatic production signing/release workflow was removed. GitHub Actions continues to run Android, lint/static analysis, SonarCloud, CodeQL and MobSF; no production signing secret belongs in CI. Check repository/organization/environment settings for retired app-signing secrets and delete only obsolete signing credentials if still present. Do not remove required CI tokens or change quality thresholds. The project does not claim that historical secrets have been independently inspected or deleted.
