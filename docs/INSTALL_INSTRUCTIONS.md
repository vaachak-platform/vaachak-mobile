# Install Vaachak v2.0.0

Android 11 (API 30) or newer. Vaachak is distributed as a locally signed APK through GitHub Releases, not Google Play.

[Release page](https://github.com/vaachak-platform/vaachak-mobile/releases/tag/v2.0.0) · [Production APK](https://github.com/vaachak-platform/vaachak-mobile/releases/download/v2.0.0/LeisureVaachak-v2.0.0-release.apk) · [SHA256SUMS.txt](https://github.com/vaachak-platform/vaachak-mobile/releases/download/v2.0.0/SHA256SUMS.txt)

- Package: `org.vaachak.reader.leisure`
- Version: `2.0.0` / versionCode `3`
- Published APK SHA-256: `82d4335e304d93970fee06bd8e0f8ba7e34927f1467fbad6afa59e049de7dd20`
- Registered signing certificate SHA-256: `9b2047390e5aa77537b8e8875cdfd3c2c72d0a0715e172a7f77457fc4300f292`

## Signing key change after v2.0.0

The release after v2.0.0 is signed with a new key because the v2.0.0 signing key can no longer be used. It will not install over v2.0.0. Before you install it, save anything you need (original book, comic and audio files, provider credentials, and run **Sync Now** if you use sync), uninstall v2.0.0, then install the new APK. Check the new certificate fingerprint in [release signing](RELEASE_SIGNING.md).

## Before upgrading

v2.0.0 adopts a registered signing certificate. An older production APK signed with a different certificate cannot normally be updated in place. Before uninstalling, preserve any needed reading data, original files, and provider credentials in a safe place. App-private media, profiles and local reading state can be lost by uninstalling. Sync is not a complete backup. Development-version credential migration is not supported.

Debug builds use the separate package `org.vaachak.reader.leisure.debug`; they may coexist with production and do not need to be uninstalled just to install production.

## Verify the download

Download the APK and checksum file to the same folder. On macOS:

```bash
shasum -a 256 -c SHA256SUMS.txt
```

On Linux: `sha256sum -c SHA256SUMS.txt`. On Windows PowerShell: `Get-FileHash .\LeisureVaachak-v2.0.0-release.apk -Algorithm SHA256`; compare against the published value. With Android SDK Build Tools, run `apksigner verify --verbose --print-certs LeisureVaachak-v2.0.0-release.apk` and check the certificate fingerprint above. The released APK verifies using signature scheme v2.

## Install

Open the verified APK in your device file manager. If Android asks, allow installation from that specific source, install, and optionally revoke that source's installation permission afterward. Do not bypass unexplained security warnings; confirm origin and signature first.

Alternatively, install using [Android Platform Tools](https://developer.android.com/tools/releases/platform-tools) and USB debugging:

```bash
adb devices -l
adb install -r LeisureVaachak-v2.0.0-release.apk
```

If multiple devices are attached, use `adb -s DEVICE_SERIAL install -r ...`. In-place installation retains app data only when package identity, signature and version requirements are satisfied. A signature mismatch is not repaired by repeated install attempts or re-signing the downloaded APK.

Continue with the [user guide](USER_GUIDE.md). Report unexpected installation problems with the nonsecret error text and device model.
