# Third-Party Notices & Credits

**Melody, MP3/MP4 Downloader** is created and maintained by **Joseph Aizawa** ([GitHub](https://github.com/JosephAizawa69) · [Telegram](https://t.me/josephaizawa)) and distributed under the **GNU General Public License v3.0 (GPL-3.0)** — see [`LICENSE`](LICENSE).

Melody relies on and gratefully acknowledges the following open-source projects, libraries, and native components, each belonging to its rightful owners under its respective license:

| Component | Author / Owner | Version / Payload | License | Source |
| :--- | :--- | :--- | :--- | :--- |
| **yt-dlp** | yt-dlp contributors | `2026.12.12` (`app/src/main/res/raw/ytdlp`) | The Unlicense | https://github.com/yt-dlp/yt-dlp |
| **youtubedl-android** | yausername & JunkFood02 | `0.18.1` (`library` & `aria2c`) | GPL-3.0 | https://github.com/yausername/youtubedl-android · https://github.com/JunkFood02/youtubedl-android |
| **YoutubeDl-Boom (`ffmpeg-lite`)** | farimarwat | `1.0.24` (`app/src/main/jniLibs/arm64-v8a/libffmpeg.so`) | GPL-3.0 | https://github.com/farimarwat/YoutubeDl-Boom |
| **FFmpeg** | FFmpeg developers | `7.1.3` (slim static `libffmpeg.so`) | GPL-3.0-or-later | https://ffmpeg.org/releases/ |
| **LAME (`libmp3lame`)** | LAME Project | Linked in `libffmpeg.so` | LGPL-2.0+ | https://lame.sourceforge.io/ |
| **Opus (`libopus`) & Vorbis (`libvorbis`)** | Xiph.Org Foundation | Linked in `libffmpeg.so` | BSD-3-Clause | https://xiph.org/ |
| **Mbed TLS** | Trusted Firmware / Mbed TLS | Linked in `libffmpeg.so` | Apache-2.0 / GPL-2.0+ | https://github.com/Mbed-TLS/mbedtls |
| **aria2** | Tatsuhiro Tsujikawa & contributors | Bundled via `youtubedl-android:aria2c:0.18.1` | GPL-2.0-or-later | https://github.com/aria2/aria2 |
| **QuickJS** | Fabrice Bellard & Charlie Gordon | `libqjs.so` via `youtubedl-android` | MIT | https://bellard.org/quickjs/ |
| **CPython** | Python Software Foundation | `libpython.so` / `libpython.zip.so` | PSF-2.0 | https://www.python.org/ |
| **Jetpack Compose, Material 3, AndroidX & DataStore** | Google LLC | BOM `2024.12.01`, Core `1.15.0`, Lifecycle `2.8.7`, Activity `1.9.3`, DataStore `1.1.1`, DocumentFile `1.0.1` | Apache-2.0 | https://developer.android.com/jetpack/compose |
| **Kotlin & kotlinx.coroutines** | JetBrains s.r.o. | Kotlin `2.0.21`, Coroutines `1.9.0` | Apache-2.0 | https://kotlinlang.org/ |
| **Coil** | Coil Contributors | `2.7.0` | Apache-2.0 | https://github.com/coil-kt/coil |

## Corresponding Source (GPL-3.0)
Complete machine-readable source code and build scripts for the bundled GPL-licensed native components are available at their upstream repositories:
- `youtubedl-android` wrapper & native build scripts: https://github.com/yausername/youtubedl-android and https://github.com/JunkFood02/youtubedl-android
- Slim `libffmpeg.so` build script (`scripts/ffmpeg-lite/build.sh`): https://github.com/farimarwat/YoutubeDl-Boom
- FFmpeg releases: https://ffmpeg.org/releases/
- aria2 source: https://github.com/aria2/aria2

## Trademark & Disclaimer
- **YouTube** is a trademark of Google LLC. Melody is an independent open-source project and is not affiliated with, endorsed by, or sponsored by YouTube or Google LLC.
- **Telegram** is a trademark of Telegram FZ-LLC. **GitHub** is a trademark of GitHub, Inc.
- Melody is intended strictly for personal use with content you own or have permission to download. Please respect creators' rights and applicable platform terms.
