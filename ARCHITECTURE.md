# Vaachak Mobile architecture — v3.0.0

This is the released Android architecture, not a claim that all historical acceptance cases were executed. See release evidence for [v3.0.0](docs/product/D92_RELEASE_V3_0_0.md) and [v2.0.0](docs/product/D91_RELEASE_V2_0_0.md).

## Modules and navigation

- `:core`: Kotlin Multiplatform-oriented domain/data definitions, Room, settings/profile repositories, networking, cryptographic interfaces and Android implementations. Android is the shipping platform; iOS is not shipped.
- `:leisure`: Android entry point, Compose/Material 3 screens, Hilt, Readium EPUB reader, comic archive/image renderer, Media3 ExoPlayer and MediaSessionService for audiobooks.
- `integrations/cloudflare-worker`: separately deployable reference image Worker, not automatically deployed by the app release.

The root library contains Books, Comics, Audio and Settings tabs. Separate comic and audiobook routes keep the reader/player distinct from the library. Settings adapts to window size and font scale. Compose observes state from ViewModels and repositories; local media shelves use profile-scoped stores and UI state.

## Persistence and media

EPUB metadata, reading positions, bookmarks and highlights use Room; DataStore stores settings. The active local vault identifies profile-specific state. Readium imports EPUB documents via Android's file picker. A dedicated PDF import/reader is not shipped.

Comic storage and import validate archives or image folders and use profile-scoped local data. Viewer settings support global defaults and per-title overrides; relink verifies matching originals before restoring. Audio imports copy files into private no-backup storage, use bounded indexes and track fingerprints, retain listening positions and title overrides, and restore matching tracks. Media3 provides playback, chapter seeking, audio focus and media session controls. Abrupt process death can lose the latest queued progress; cleanup failures can leave private unreferenced media. These local media stores do not implement cross-device content/position synchronization.

## Sync and networking

Supported book reading state and highlights synchronize through the configured Vaachak sync backend. Client-side encryption protects sync payloads using PBKDF2-derived keys and authenticated AES-GCM encryption. Local storage is not synonymous with encrypted storage: local metadata and highlights are stored in the private database. Do not assume all content/settings or local media are backed up. OPDS catalog access and sync credentials have their own policies; AI changes do not redefine them.

## AI boundary

Gemini fixed-origin REST provides text tasks with a saved model ID. A separately configured private HTTPS text gateway is supported in the UI but not live-qualified for v2.0.0. Cloudflare Visualize uses the user-configured endpoint independently of text routing. Request validation, bounded responses, cancellation, offline gating and profile/credential revision checks are enforced in the provider boundary. No automatic cross-provider fallback is intended. PR #98 constructs Cloudflare JSON with explicit wire names to prevent R8 field renaming from corrupting requests.

AI credentials use separate VAI3 Android Keystore AES-GCM envelopes bound to provider slot and vault, in app-private `noBackupFilesDir`. Secret drafts are not rehydrated from stored credentials. The foreground unlocked secure-device policy intentionally does not require recent native authentication on the AI key. That trade-off and Android-version limitations are documented in [Security](SECURITY.md) and the [release record](docs/product/D91_RELEASE_V2_0_0.md). Sync and OPDS credential handling are separate.

## Build and distribution

Android CI, lint/static analysis, SonarCloud quality gate, CodeQL, MobSF and dependency monitoring qualify development changes. Production builds are minified and resource-shrunk. They are signed locally using the registered key, verified and uploaded manually to GitHub Releases. CI does not hold production signing secrets or publish official APKs. See [release signing](docs/RELEASE_SIGNING.md).
