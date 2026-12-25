<p align="center">
  <img src="assets/melody-icon.png" alt="Melody, MP3/MP4 Downloader icon" width="112" />
</p>

# Melody, MP3/MP4 Downloader

A chill, fast, modern YouTube to MP3 and MP4 downloader for **Android (`arm64-v8a` only)** built with **Kotlin**, **Jetpack Compose**, **Material 3**, **yt-dlp**, **FFmpeg**, and **aria2c**.

Created and maintained by **Joseph Aizawa**  
- Telegram: https://t.me/josephaizawa  
- GitHub: https://github.com/JosephAizawa69

---

## Screenshots

<p align="center">
  <img src="assets/screenshots/home-light.jpg" alt="Melody Home Screen (Light)" width="30%" />
  &nbsp;
  <img src="assets/screenshots/quick-share-popup.jpg" alt="Liquid Glass Quick Download Pop-Up over YouTube" width="30%" />
  &nbsp;
  <img src="assets/screenshots/settings-dark.jpg" alt="Melody Settings (Dark Theme & 120 Hz)" width="30%" />
</p>

## Features
- **On-device `yt-dlp` (`2026.12.12`) + `aria2c` (16 connections) + slim standalone `FFmpeg`** — no external server needed.
- **MP3 Audio & MP4 Video** — defaults to highest available quality (`320 kbps` MP3, `1080p` MP4) with automatic step-down fallback and live read-only estimated file sizes.
- **Liquid Glass Quick-Share Pop-Up** — share any YouTube link directly to Melody to download right over YouTube without switching apps.
- **Customizable Settings** — Light / Dark / System theme, 4 blue accent shades, animated wave header, **120 Hz / max supported FPS** refresh rate control, custom save folders (`Downloads/Melody`, `Music & Movies`, or SAF picker), cover art & metadata embedding, Wi-Fi-only warning, and one-tap `yt-dlp` updater (`Stable` / `Nightly`).
- **Full Portrait & Landscape Support** with display-cutout safe areas.
- **Compact `arm64-v8a` APK** (~30.4 MB with R8 shrinking and readable non-obfuscated bytecode).

## Installation
1. Download the latest `Melody-MP3-MP4-Downloader-arm64-v8a.apk` from [Releases](../../releases).
2. Requires **Android 7.0+ (API 24+)** on a 64-bit ARM (`arm64-v8a`) device.
3. Tap to install *(enable "Install unknown apps" if prompted)*.

## Building from Source
1. Install Android Studio or Gradle 8.8+ with JDK 17/21 and Android SDK 35.
2. *(Optional for signed release builds)* Copy `keystore.properties.example` to `keystore.properties` and fill in your own keystore path and passwords.
3. Build the `arm64-v8a` APK:
   ```bash
   gradle assembleRelease --no-daemon
   ```
   Output: `app/build/outputs/apk/release/app-release.apk`

---

## Credits & Open-Source Notices

Melody is licensed under the **GNU General Public License v3.0 (GPL-3.0)** — see [`LICENSE`](LICENSE) and full attributions in [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md). It is built on top of these open-source projects:

- **[yt-dlp](https://github.com/yt-dlp/yt-dlp)** (`2026.12.12`) — The Unlicense  
  Core video/audio extraction engine bundled at `app/src/main/res/raw/ytdlp`.
- **[youtubedl-android](https://github.com/yausername/youtubedl-android)** (`0.18.1`, maintained by [JunkFood02](https://github.com/JunkFood02/youtubedl-android)) — GPL-3.0  
  Android wrapper bundling CPython, QuickJS, and aria2c integration.
- **[YoutubeDl-Boom](https://github.com/farimarwat/YoutubeDl-Boom)** (by farimarwat) — GPL-3.0  
  Source of the slim standalone `arm64-v8a` `libffmpeg.so` binary (`scripts/ffmpeg-lite/build.sh`).
- **[FFmpeg](https://ffmpeg.org/)** — GPL-3.0 / LGPL  
  On-device MP3 encoding (`libmp3lame`), MP4 muxing, and cover-art/metadata embedding.
- **[aria2](https://aria2.github.io/)** — GPL-2.0+  
  Multi-connection parallel downloading engine (`libaria2c.so`).
- **[QuickJS](https://bellard.org/quickjs/)** — MIT  
  Lightweight JavaScript runtime used for YouTube extraction.
- **[CPython](https://www.python.org/)** — PSF License  
  Embedded Python runtime required by `yt-dlp`.
- **[Jetpack Compose, Material 3, AndroidX, DataStore & Kotlin](https://developer.android.com/jetpack/compose)** — Apache-2.0
- **[Coil](https://github.com/coil-kt/coil)** — Apache-2.0  
  Fast image/thumbnail loading with caching.

## Disclaimer
Melody is intended for downloading content you own or have permission to save. Please respect creators' rights and YouTube's Terms of Service. Melody is not affiliated with YouTube or Google.
