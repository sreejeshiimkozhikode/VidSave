# VidSave – Testing Documentation

## 1. Automated Unit Tests

Run all local JVM unit tests with:
```bash
gradle testDebugUnitTest
```

| Test Class | Scope | Verified Scenarios |
|---|---|---|
| `UrlValidatorTest` | URL validation, SSRF protection, platform detection, resolution mapping | Direct `.mp4` detection, YouTube & YouTube Shorts detection, Instagram Reels & Posts detection, blocking `.apk`/`.exe`/`localhost`/`192.168.x.x`/`javascript:`, extracting URLs from Android Share text, exact height-to-resolution mapping (`360p`–`4K`) without upscaling |
| `MediaResolverTest` | Compliance & error mapping | Instagram restriction response (`AppError.RestrictedDownload`), invalid URL rejection (`AppError.InvalidUrl`), blocking loopback SSRF URLs |
| `FormattersTest` | UI formatting utilities | Byte size formatting (`B`, `KB`, `MB`, `GB`, unknown) and duration formatting (`mm:ss`, `h:mm:ss`) |

## 2. Manual QA Checklist (Android 10 – Android 15 Device / Emulator)

### A. URL Input & Share Intent
- [ ] Paste a valid public direct `.mp4` URL using the **Paste Link** button → verify `DIRECT` badge appears and **Fetch Video** loads title, duration, native resolution, and estimated file size.
- [ ] Share a video URL from Chrome or another app via Android's **Share** sheet → select **VidSave** → verify URL auto-fills and resolves on the Home screen.

### B. Error & Platform Restriction Handling
- [ ] **Invalid URL:** Enter `hello world` → verify `Invalid URL` card appears.
- [ ] **Malicious Extension:** Enter `https://example.com/app.apk` → verify safety block message.
- [ ] **Restricted Platform (YouTube / Instagram):** Enter a YouTube or Instagram Reel URL → verify `Download Not Permitted` card explains the restriction (with oEmbed preview for YouTube when online) and never simulates a fake download.
- [ ] **Unavailable Video (HTTP 404):** Enter a nonexistent `.mp4` URL → verify `Video Unavailable` error.
- [ ] **Connectivity Error:** Enable Airplane Mode and tap **Fetch Video** → verify `Connection Problem` error.
- [ ] **Unsupported Format:** Enter a direct `.pdf` or `.png` URL → verify `Unsupported Format` error.

### C. Background Downloads, Controls & Audio Extraction
- [ ] Enqueue 2–3 authorized `.mp4` downloads simultaneously → verify live progress bars in **Active Downloads** and foreground notification progress.
- [ ] Tap **Pause** mid-download, then **Resume** → verify HTTP `Range` resumption continues from `.part` file without losing progress.
- [ ] Tap **Cancel** → verify task is removed and temporary `.part` file is deleted.
- [ ] Select **Audio Only (M4A)** on a direct MP4 → verify local `AudioExtractor` produces an `.m4a` file saved in `Music/VidSave`.

### D. Download Library, MediaStore Gallery & Offline Media3 Player
- [ ] Open the phone's **Gallery / Photos** app → verify downloaded MP4 appears under `Movies/VidSave`.
- [ ] Enable Airplane Mode and tap a saved video in **Download Library** → verify **Media3 ExoPlayer** plays smoothly offline.
- [ ] Test **Rename**, **Share**, and **Delete** from the item menu, and verify sorting by **Date**, **Size**, **Platform**, and **Duration**.

### E. Theme & Settings
- [ ] Toggle **Dark**, **Light**, and **System** themes in Settings and via the Home header button → verify Glassmorphism cards, ambient orbs, and text contrast remain crisp in both modes.
- [ ] Enable **Wi-Fi only** and adjust **Simultaneous downloads** slider → verify preferences persist across app restarts via DataStore.
