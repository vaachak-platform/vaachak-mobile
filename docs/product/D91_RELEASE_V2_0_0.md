# Vaachak v2.0.0

## What's new

### Unified reading library
- EPUB and PDF reading.
- CBZ and CBR comic support.
- Audiobook import and offline playback.
- Consistent cover-based Books, Comics and Audio libraries.
- Dedicated audiobook player with chapters, seeking,
  playback speed and sleep timer.

### AI reading assistance
- Google Gemini text generation and model selection.
- Explain, Who, Recap and Recall.
- Cloudflare Workers AI image generation.
- Persistent, encrypted, profile-isolated AI credentials.
- Prompt-free AI use on eligible unlocked secure devices.
- Saved recaps accessible within Highlights & Notes.

### Security and privacy
- Existing reader Profile PIN protection retained.
- Android Keystore encrypted credential storage.
- Explicit confirmation for credential replacement and removal.
- Existing OPDS and synchronization protections retained.
- Local-only production APK signing.

## Known limitations

- Internal AI-G732 live acceptance is deferred until the
  internal gateway is ready.
- Development-version AI credential migration is unsupported.
  Obsolete AI credentials may require re-entry.
- AI credential storage intentionally does not require
  recurring native authentication. The specific residual
  Keystore risk was accepted by the owner during PR #96.
- Android-version-specific Keystore limitations remain
  applicable.

## Qualification

D90 was merged through PR #96. All five final CI workflows
passed on the qualified feature revision.

Samsung S25 Ultra owner acceptance confirmed Gemini,
Cloudflare, provider switching, credential persistence,
prompt-free usage, EPUB, comics and audiobook playback.

The reported audiobook UI and in-reader recap defects were
corrected and accepted.

Final signed APK and BOOX acceptance remain pending.

## Release policy supersession

For v2.0.0, the owner-approved R1/R2 decisions and this
release record supersede earlier D90 candidate requirements
for native AI migration prompts, development-version
migration testing and mandatory live Internal AI-G732
acceptance.

Historical acceptance records are retained as historical
evidence, not represented as newly executed tests.

Existing CI rules, security checks and quality thresholds
remain unchanged.

The release uses the existing application ID and production
signing certificate. No signing secrets are uploaded to CI.
