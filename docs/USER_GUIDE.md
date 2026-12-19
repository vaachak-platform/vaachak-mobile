# Vaachak v3.0.0 user guide

For Android 11 and later. Start with the [installation guide](INSTALL_INSTRUCTIONS.md). The [v3.0.0 screenshot gallery](images/v3.0.0/README.md) shows the screens on a Samsung Galaxy S25 Ultra and a BOOX Leaf 3C once captured; until then the [v2.0.0 gallery](images/v2.0.0/README.md) follows most screens, and features marked as new in v3.0.0 are not in it. On the BOOX Leaf 3C, set **App-wide Theme** to E-ink. Screens vary with window width, theme and font scale.

## 1. First launch and library navigation

Choose whether to use local multi-user profiles and whether to start offline. Offline Mode is the default. The main tabs are **Books**, **Comics**, **Audio** and **Settings**. Each media tab has a cover library and a dedicated reading or playback screen. The clock icon opens recent reading/listening; the folder icon opens the full collection. Search and sort are available in the full collection. Import actions appear in the library view.

In **Settings → General**, use **Reader Profiles** and **Local Multi-User Mode** to manage local profiles, **Offline Mode** for network access and **App-wide Theme** for LCD/e-ink appearance. Optional reader-profile PINs are distinct from the Android screen lock. Switch to the intended profile before importing media or configuring providers.

## 2. Books (EPUB)

1. Open **Books**, select the folder/library view and tap **+**. Select an EPUB document using Android's file picker.
2. Tap its cover to read; the app keeps reading progress. Use the clock view for recent books. Search and sort the full collection by title, recent or progress.
3. In the reader, use the toolbar for the table of contents, book search, bookmarks/highlights and reading settings. Tap a chapter or search result to navigate to it.
4. Open reading settings to adjust theme, font, size, layout, line/paragraph spacing and margins. Turn off publisher styles when custom typography controls require it. Default appearance is configured in **Settings → Reading & TTS → Default Book Appearance**.
5. Use **Speech & Narration** under Reading & TTS for Android text-to-speech preferences. Available languages, voices and offline support depend on installed TTS engines and voice data.

PDF is not a supported Books import/reader format in v3.0.0. Do not rename PDF files to EPUB.

### Books in Indian languages (new in v3.0.0)

Leisure reads Hindi, Marathi, Sanskrit, Gujarati, Bengali, Tamil and Telugu EPUBs, as well as English.

- **Language**: each book's language is read from the EPUB and checked against its text, so a Gujarati book tagged as English is still shown as Gujarati. Fix a wrong language (for example a Marathi or Sanskrit book tagged as Hindi) in reading settings under **Book language**. The library filter uses the same languages.
- **Fonts**: choose **Noto Indic** in reading settings for the Noto fonts bundled with the app.
- **Read aloud**: books are read in their own language. Sanskrit is read with a Hindi voice, or a Marathi voice if you pick one. If a voice is missing, Leisure offers to open Android's voice download screen. The voice you pick is remembered for that language.

Most Indian-language ebooks online are scanned PDFs: pictures of pages, with no text that can reflow, be searched or be read aloud. Look for real Unicode text instead:

