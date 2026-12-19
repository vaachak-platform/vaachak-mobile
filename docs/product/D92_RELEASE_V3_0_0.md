# D92 — Vaachak v3.0.0 release record

**Status: published.** [Release v3.0.0](https://github.com/vaachak-platform/vaachak-mobile/releases/tag/v3.0.0), December 17, 2026 14:38 EST (19:38 UTC). Built, verified and staged with `tools/release/publish-release.sh`.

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
| Source commit / v3.0.0 tag | `371ad09ba3b984e7abed0192d0b36627d78c4032` |
| Application ID | `org.vaachak.reader.leisure` |
| Version | `3.0.0` / code `4` |
| APK | `LeisureVaachak-v3.0.0-release.apk` (24,898,060 bytes) |
| APK SHA-256 | `453044864406f156da05b4b373066235e7f9319540cd1d113c2a9dff87b25c1d` |
| Signing certificate SHA-256 | `8571718ef15beb7434042fa83846a3a2aba2469487b5f3f99f9326e5453af881` |

## Signing change

v3.0.0 is the first release signed with the 2026 key. The v2.0.0 key (`9b2047…f292`) is retired because its password was lost; see [release signing](../RELEASE_SIGNING.md). The maintainer confirmed v2.0.0 had no installs. Anyone who did install it must uninstall it before installing v3.0.0.

## Post-publication verification

On 2026-12-17 the published assets were downloaded from the release page and checked independently: `SHA256SUMS.txt` matches the APK, GitHub's asset digest matches, the APK Signature Scheme v2 block has exactly one signer whose certificate SHA-256 is `8571718e…af881`, and the tag points at `371ad09`, the head of `main` after [PR #128](https://github.com/vaachak-platform/vaachak-mobile/pull/128). All CI workflows passed on the v3.0.0 preparation PR [#124](https://github.com/vaachak-platform/vaachak-mobile/pull/124); #128 changed only release scripts and workflow path filters.

## Acceptance (unchecked items have no recorded evidence)

- [x] CI workflows green on the release preparation PR (#124).
- [ ] Signed APK installed on a phone (record model) and an e-ink device (record model).
- [ ] Hindi and one other Indian-language EPUB: language detected, Noto Indic renders, read-aloud uses the right voice.
- [ ] Wikisource: search and download one book in at least one language against the live service.
- [ ] Gemini text test and Cloudflare image test still pass.
- [ ] EPUB, comic and audiobook regression on the release APK.
- [ ] v3.0.0 screenshots captured on the Samsung Galaxy S25 Ultra (`tools/screenshots/leisure_screenshots.sh --profile s25-ultra device`) and the BOOX Leaf 3C (`--profile boox-leaf3c`, add `--serial` if both are attached), then `gallery` run to refresh docs/images/v3.0.0/README.md. The script records each device in `device.txt`, which also satisfies the phone and e-ink device lines above.

## Remaining limitations

- Private AI Gateway live acceptance remains deferred.
- PDF and iOS are not shipped. OCR for scanned PDFs is planned for a later release.
- Earlier design records and pending acceptance-matrix rows remain historical; no unexecuted cases are promoted to PASS.
