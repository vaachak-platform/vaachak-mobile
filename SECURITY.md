# Security policy — Vaachak v2.0.0

## Scope and data boundaries

Vaachak is designed for local reading with optional encrypted reading-state sync and user-configured external AI. Client-side sync encryption is not a promise that all local files or all network traffic are end-to-end encrypted against the destination. AI providers receive the request content and the credential required for authentication; their processing, retention and billing policies apply. Use Offline Mode to block network AI and sync. Use only trusted OPDS, sync and AI endpoints and retain normal TLS validation.

## Credential storage

- Gemini, Cloudflare and private text gateway credentials use separate provider/vault-bound VAI3 AES-GCM encrypted envelopes in app-private no-backup storage, with Android Keystore keys and randomized IVs. Stored plaintext is not displayed in the editor. Replace/remove are explicit confirmed operations.
- The app requires an eligible unlocked secure device and foreground/profile access for AI operations. Background, lock and profile transitions invalidate in-flight access; already transmitted data cannot be recalled.
- The AI-only key intentionally sets `setUserAuthenticationRequired(false)` and `setUnlockedDeviceRequired(true)`. This allows routine foreground AI without another PIN; it is not equivalent to cryptographically enforced recent authentication. An attacker controlling the app process or OS may be able to use keys or capture plaintext. Keystore hardware backing and locked-state enforcement vary by Android version/device; do not claim identical protection on every device. Existing reader-profile PINs remain separate from OS Keystore protection.
- The owner accepted this specific residual risk during PR #96. Obsolete development-format AI credentials require explicit recovery or re-entry; no plaintext fallback is intended. Sync and OPDS credential policies remain independent. Local Room metadata and highlights are app-private, not claimed encrypted at rest by this design.

## Media, diagnostics and distribution

Local media imports are bounded and validated; original-file restoration verifies matching content. Interrupted cleanup may leave private residual files; no forensic erasure guarantee. Provider responses are bounded and error messages redacted; do not publish tokens, personal endpoint URLs or reader content in logs, screenshots or issue reports.

Production APKs are signed only on the maintainer's local machine. The v2.0.0 signing identity and checksum are documented in the [installation guide](docs/INSTALL_INSTRUCTIONS.md) and [release record](docs/product/D91_RELEASE_V2_0_0.md). The v2.0.0 key is retired because its password was lost; releases after v2.0.0 use a new key documented in [release signing](docs/RELEASE_SIGNING.md) and require a fresh install. Earlier incompatible signing certificates also require a fresh install. No production signing secrets are supplied to CI.

## Security qualification

Existing Android, lint/static analysis, SonarCloud, CodeQL and MobSF checks remain in place. CI success does not prove the absence of vulnerabilities or all hardware-specific behavior. The release's tested scope and deferred work are in the [release record](docs/product/D91_RELEASE_V2_0_0.md). Historical migration designs and tests are retained as history, not current instructions.

## Report a vulnerability privately

Use the repository's [Security advisories page](https://github.com/vaachak-platform/vaachak-mobile/security/advisories) to report privately if private vulnerability reporting is enabled. If unavailable, contact a maintainer privately via a verified channel before sharing sensitive details; do not open a public issue containing exploit details or secrets. Include affected version, impact, minimal reproduction and redacted evidence. No response-time SLA is promised here. Maintainer: enable private vulnerability reporting or provide a verified contact channel if not already configured.
