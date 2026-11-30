# VidSave – Universal Video Downloader (Android)

**VidSave** is a 100% free, open-source, privacy-first native Android application built with **Kotlin**, **Jetpack Compose**, **Material Design 3**, **Room**, **OkHttp**, **WorkManager**, **Android MediaStore**, and **Media3 (ExoPlayer)**.

- **Zero ads, zero subscriptions, zero login, zero tracking, zero paid APIs.**
- **Local-first processing:** URL validation, public metadata inspection, file downloading, M4A audio extraction, and offline video playback run locally on your Android phone.
- **Glassmorphism Dark & Light UI:** Matte obsidian canvas with slow-drifting metallic chrome ambient orbs, frosted translucent cards with hairline borders, minimalist list rows, and crisp format/resolution badges (`4K`, `1080p`, `MP4`, `M4A`).

---

## Build & Install `VidSave.apk` Using Only Your Android Phone (Chrome + Free GitHub Actions)

You do **not** need a desktop computer, laptop, Android Studio, or any paid service.

### Step 1: Unzip the Project on Your Phone
1. Download `VidSave-Android-Project.zip` to your phone.
2. Open your phone's **Files** app (e.g., Files by Google), tap the ZIP file, and tap **Extract** so you have the `VidSave` folder.

### Step 2: Create a Free GitHub Repository in Chrome
1. Open **Google Chrome** on your Android phone and go to `https://github.com` (sign in or create a free GitHub account).
2. Tap Chrome's **⋮ menu → Desktop site** (this makes uploading folders much easier).
3. Tap the **+** icon at the top right → **New repository**.
4. Name it `VidSave`, leave it **Public** (free unlimited GitHub Actions minutes for public repos) or **Private** (2,000 free minutes/month), and tap **Create repository**.

### Step 3: Upload the Project Files
1. On the empty repository page, tap **uploading an existing file**.
2. Upload the contents of the extracted `VidSave` folder (making sure `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/`, `app/`, and `.github/workflows/build.yml` are at the repository root).
   - *Tip for Android Chrome:* If your phone's file picker hides `.github` (dot-folders), enable **Show hidden files** in your phone's Files app, or create `.github/workflows/build.yml` directly in GitHub via **Add file → Create new file**, typing `.github/workflows/build.yml` as the filename and pasting the workflow content from the ZIP.
3. Scroll down and tap **Commit changes**.

### Step 4: Compile `VidSave.apk` Automatically on GitHub Actions
1. Tap the **Actions** tab at the top of your repository.
2. The **Build VidSave Android APK** workflow starts automatically after your commit. You can also trigger it manually anytime: tap **Build VidSave Android APK → Run workflow → Run workflow**.
3. Wait ~3–5 minutes for the green checkmark (unit tests + debug APK build).

### Step 5: Download & Install `VidSave.apk` on Your Phone
1. Tap the completed workflow run → scroll down to **Artifacts** → tap **VidSave-APK** to download the artifact ZIP.
2. Open your **Files** app, extract the downloaded artifact ZIP, and tap **`VidSave.apk`**.
3. If Android prompts you, tap **Settings** and enable **Allow from this source** for your Files app.
4. Tap **Install**, then **Open** VidSave.

---

## Supported Sources & Platform Limitations

VidSave strictly respects platform Terms of Service, copyright permissions, DRM, and authentication controls. It **never** simulates downloads or bypasses restrictions:

1. **Direct MP4 & Public Open-Web Videos (Supported):** Direct HTTPS `.mp4`, `.m4v`, `.webm`, `.m4a`, and `.mp3` links, plus public web pages exposing open HTML5 `<video src="...mp4">` or OpenGraph `og:video` streams, download natively to `Movies/VidSave` (visible in Phone Gallery) or `Music/VidSave`, with local on-device **M4A** audio extraction and offline **Media3** playback.
2. **YouTube & YouTube Shorts (Restricted by Platform):** VidSave detects YouTube links and shows public oEmbed preview metadata (title and thumbnail) when available, but **does not bypass YouTube DRM, signatures, or Terms of Service**. It clearly informs the user that direct downloading is not permitted.
3. **Instagram Reels & Posts (Restricted by Platform):** Instagram requires authentication and restricts third-party downloading. VidSave never asks for login credentials and clearly informs the user that downloading is restricted.
4. **Audio Extraction Format:** Native on-device audio extraction uses Android's built-in `MediaExtractor` + `MediaMuxer` to output **M4A (AAC)** with minimal APK size. Direct `.mp3` streams save natively as `.mp3`.

---

## Privacy & Security
- **Minimal Permissions:** Only `INTERNET`, `ACCESS_NETWORK_STATE`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC`, and `POST_NOTIFICATIONS` (Android 13+). Uses Android 10+ scoped **MediaStore** (no broad storage permissions).
- **Safety Checks:** Blocks non-HTTP(S) schemes, private/loopback IP addresses (SSRF), executable file extensions (`.apk`, `.exe`, `.sh`, `.bat`, `.jar`, `.zip`), and cleartext HTTP traffic.
