# Leisure Vaachak (वाचक)

[![Android CI](https://github.com/vaachak-platform/vaachak-mobile/actions/workflows/android.yml/badge.svg)](https://github.com/vaachak-platform/vaachak-mobile/actions/workflows/android.yml)
[![Lint & Static Analysis](https://github.com/vaachak-platform/vaachak-mobile/actions/workflows/lint.yml/badge.svg)](https://github.com/vaachak-platform/vaachak-mobile/actions/workflows/lint.yml)
[![Releases](https://img.shields.io/github/v/release/vaachak-platform/vaachak-mobile?label=Releases)](https://github.com/vaachak-platform/vaachak-mobile/releases)
[![Quality Gate Status](https://sonarcloud.io/api/project_badges/measure?project=vaachak-platform_vaachak-mobile&metric=alert_status&token=bf448a236755183677fee23761f1d4a4b69aa5fc)](https://sonarcloud.io/summary/new_code?id=vaachak-platform_vaachak-mobile)
[![CodeQL Security Scan](https://github.com/vaachak-platform/vaachak-mobile/actions/workflows/codeql.yml/badge.svg)](https://github.com/vaachak-platform/vaachak-mobile/actions/workflows/codeql.yml)
[![OWASP MobSF Scan](https://github.com/vaachak-platform/vaachak-mobile/actions/workflows/security-scan.yml/badge.svg)](https://github.com/vaachak-platform/vaachak-mobile/actions/workflows/security-scan.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](https://opensource.org/licenses/MIT)
[![Platform: Android](https://img.shields.io/badge/Platform-Android_11+-green.svg)]()
[![Target: E-Ink](https://img.shields.io/badge/Optimized_for-E--Ink-black.svg)]()

Privacy-aware, offline-first Android leisure reader for phones, tablets and e-ink devices. Vaachak keeps leisure reading separate from study and work.

**Current production release: [v3.0.0](https://github.com/vaachak-platform/vaachak-mobile/releases/tag/v3.0.0)** — Android 11 (API 30) or newer.

[Download APK](https://github.com/vaachak-platform/vaachak-mobile/releases/download/v3.0.0/LeisureVaachak-v3.0.0-release.apk) · [Installation and checksum verification](docs/INSTALL_INSTRUCTIONS.md) · [User guide](docs/USER_GUIDE.md) · [Release notes](docs/releases/v3.0.0.md) · [Screenshots](docs/images/v3.0.0/README.md)

## Available in v3.0.0

| Area | Features |
| --- | --- |
| Books | EPUB import, cover library, reading progress, bookmarks, highlights, typography, search, TOC and on-device text-to-speech |
| Indian languages | Each EPUB's language is detected (Hindi, Marathi, Sanskrit, Gujarati, Bengali, Tamil, Telugu, English) and can be corrected under **Book language**; library language filter; bundled **Noto Indic** fonts; read-aloud uses a voice for the book's language, remembers your choice and offers to install a missing voice |
| Catalogs | Personal OPDS catalogs, and **Wikisource · Indian languages**: search by title and download as EPUB |
| Comics | CBZ/CBR and image-folder import; left-to-right, right-to-left, vertical pager, continuous and webtoon layouts; zoom, per-title preferences and media relinking |
| Audio | Local audiobook files/folders, cover grid, continue listening, chapter navigation, seek, playback speed, skip intervals, sleep timer, background playback and original-file recovery |
| AI | Bring your own Google Gemini key for Explain, Who, Recap and Recall; separate Cloudflare Worker endpoint/token for Visualize; model selection, provider diagnostics and a synthetic response test. Optional **Private AI Gateway** for your own AI server over Tailscale, with guided setup (live gateway acceptance is still deferred; do not rely on it as a qualified service) |
| Privacy | Local reader profiles and optional profile PIN, separate encrypted AI credentials, Offline Mode, encrypted reading-state sync |
| Accessibility | E-ink theme, responsive settings, adjustable reading typography, local dictionaries and Android TTS voices |

Books, Comics, Audio and Settings are the main tabs. Each media format has its own reader/player. Audio settings do not change EPUB text-to-speech preferences. See the [user guide](docs/USER_GUIDE.md) for how to use each feature.

**Not shipped:** PDF reading (including OCR for scanned PDFs) and iOS support.

## Privacy and providers

Local EPUB/comic reading, imported audio and installed on-device TTS can work without an internet connection. Offline Mode blocks network AI and sync operations. When enabled and configured, AI sends relevant selected text or reading context directly to the chosen provider; Visualize always uses the configured Cloudflare image endpoint. Provider processing, quotas and retention policies apply. No automatic cross-provider fallback is intended.

AI credentials are profile/slot-scoped, encrypted with Android Keystore-backed keys in app-private no-backup storage. Routine AI use does not require a separate native prompt on an eligible unlocked secure device. This is not a guarantee against an attacker controlling the app or OS. See [Security](SECURITY.md) for limitations.

## Personal libraries and sync

Use local EPUB files or an HTTPS OPDS catalog, including a self-hosted Calibre Content Server. See [Calibre with Caddy and Tailscale](docs/SELF_HOSTED_CALIBRE_WITH_CADDY.md). Optional reading-state sync uses [Vaachak Sync Server](https://github.com/vaachak-platform/vaachak-sync-server); do not assume comic/audio files or positions, provider secrets, or all local settings are synced.

## Install or upgrade

The v3.0.0 package is `org.vaachak.reader.leisure`, versionCode 4. It is signed with a new production key (certificate SHA-256 `8571718e…af881`), so it does not install over v2.0.0: uninstall v2.0.0 first. Debug builds use a separate `.debug` application ID. See the [installation guide](docs/INSTALL_INSTRUCTIONS.md).

## Development

The Android app uses Kotlin, Jetpack Compose, Material 3, Readium, Media3, Hilt, Room, DataStore, Ktor and OkHttp. The `:core` module contains shared domain/data code and Android implementations; `:leisure` contains the application and media UI. See [architecture](ARCHITECTURE.md).

Prerequisites: Android SDK, JDK 21, Git and optionally Android Studio.

```bash
git clone https://github.com/vaachak-platform/vaachak-mobile.git
cd vaachak-mobile
./gradlew :leisure:assembleDebug
```

Android CI, lint/static analysis, SonarCloud, CodeQL and MobSF qualify changes. Production signing and publication are local/manual; no production signing secret belongs in CI. Maintainers release with `bash tools/release/publish-release.sh <version>`; see [release signing](docs/RELEASE_SIGNING.md).

## Documentation

- [User guide](docs/USER_GUIDE.md) — setup, library, media controls, AI and troubleshooting.
- [Installation](docs/INSTALL_INSTRUCTIONS.md) — APK verification and installation.
- [Google Gemini setup](docs/GEMINI_SETUP.md) and [Cloudflare Worker setup](integrations/cloudflare-worker/README.md).
- [Release notes for v3.0.0](docs/releases/v3.0.0.md) and [release record](docs/product/D92_RELEASE_V3_0_0.md).
- [v3.0.0 screenshot gallery](docs/images/v3.0.0/README.md) — Samsung Galaxy S25 Ultra and BOOX Leaf 3C, generated from the captured PNGs.
- [v2.0.0 screenshot gallery](docs/images/v2.0.0/README.md) — production screenshots from v2.0.0; v3.0.0 screens are captured with the tour below.
- [Screenshot tour](docs/screens.txt) — every screen to capture for a release; `bash tools/screenshots/leisure_screenshots.sh --profile s25-ultra device` (or `--profile boox-leaf3c`) walks it over adb, and CI runs `check` so a new screen cannot be left out.
- [Architecture](ARCHITECTURE.md) and [security](SECURITY.md).
- [Roadmap](ROADMAP.md) — shipped scope and future priorities.
- [Release record](docs/product/D91_RELEASE_V2_0_0.md) — evidence, limitations and published artifact.
- [Adaptive settings](docs/ADAPTIVE_SETTINGS.md) and [Calibre setup](docs/SELF_HOSTED_CALIBRE_WITH_CADDY.md).

Leisure Vaachak is part of the [Vaachak Platform](https://github.com/vaachak-platform), with a focus on local ownership, calm reading, e-ink and Indian-language accessibility.

## License

MIT — see [LICENSE](LICENSE). Refer to bundled third-party notices for dependencies and licensed assets.
