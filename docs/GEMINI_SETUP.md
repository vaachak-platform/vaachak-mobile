# Google Gemini — Vaachak v2.0.0

[User guide](USER_GUIDE.md) · [Cloudflare image provider](../integrations/cloudflare-worker/README.md) · [Security](../SECURITY.md)

Gemini is an optional bring-your-own-key **text** provider for Explain, Who, Recap and Recall. Visualize uses a separately configured Cloudflare endpoint. Local reading does not require either service. Vaachak v2.0.0 connects directly to the Gemini Developer API, not to a Vaachak-hosted Gemini service, Vertex AI, or a consumer Gemini subscription.

## 1. Check eligibility and create an API key

Read Google's current [Gemini API terms](https://ai.google.dev/gemini-api/terms) and [key setup guide](https://ai.google.dev/gemini-api/docs/api-key) before enabling this integration. Google limits Developer API use by age, region and purpose, including developer professional/business-use restrictions; do not assume personal leisure use or public consumer distribution is permitted. If your intended use is not eligible, leave Gemini disabled and use local reading features. Google also imposes paid-service requirements for certain regions and distribution contexts. This guide describes technical configuration, not a determination of eligibility.

1. Open the [Google AI Studio API keys page](https://aistudio.google.com/apikey) and sign in to an eligible account.
2. Select or create an appropriate Google Cloud project and create a Gemini API key. If necessary, import an existing project into AI Studio and complete Google's project verification requirements. Use a dedicated project/key with the minimum permissions needed.
3. Google now issues authorization keys by default in AI Studio; unrestricted standard API keys are rejected. Follow the current key setup guide rather than removing key restrictions to troubleshoot. Vaachak sends the saved value in the `x-goog-api-key` header; live compatibility must be established using the diagnostic below. Do not supply a service-account JSON file, OAuth token or Cloudflare credential.
4. Check your project's model availability, usage limits and billing status. A Gemini consumer subscription does not by itself establish API entitlement. Do not assume all models have a free tier.
5. Keep the key in a password manager and enter it only on your own device. Do not share it in screenshots, issues, shell history or repository files.

## 2. Configure Vaachak

1. Select your intended reader profile and enable a secure Android screen lock. Unlock the device and keep Vaachak in the foreground. In **Settings → General**, disable **Offline Mode** only when you want network features.
2. Open **Settings → AI & Providers → External Providers**. Scroll to **Google Gemini**. Enter the API key in **New credential (blank keeps saved value)** and tap **Save credential**. For a saved key, choose **Replace credential** and confirm; **Keep** cancels. The saved secret is never filled back into the editor.
3. If External/Gemini is not active, tap **Save Changes** to select it. Opening the page or navigating Back alone does not change routing. If a model draft is invalid, restore the saved value or enter a valid model ID before saving.
4. Tap **Refresh text model candidates**. Select a discovered model via **Choose discovered model**, or enter its ID in **Gemini text model ID**. Tap **Save Gemini model** or **Save Changes**. A `models/` prefix is accepted and normalized; the ID must pass the app's Gemini text-model filter. Prefer an available stable text model appropriate for short explanations, latency and cost; no fixed model name is guaranteed.
5. With the saved model selected, tap **Test saved Gemini (uses quota)**. The diagnostic sends a fixed synthetic prompt, not a book excerpt. The success message is **Gemini returned a complete text answer.** A retrieved catalog or saved credential alone is not proof of inference access.
6. Optionally enable **Auto-Save Recaps** and tap **Save Changes**. Cloudflare has separate endpoint and credential settings on the same screen. Switching text provider does not erase its credential.

See the [production screenshot gallery](images/v2.0.0/README.md), Gemini configuration section, for the actual controls when captured.

## 3. Reading actions and privacy

- **Explain:** sends selected text for clarification.
- **Who:** sends selected text and book-identifying context for character identification.
- **Recap:** sends book title, relevant highlights and current page context for a requested spoiler-avoiding summary. Save to Highlights to retain the result. Saved recaps appear in the book's Highlights & Notes.
- **Recall:** uses saved reading context/highlights for bookshelf recall. Generated summaries can contain errors or spoilers despite the instructions to avoid them.

Only request AI on content you are entitled to send. Google processes the submitted context under its own terms. Unpaid and paid services have different data-use rules, including regional exceptions. Do not send sensitive, confidential or personal content to unpaid services; read the current [data-use terms](https://ai.google.dev/gemini-api/terms) and [pricing](https://ai.google.dev/gemini-api/docs/pricing). Encrypted local credentials and encrypted reading-state sync do not make external AI inference zero-knowledge. Offline Mode blocks network AI. Turning it off permits explicitly requested AI actions; it does not opt into a hidden provider fallback.

## 4. Model catalog, billing and troubleshooting

Availability, quotas and prices change. Review the project's usage, billing and [active rate limits](https://ai.google.dev/gemini-api/docs/rate-limits) in AI Studio. Limits are tied to projects rather than individual keys; replacing a key in the same project is not a quota reset. The diagnostic and reader requests may consume quota or incur charges.

| Symptom | What to check |
| --- | --- |
| Saved but unavailable / Recovery required | Unlock the secure device, return to the intended profile, or explicitly replace the credential if recovery is required. No additional AI PIN is used for routine eligible foreground requests. |
| Discovery or test button disabled | Save a credential, activate External/Gemini, turn Offline Mode off, and save the model before testing. Clear unsaved credential drafts. |
| Catalog retrieved, inference not verified | Save a candidate and run the inference test. Access to the model list does not establish permission, billing or capacity to generate. |
| HTTP 400 or generic text failure | Check the selected model, API contract and prompt. The app may report only a generic safe error instead of the provider body. Try the synthetic diagnostic. |
| HTTP 401/403 or key rejection | Check key status, project permission, API enablement, eligibility and restrictions. Do not disable protections or paste the key into a support request. |
| HTTP 402 | Check billing, credits and project status. Vaachak maps this separately from rate limiting. |
| HTTP 404 | Refresh the model list and save an available text model. Retired names do not automatically migrate. |
| HTTP 429 | Inspect project rate limits, quota windows, billing/spend caps and model capacity. Wait where appropriate; avoid repeated tests or key rotation to evade limits. |
| Timeout, DNS, TLS or 5xx | Check connectivity, system clock and service availability. Retry manually when appropriate; do not bypass TLS or use automatic replay. |
| Invalid or incomplete response | A blocked, truncated, empty or non-text answer may be rejected. Try a short permitted excerpt or another eligible saved text model; do not bypass safety filters. |

## 5. Released client contract (maintainers)

`GeminiRestClient.kt` uses `https://generativelanguage.googleapis.com/v1beta/` with `x-goog-api-key`. `GET models` requests up to 100 entries per page, at most eight pages, and filters names and `generateContent` support. This is a heuristic, not a comprehensive list of all Google capabilities. `POST models/{model}:generateContent` uses a JSON text content payload, with no explicit thinking configuration or hidden fallback:

```json
{
  "contents": [
    {"parts": [{"text": "Explain the phrase The silence was deafening in two sentences."}]}
  ]
}
```

The app accepts a complete first candidate with `finishReason: STOP`, extracts non-thought text parts and rejects empty or oversized answers. It uses bounded responses, timeouts and no redirects or automatic connection replay. The model catalog check is not an inference call. The in-app test is the recommended live verification; no separate script, proxy, or SDK is needed for ordinary setup.

Production qualification: Gemini text generation was accepted by the owner on Samsung during D90. The published release retains this path; do not infer that every newly issued key, model or billing tier has been live-tested. See [D91 release evidence](product/D91_RELEASE_V2_0_0.md). The Cloudflare release serialization correction in PR #98 did not change Gemini transport.

Official references: [API keys](https://ai.google.dev/gemini-api/docs/api-key), [models](https://ai.google.dev/api/models), [generateContent](https://ai.google.dev/api/generate-content), [rate limits](https://ai.google.dev/gemini-api/docs/rate-limits), [billing](https://ai.google.dev/gemini-api/docs/billing), [troubleshooting](https://ai.google.dev/gemini-api/docs/troubleshooting), [terms](https://ai.google.dev/gemini-api/terms).
