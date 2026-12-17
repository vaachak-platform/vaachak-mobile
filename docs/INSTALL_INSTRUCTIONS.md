# Install Vaachak v3.0.0

Android 11 (API 30) or newer. Vaachak is distributed as a locally signed APK through GitHub Releases, not Google Play.

[Release page](https://github.com/vaachak-platform/vaachak-mobile/releases/tag/v3.0.0) · [Production APK](https://github.com/vaachak-platform/vaachak-mobile/releases/download/v3.0.0/LeisureVaachak-v3.0.0-release.apk) · [SHA256SUMS.txt](https://github.com/vaachak-platform/vaachak-mobile/releases/download/v3.0.0/SHA256SUMS.txt) · [Release notes](releases/v3.0.0.md)

- Package: `org.vaachak.reader.leisure`
- Version: `3.0.0` / versionCode `4`
- Published APK SHA-256: listed in `SHA256SUMS.txt` on the release page and in the [release record](product/D92_RELEASE_V3_0_0.md)
- Signing certificate SHA-256: `8571718ef15beb7434042fa83846a3a2aba2469487b5f3f99f9326e5453af881`

## Upgrading from v2.0.0

v3.0.0 is signed with a new key, so Android will not install it over v2.0.0. Uninstall v2.0.0 first. Uninstalling removes app-private data (profiles, imported media, local reading state, saved provider credentials); keep your original files and run **Sync Now** first if you use sync. Later releases signed with the same key as v3.0.0 update in place.

Debug builds use the separate package `org.vaachak.reader.leisure.debug`; they may coexist with production and do not need to be uninstalled just to install production.

## Verify the download

Download the APK and checksum file to the same folder. On macOS:

```bash
shasum -a 256 -c SHA256SUMS.txt
```

On Linux: `sha256sum -c SHA256SUMS.txt`. On Windows PowerShell: `Get-FileHash .\LeisureVaachak-v3.0.0-release.apk -Algorithm SHA256`; compare against the published value. With Android SDK Build Tools, run `apksigner verify --verbose --print-certs LeisureVaachak-v3.0.0-release.apk` and check the certificate fingerprint above. The released APK verifies using signature scheme v2 and must show exactly the certificate above.

## Install

Open the verified APK in your device file manager. If Android asks, allow installation from that specific source, install, and optionally revoke that source's installation permission afterward. Do not bypass unexplained security warnings; confirm origin and signature first.

Alternatively, install using [Android Platform Tools](https://developer.android.com/tools/releases/platform-tools) and USB debugging:

```bash
adb devices -l
adb install -r LeisureVaachak-v3.0.0-release.apk
```

If multiple devices are attached, use `adb -s DEVICE_SERIAL install -r ...`. In-place installation retains app data only when package identity, signature and version requirements are satisfied. A signature mismatch is not repaired by repeated install attempts or re-signing the downloaded APK.

Continue with the [user guide](USER_GUIDE.md). Report unexpected installation problems with the nonsecret error text and device model.
