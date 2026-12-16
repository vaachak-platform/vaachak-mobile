# D91 — Vaachak v2.0.0 release record

**Status: published.** [Release v2.0.0](https://github.com/vaachak-platform/vaachak-mobile/releases/tag/v2.0.0), November 28, 2026 22:34 EST (November 29 03:34 UTC). D90 and D91 closed. This record supersedes the earlier candidate release status and does not alter the published tag.

## Released scope

EPUB (not PDF), CBZ/CBR and image-folder comics, local audiobook file/folder import and playback, unified cover libraries, adaptive settings, Gemini model selection and text assistance, independent Cloudflare Visualize, encrypted profile-scoped AI credentials, and in-reader recap visibility. Existing reader profile PIN, OPDS and sync protections are retained. See the [user guide](../USER_GUIDE.md).

## Evidence

- [PR #96](https://github.com/vaachak-platform/vaachak-mobile/pull/96) merged: owner-confirmed Samsung S25 Ultra Gemini, Cloudflare, provider switching, credential persistence, prompt-free AI, EPUB, comics and audiobook playback. Audio UI and recap corrections accepted. All five final workflows passed.
- [PR #97](https://github.com/vaachak-platform/vaachak-mobile/pull/97) merged: version 2.0.0 / code 3, eight successful PR checks.
- [PR #98](https://github.com/vaachak-platform/vaachak-mobile/pull/98) merged: R8 renamed Gson request fields in the initial production build; explicit JSON wire names fixed Cloudflare HTTP 400. All five workflows passed. Corrected signed APK installed on BOOX Leaf3C; owner confirmed saved Cloudflare test and in-reader Visualize succeeded.
- Final APK signature, registered certificate, package, version and checksum were verified; GitHub tag and uploaded asset digest independently matched the qualified source and local APK. Full BOOX regression testing was not repeated. Do not interpret these observations as passing every compound acceptance-matrix row.

## Release artifact

| Item | Value |
| --- | --- |
| Source commit / v2.0.0 tag | `97d604c6ff7cfc56936993af7130a297d89df1b9` |
| Application ID | `org.vaachak.reader.leisure` |
| Version | `2.0.0` / code `3` |
| APK | `LeisureVaachak-v2.0.0-release.apk` (24,032,179 bytes) |
| APK SHA-256 | `82d4335e304d93970fee06bd8e0f8ba7e34927f1467fbad6afa59e049de7dd20` |
| Registered certificate SHA-256 | `9b2047390e5aa77537b8e8875cdfd3c2c72d0a0715e172a7f77457fc4300f292` |

The registered production certificate adopted for this release replaces the former signing assumption. A fresh installation is required if a previous APK has a different certificate; preserve needed data before uninstalling. Future releases should retain the v2.0.0 signing identity. Signing is local; GitHub receives only distribution artifacts.

## Release policy and remaining limitations

- Private AI Gateway live acceptance deferred until gateway readiness. No claim of a qualified hosted gateway service.
- Development-version AI credential migration excluded by owner decision. Explicit recovery/re-entry is available; no extra AI native prompt. Existing reader profile PIN remains. VAI3 uses encrypted vault/slot-specific no-backup files and a separate unlocked-device Keystore key without recent-authentication enforcement. Owner accepted the specific `kotlin:S6288` residual risk; app/OS compromise and Android-version-specific restrictions remain relevant. See [Security](../../SECURITY.md).
- No weakening of CI/security thresholds. Earlier design/probe records and pending matrix rows remain historical; no unexecuted cases are promoted to PASS.
- PDF and iOS are not shipped. The earlier D91 candidate and initial GitHub release notes overstated PDF support; correct this description without rebuilding or retagging the APK.
