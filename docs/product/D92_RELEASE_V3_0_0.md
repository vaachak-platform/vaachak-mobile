# D92 — Vaachak v3.0.0 release record

**Status: in preparation.** Fill in the artifact table from the output of `tools/release/publish-release.sh` and the acceptance results before publishing the GitHub release. Do not mark anything as passed without evidence.

## Scope (since v2.0.0)

| PR | Change |
| --- | --- |
| [#114](https://github.com/vaachak-platform/vaachak-mobile/pull/114) | Integrated AI diagnostics, explicit model selection, synthetic response test |
| [#115](https://github.com/vaachak-platform/vaachak-mobile/pull/115) | Book language detection and storage, language override and library filter |
| [#116](https://github.com/vaachak-platform/vaachak-mobile/pull/116) | Bundled Noto Indic fonts |
| [#117](https://github.com/vaachak-platform/vaachak-mobile/pull/117) | Per-language read-aloud voices, per-book read-aloud language, voice install prompt |
| [#118](https://github.com/vaachak-platform/vaachak-mobile/pull/118) | Wikisource · Indian languages catalog |
| [#121](https://github.com/vaachak-platform/vaachak-mobile/pull/121), [#123](https://github.com/vaachak-platform/vaachak-mobile/pull/123), [#124](https://github.com/vaachak-platform/vaachak-mobile/pull/124) | New production signing key and release tooling |
| [#122](https://github.com/vaachak-platform/vaachak-mobile/pull/122) | Guided Private AI Gateway setup, screenshot tour, documentation refresh |

Release notes: [docs/releases/v3.0.0.md](../releases/v3.0.0.md).

## Release artifact

| Item | Value |
| --- | --- |
| Source commit / v3.0.0 tag | _to record_ |
| Application ID | `org.vaachak.reader.leisure` |
| Version | `3.0.0` / code `4` |
| APK | `LeisureVaachak-v3.0.0-release.apk` (_size to record_) |
| APK SHA-256 | _to record_ |
| Signing certificate SHA-256 | `8571718ef15beb7434042fa83846a3a2aba2469487b5f3f99f9326e5453af881` |

## Signing change

v3.0.0 is the first release signed with the 2026 key. The v2.0.0 key (`9b2047…f292`) is retired because its password was lost; see [release signing](../RELEASE_SIGNING.md). The maintainer confirmed v2.0.0 had no installs. Anyone who did install it must uninstall it before installing v3.0.0.

## Acceptance to record before publishing

- [ ] All CI workflows green on the release commit.
- [ ] Signed APK installed on a phone (record model) and an e-ink device (record model).
- [ ] Hindi and one other Indian-language EPUB: language detected, Noto Indic renders, read-aloud uses the right voice.
- [ ] Wikisource: search and download one book in at least one language against the live service.
- [ ] Gemini text test and Cloudflare image test still pass.
- [ ] EPUB, comic and audiobook regression on the release APK.
- [ ] v3.0.0 screenshots captured with `tools/screenshots/leisure_screenshots.sh device docs/images/v3.0.0`.

## Remaining limitations

- Private AI Gateway live acceptance remains deferred.
- PDF and iOS are not shipped. OCR for scanned PDFs is planned for a later release.
- Earlier design records and pending acceptance-matrix rows remain historical; no unexecuted cases are promoted to PASS.
