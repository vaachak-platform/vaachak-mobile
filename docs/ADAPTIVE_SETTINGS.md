# Adaptive Settings for E-Ink Readers and Phones — v2.0.0

Settings responds to available app window width, font scale and theme, not a specific manufacturer. Narrow windows show categories and a detail screen; wide windows show category and detail panes. The design targets two panes at 720dp, increasing to 920dp for font scale >=1.3, with a 288dp category pane and constrained detail width. See the [user guide](USER_GUIDE.md) for current navigation.

| Category | Released controls |
| --- | --- |
| General | Reader Profiles, local multi-user, offline mode, appearance and sync access |
| Library & Sync | Library visuals, sync configuration, OPDS catalogs |
| Reading & TTS | Default book appearance, speech/narration, dictionary |
| Comics | Global reading direction, reading mode, fit and navigation/e-ink preferences |
| Audiobooks | Playback defaults and separate title overrides via player |
| AI & Providers | External Providers and Internal — AI-G732 destinations |

Comic import/reader and audio import/player are now shipped; the earlier foundation-only description is superseded. Five comic viewing modes, per-title override/reset, and audio preferences are integrated. The e-ink theme favors contrast and low-motion behavior; BOOX refresh controls remain device-managed. Large font, rotation and actual ghosting need device-specific observation; this page is a design description, not proof of every accessibility test.

See [v2.0.0 screenshots](images/v2.0.0/README.md) and [release qualification](product/D91_RELEASE_V2_0_0.md). Docs-only changes follow existing workflow path filters; do not weaken required checks for a documentation update.
