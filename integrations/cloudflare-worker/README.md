# Cloudflare Workers AI — Vaachak v3.0.0

[User guide](../../docs/USER_GUIDE.md) · [Vaachak v3.0.0 release](https://github.com/vaachak-platform/vaachak-mobile/releases/tag/v3.0.0)

Vaachak's **Visualize** action sends selected EPUB text to a user-configured HTTPS image endpoint. Gemini and Private AI Gateway are separate text providers; neither is required to use Cloudflare images. Offline Mode blocks network AI.

## Deployment status and scope

The released, signed Android v2.0.0 APK passed the saved Cloudflare diagnostic and in-reader Visualize on BOOX Leaf3C after [PR #98](https://github.com/vaachak-platform/vaachak-mobile/pull/98). This confirms the owner's working deployment, not a live deployment of the reference Worker in this directory. `src/index.js` is a self-hosting example from D90; it is not a hosted Vaachak service or a copy of the owner's private Worker. Its Node tests use mocked bindings and synthetic image bytes. Keep an existing working Worker unchanged unless you have a reason to replace it.

## 1. Request and response contract

The reference Worker accepts an HTTPS POST to `/`, with `Authorization: Bearer <API_KEY>` and `Content-Type: application/json`. Use the final HTTPS endpoint, not a redirect, dashboard link or direct Cloudflare account API URL. The Android client supplies `Accept: image/jpeg, image/png, image/webp, application/json`.

The final v2.0.0 app constructs the following JSON explicitly (defaults shown):

```json
{
  "prompt": "A simple line drawing of a lighthouse, no text, plain background.",
  "width": 384,
  "height": 512,
  "numInferenceSteps": 20,
  "guidanceScale": 7,
  "scheduler": "DPM++ 2M Karras"
}
```

Only `prompt` is required by this reference Worker. Extra fields are ignored. The reference does not promise the client-requested dimensions, scheduler or inference steps. It calls `@cf/black-forest-labs/flux-1-schnell` with `{prompt, steps: 4}`, decodes the model's base64 `image` output, and returns typed raw JPEG, PNG or WebP bytes with `Cache-Control: no-store` and `X-Content-Type-Options: nosniff`. The model controls the generated image; a particular resolution or art style is not guaranteed.

The reference rejects malformed JSON, absent/blank prompts, prompts over 2,048 JavaScript string units after trimming, requests over 16 KiB and images over 8 MiB. The Android client has separate input and response limits (including a 2,048-pixel per-axis and 4,194,304-pixel decoded-image limit). An app-accepted selection can still be too large for the Worker. Use a shorter passage rather than silently truncating or retrying. The app does not follow redirects or automatically replay image-generation calls. The Android boundary discards provider error bodies and displays safe status-based guidance.

## 2. Create a separate review Worker (only if needed)

Requirements: a Cloudflare account with Workers and Workers AI access, Node.js 22+ for local tests, and Wrangler 4.36.0 or newer for the rate-limit configuration. Model availability, provider charges, quotas and account restrictions apply.

```bash
cd integrations/cloudflare-worker
npm test
npx wrangler@4 --version
npx wrangler@4 login
cp -n wrangler.toml.example wrangler.toml
```

Inspect `wrangler.toml` before proceeding. Do not use the name of an existing production Worker. Set a unique review Worker name and unused positive-integer rate-limit namespace ID in your Cloudflare account. The config template supplies:

| Setting | Value |
| --- | --- |
| Workers AI binding | `image-ai` |
| `IMAGE_MODEL` | `@cf/black-forest-labs/flux-1-schnell` |
| Rate-limit binding | `IMAGE_LIMIT` |
| Example rate limit | 5 accepted checks per 60 seconds, per Cloudflare location |
| Secret | `API_KEY` (64 hexadecimal characters) |

The limiter is approximate, location-scoped and uses a shared `visualize` key. It is not a hard global spending cap. Use account-level cost controls where available. No model switching, automatic fallback or user-controlled inference parameters are implemented by this reference.

Generate a fresh secret locally with `openssl rand -hex 32` and store it in a password manager. Never put it in Git, the example config, a URL, command-line arguments, screenshots or logs. This is a Worker-specific shared secret, **not** a Cloudflare account API token or the Gemini key.

After reviewing the unique Worker name and bindings:

```bash
npx wrangler@4 deploy --config wrangler.toml
npx wrangler@4 secret put API_KEY --config wrangler.toml
```

Enter the new secret at Wrangler's prompt. The initial deployment fails closed without its secret; `secret put` creates and deploys a new Worker version. These commands are only for the separate review Worker. They are not part of installing Vaachak and must not be run against an existing production Worker by accident. Alternatively configure the secret through the Worker dashboard. Keep the working deployment until the new endpoint is separately accepted. Review Cloudflare logging/observability and access controls; never deliberately log selected text, tokens, raw provider responses or provider exceptions.

## 3. Verify the endpoint without exposing the token

The following optional Mac/Linux smoke-test sends the exact v2.0.0 six-field request to the reference Worker's HTTPS root. It prompts for the secret without echo, validates TLS, refuses redirects by using a single direct HTTPS request, and prints only the status, media type and byte count. It does not print response bodies or save images. It requires Python 3 and a terminal; a successful request consumes image-generation quota. Use only an endpoint you operate or trust.

```bash
python3 - <<'PY'
import getpass
import http.client
import json
import re
import ssl
from urllib.parse import urlsplit

with open("/dev/tty", "r", encoding="utf-8") as terminal:
    print("Worker HTTPS root URL: ", end="", flush=True)
    url = urlsplit(terminal.readline().strip())
if (url.scheme != "https" or not url.hostname or url.username is not None
        or url.password is not None or url.fragment or url.query
        or url.path not in ("", "/")):
    raise SystemExit("Use the reference Worker's final HTTPS root URL.")
key = getpass.getpass("Worker API_KEY: ")
if not re.fullmatch(r"[0-9a-fA-F]{64}", key):
    raise SystemExit("Reference Worker expects a 64-character hex secret.")
payload = json.dumps({
    "prompt": "A simple line drawing of a lighthouse, no text, plain background.",
    "width": 384, "height": 512, "numInferenceSteps": 20,
    "guidanceScale": 7, "scheduler": "DPM++ 2M Karras"
}).encode("utf-8")
conn = http.client.HTTPSConnection(url.hostname, url.port or 443,
                                   timeout=150, context=ssl.create_default_context())
try:
    conn.request("POST", "/", body=payload, headers={
        "Authorization": "Bearer " + key,
        "Content-Type": "application/json",
        "Accept": "image/jpeg, image/png, image/webp, application/json"
    })
    response = conn.getresponse()
    status = response.status
    print("HTTP", status)
    if status != 200:
        raise SystemExit("Request rejected; see status guidance below.")
    kind = response.getheader("Content-Type", "").split(";", 1)[0].strip().lower()
    data = response.read(8 * 1024 * 1024 + 1)
    signature_ok = {
        "image/jpeg": data.startswith(b"\xff\xd8\xff") and data.endswith(b"\xff\xd9"),
        "image/png": data.startswith(b"\x89PNG\r\n\x1a\n"),
        "image/webp": data[:4] == b"RIFF" and data[8:12] == b"WEBP",
    }.get(kind, False)
    if not (0 < len(data) <= 8 * 1024 * 1024 and signature_ok):
        raise SystemExit("Unexpected image response type, size or signature.")
    print("PASS: bounded image response", kind, len(data), "bytes")
finally:
    conn.close()
PY
```

This checks only the wire response and image signature, not full bitmap decoding. Use the Android diagnostic for decoding and Visualize for rendering. For a custom compatible Worker with different authentication, path or response format, adapt this reference-specific check deliberately; do not relax HTTPS or secret handling.

## 4. Configure the released Android app

1. Install the [published v3.0.0 APK](https://github.com/vaachak-platform/vaachak-mobile/releases/tag/v3.0.0) or later; the request contract is unchanged since v2.0.0.
2. Use an eligible unlocked device with a secure Android screen lock and the intended reader profile. Turn off **Settings → General → Offline Mode** when you choose to use online AI.
3. Open **Settings → AI & Providers → External Providers** and scroll to **Cloudflare Workers AI**.
4. Enter the final HTTPS endpoint in **Cloudflare AI URL**. Enter the Worker-specific secret (without the `Bearer ` prefix) in **New credential** and choose **Save credential**, or confirm **Replace credential** for an existing value. Leave the field blank to retain a saved credential.
5. Use **Save Changes** to persist the endpoint. This also selects Gemini as the active text provider; if you intentionally use the internal text provider, restore its selection separately. Visualize uses saved Cloudflare settings independently.
6. Reopen the saved panel if necessary. Tap **Test saved Cloudflare (uses quota)**. A fixed synthetic lighthouse prompt is sent and the app reports whether it could decode the image; it does not display the diagnostic image. Select a short, permission-cleared EPUB excerpt and choose **Visualize** to see an illustration.

Credentials are provider/profile-scoped and encrypted in app-private storage. Saved does not mean verified with the provider. No additional AI PIN is needed during eligible foreground use. See the [security policy](../../SECURITY.md) for the lock and residual-risk model. A configured endpoint receives reading excerpts during Visualize. Review your own deployment's privacy, quota and retention policies before sending sensitive text.

## 5. Troubleshooting

| Result | What to check |
| --- | --- |
| HTTP 400 | Valid JSON with `prompt`, nonblank short text, correct published APK. Reference codes: `INVALID_JSON` / `INVALID_PROMPT`. |
| HTTP 401/403 | Correct saved Worker secret and endpoint permissions; never paste credentials into bug reports. |
| HTTP 404/405/415 | Root path, POST method and JSON content type. |
| HTTP 413 | Shorten the selected text or reduce the request size. |
| HTTP 402/429 | Provider billing/credits, quota or rate limiter; avoid repeated immediate retries. |
| HTTP 502/503 | Provider error, image response, Worker bindings, model, secret or limiter configuration. |
| TLS/DNS/timeout | Verify network access and final HTTPS URL. Do not disable certificate checks. |
| Saved test passes, Visualize fails | Try a short excerpt. The reference prompt limit is narrower than Android's input limit. |

### Production HTTP 400 fixed in PR #98

The initial unpublished minified release used reflection-based Gson serialization. R8 renamed `prompt` and the other request fields, producing incompatible JSON. The final v2.0.0 APK uses explicit wire names. Do not modify the Worker to accept obfuscated names (`a`, `b`, etc.) or disable R8. Check the published release checksum in [installation instructions](../../docs/INSTALL_INSTRUCTIONS.md). If the published APK still returns 400, inspect the endpoint contract and use a synthetic request; avoid collecting real excerpts or tokens in logs.

## 6. Maintenance boundaries

`npm test` covers reference Worker logic with mocks; it is not a real inference or deployment test. The reference code and Wrangler template are unchanged for this documentation update. No new model adapters or live deployments are being qualified. If you choose to deploy or modify the Worker in the future, test authentication denial, malformed/oversized requests, valid bounded image responses and rate limiting on a separate review deployment before switching the app endpoint.

Cloudflare references: [FLUX.1 Schnell](https://developers.cloudflare.com/workers-ai/models/flux-1-schnell/), [rate limiting](https://developers.cloudflare.com/workers/runtime-apis/bindings/rate-limit/), [Worker secrets](https://developers.cloudflare.com/workers/configuration/secrets/), [Web Crypto](https://developers.cloudflare.com/workers/runtime-apis/web-crypto/).