| Source | Languages | How to get it |
| --- | --- | --- |
| Wikisource | All seven | In Leisure, open **Catalogs → Wikisource · Indian languages**, pick a language and search by title. Books download as EPUB from [WS-Export](https://ws-export.wmcloud.org/). |
| [FreeTamilEbooks](https://freetamilebooks.com/) | Tamil | EPUBs under Creative Commons licences. Download, then import with **+**. |
| [Project Madurai](https://www.projectmadurai.org/) | Tamil | Classic literature as Unicode HTML or PDF; convert the HTML to EPUB before importing. |

EPUBs made with legacy fonts such as Kruti Dev or Shree-Lipi store Latin letters that only look Indic in that font. Leisure does not convert them; they show as Latin gibberish.

## 3. Comics and manga

1. Open **Comics → folder**. Tap **+** to import CBZ or CBR archives, or **Import image folder** for an ordered folder of page images. Select accessible local files; the importer validates supported formats and bounded input.
2. Tap a cover to open the comic. Recent reading is available via the clock icon. Use the page controls or supported gestures; pinch to zoom and double-tap to magnify.
3. In the reader's options menu, choose **Pages · Left to right**, **Manga · Right to left**, **Vertical pager**, **Continuous vertical scroll** or **Webtoon**. Choose page fit/width/fill as available. Fill can crop; pan to inspect the page. Use **Reset to global defaults** to remove the title override.
4. Set profile-wide preferences in **Settings → Comics**. The reader retains its position and title-specific overrides.
5. From a cover's more-options menu, choose **Relink original media** if a recoverable original is missing. Select the matching original archive or folder. Verification must succeed; a different edition is not a replacement. **Remove** removes the library entry/imported copy, not the original external source.

## 4. Audiobooks

1. Open **Audio → folder**. Tap the floating **+** to select audio files or the small folder action to import a folder. Keep the import screen open until it finishes. Formats include MP3, M4A/M4B and other supported local audio; actual decoding depends on Android/Media3. A folder's tracks are ordered as a single audiobook.
2. Tap a cover to open the dedicated player. Use previous chapter, rewind, play/pause, forward and next chapter; drag the seek bar to change position. Tap the chapters icon to jump to a chapter. Embedded chapter support varies; track markers are a fallback.
3. Tap **Playback settings** for speed (0.5×–3×), skip-back/forward and sleep timer (Off, 15/30/60 minutes or end of chapter). Global defaults are under **Settings → Audiobooks**; title overrides remain until **Reset to default**. Defaults are 1×, back 15 seconds, forward 30 seconds.
4. Return to the Audio shelf using Back. Playback can continue through the media service; the now-playing row offers pause/resume and returns to the player. System media controls depend on OS permissions and device behavior.
5. The clock view lists unfinished titles with saved progress. Completed audiobooks remain in the folder view with 100% progress and can be replayed.
6. Cover menu → **Restore original files** verifies matching original files/folder and retains saved position/preferences. Stop playback first. The library overflow menu provides **Check local storage**; it is a read-only inspection. **Remove** deletes the profile's imported copy and progress, not original source files.

Imported audio is copied to app-private storage and can play offline after import. Allow enough storage; uninstalling clears private copies. Audiobook playback preferences are independent of book TTS. Do not assume local comic/audio content and positions are backed up by book synchronization.

## 5. Configure AI providers

AI is optional and needs network access. In **Settings → General**, turn **Offline Mode** off when you choose to use network features. Use a secure Android screen lock (PIN/pattern/password or OS-supported secure unlock) and the intended reader profile. AI credentials are saved separately for each provider.

Open **Settings → AI & Providers**. There are two destinations: **External Providers** and **Private AI Gateway**. Opening a destination does not activate it. **Save Changes** selects that destination's text provider and persists nonsecret configuration. Cloudflare Visualize is independent of the selected text provider.

### Google Gemini (text)

See the [dedicated Gemini setup guide](GEMINI_SETUP.md) for eligibility, API keys, model selection, quotas, privacy and troubleshooting.

1. Open **External Providers → Google Gemini**. Obtain a suitable key from [Google AI Studio](https://aistudio.google.com/); provider billing, availability and quota rules apply.
2. Enter it in **New credential (blank keeps saved value)** and choose **Save credential**. To change an existing key, use **Replace credential** and confirm. Choose **Save Changes** to make External/Gemini the active text provider if it is not already active.
3. Choose **Refresh text model candidates**, then **Choose discovered model**, or enter a supported **Gemini text model ID**. Save it using **Save Gemini model** or **Save Changes**. Catalog discovery is not proof that a model can generate text on your account.
4. Use **Test saved Gemini (uses quota)** after the key and selected model are saved and active. Resolve provider errors before using reader AI. Enable **Auto-Save Recaps** if wanted; save changes.

### Cloudflare Workers AI (images)

1. On **External Providers**, scroll to **Cloudflare Workers AI**. Set **Cloudflare AI URL** to your working HTTPS image Worker endpoint, not a generic Cloudflare dashboard or AI catalog URL.
2. Save the Worker-specific credential in its own credential panel. Use **Save Changes** for the endpoint. The app sends the credential as a Bearer token and expects a compatible image response.
3. Tap **Test saved Cloudflare (uses quota)**. The test sends a fixed lighthouse prompt and reports whether a decodable image was returned; it does not send a book excerpt or display that test image.
4. A separately deployed compatible Worker is required. [Reference Worker](../integrations/cloudflare-worker/README.md) is for operators, not a hosted service supplied with Vaachak. Do not overwrite a functioning deployment without reviewing its contract.

### Private AI Gateway (your own text gateway)

Use this only if you run your own AI text server and reach it over [Tailscale](https://tailscale.com/). It is not a hosted service supplied with Vaachak, it handles Explain, Who, Recap and Recall only (not Visualize), and live acceptance is still deferred in v3.0.0. Leave Gemini active unless you have a gateway you have tested yourself. The app never silently falls back to another provider.

Before you start, make sure Tailscale is running on this device and your gateway is reachable on your tailnet. Then open **Settings → AI & Providers → Private AI Gateway** and follow the numbered steps on the screen:

1. **Gateway address.** Enter your gateway's Tailscale HTTPS address on port 8443, ending in `/v1`, for example `https://my-server.my-tailnet.ts.net:8443/v1`. The field explains what is wrong while you type if the address does not match that shape.
2. **Access key.** Enter the key your gateway expects and choose **Save credential**. It is stored in this reader profile's secure storage and is never shown again.
3. **Model.** Enter the model name your gateway serves. Choose **Save Changes**, then **Discover Models** to pick one from the gateway's list, and **Save Changes** again.
4. **Check it works.** Choose this gateway as the text provider under **AI & Providers**. **Test Connection** checks that the gateway answers and lists your model; **Test AI Response** sends a short built-in sample (no book text) and tells you whether a text reply came back. If a check is unavailable, the screen tells you which step is missing.

### Manage saved credentials

Blank credential fields retain saved values; stored plaintext is not filled back into the editor. **Saved** means present, not provider-verified. Replace/remove requires explicit confirmation; **Keep** cancels. Routine foreground use on an eligible unlocked secure device does not require an additional AI PIN. Lock/background/profile changes revoke request access, not stored credentials. If a status reports unavailable, unlock the device and return to the correct profile. If recovery is required, explicitly replace/remove and re-enter a working credential. Do not remove your secure device lock while relying on stored AI credentials. Old development-format credentials are not automatically migrated. See [Security](../SECURITY.md).

## 6. AI while reading

- Long-press/select text for contextual **Explain**, **Who** (character identification), or **Visualize**. Visualize sends selected text to the configured Cloudflare endpoint and displays the generated illustration.
- Use the reader recap/history control, confirm **Quick Recap**, then choose **Save to Highlights** on **The Story So Far**. A saved recap is tagged `recap`.
- Use the library's recall/history controls for reminders based on saved highlights. Global recall uses eligible books with reading progress. Generated summaries can be inaccurate or reveal spoilers despite the prompt's intent.
- In the reader, open **Highlights & Notes** to see saved highlights and recaps; tap an item to jump to its saved location. Bookmarks are separate. The in-book list does not have tag filter chips. The centralized Highlights screen in the Books library provides cross-book browsing/tag filtering and deletion.

Selected excerpts, titles, highlights or current reading context can be transmitted to the provider when required by an AI action. Review your provider's policies; do not use confidential text if you do not want it transmitted. The diagnostic buttons send fixed synthetic prompts rather than book content. Offline Mode blocks network AI regardless of book-level preferences; it does not block local reading, imported audio or offline TTS.

## 7. Settings, sync and dictionaries

The six Settings categories are **General**, **Library & Sync**, **Reading & TTS**, **Comics**, **Audiobooks**, and **AI & Providers**. Narrow windows use a category/detail navigation flow; wide windows may show both panes.

- **Library & Sync → Manage Catalogs**: add personal OPDS sources. Use HTTPS and appropriate credentials. See [Calibre with Caddy and Tailscale](SELF_HOSTED_CALIBRE_WITH_CADDY.md).
- **Library & Sync → Sync Configuration**: turn Offline Mode off, choose **Enable Sync Across Devices**, configure the production or self-hosted server, use **Test Connection**, then **Log In or Register** and **Sync Now**. Use a strong password; keep it safe because encryption depends on account credentials. Sync is for supported reading state, not a full-device backup. Do not assume media, provider credentials and all preferences sync.
- **Reading & TTS → Dictionary Settings**: select **Built-in English Dictionary** for local definitions or **Custom Dictionary (StarDict)** and select a folder containing compatible `.ifo`, `.idx` and `.dict` files.
- **General → App-wide Theme** and **Reading & TTS → Default Book Appearance**: configure device and book appearance. BOOX refresh settings are managed by the device; app layout adapts to window size and font scale.

## 8. Troubleshooting

| Symptom | What to check |
| --- | --- |
| APK cannot update | Different signing certificate or version. Verify the download; back up required local data before removing an incompatible installation. |
| AI actions unavailable | Offline Mode, active profile, secure unlocked device, saved credentials and selected text model. |
| Gemini catalog works but inference fails | Save a supported model and run its inference test; check quota or billing (including 402/429). |
| Cloudflare 400/404 | Confirm you are on the published v3.0.0 build and check endpoint/request contract. Run its saved image test; try a short permitted excerpt. |
| 401/403 | Check provider token/key and permissions; replace only if needed. |
| Private AI Gateway checks unavailable | The gateway screen names the missing step: Offline Mode on, gateway not chosen as the text provider, access key not saved, or unsaved changes. Also check that Tailscale is connected on this device. |
| Media missing/corrupt | Use comic relink or audio restore with matching originals; inspect audio local storage. Do not clear app data to troubleshoot. |
| E-ink ghosting | Adjust Vaachak appearance and the device's refresh mode. |

For application issues, share the app version, device/Android version, steps and nonsecret error messages. Never include API keys, passwords, personal endpoints or private reading content. For vulnerabilities follow the [security policy](../SECURITY.md).
