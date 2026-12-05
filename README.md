<div align="center">

<img src="docs/icon.png" alt="yt2mp" width="96" height="96">

# yt2mp for Android

**Paste a link, keep the file, on your phone.**
The Android version of [yt2mp](https://github.com/yt2mp/yt2mp): download from YouTube,
Spotify, TikTok, Instagram, X and Twitch, and convert files, with no account and no ads.

[![release](https://img.shields.io/github/v/release/yt2mp/yt2mp?style=flat-square&labelColor=15131a&color=ff4a1c)](https://github.com/yt2mp/yt2mp/releases/latest)
[![license](https://img.shields.io/badge/license-GPL--3.0-ff4a1c?style=flat-square&labelColor=15131a)](LICENSE)
![Android 10+](https://img.shields.io/badge/Android-10%2B-15131a?style=flat-square&logo=android&logoColor=3ddc84)
![Kotlin, Compose](https://img.shields.io/badge/Kotlin-Compose-15131a?style=flat-square&logo=kotlin&logoColor=white)
![arm64-v8a](https://img.shields.io/badge/arm64--v8a-15131a?style=flat-square)

**English** | [Türkçe](README.tr.md) | [Español](README.es.md) | [Português](README.pt-BR.md) | [Русский](README.ru.md)

[Download the APK](https://github.com/yt2mp/yt2mp/releases/latest) | [Desktop app](https://github.com/yt2mp/yt2mp) | [Website](https://yt2mp.onrender.com)

</div>

## Install

1. Download `yt2mp_x.y.z_android.apk` from the **[latest release](https://github.com/yt2mp/yt2mp/releases/latest)**.
2. Open it. Android asks once to allow installs from your browser or files app; allow it.
3. The app updates itself from the same releases page.

Needs Android 10 or newer on a 64-bit ARM phone (almost every phone made in the last few
years). The version number always matches the desktop app.

## What it does

- **Download** from a pasted link. Pick MP3 or a video quality; each shows its size.
- **Open links straight from other apps.** Share a link to yt2mp, or tap a YouTube,
  Spotify, TikTok, Instagram, X or Twitch link and choose yt2mp.
- **Convert** local video, audio and pictures to other formats on the phone.
- **Keeps working with the screen off.** Downloads and conversions run in a foreground
  service with a notification, and a "Saved" notification tells you when a file is ready.
- **AI search** to find a song or video by describing it.
- **Built for thumbs.** Paste/Clear button, 48 dp touch targets, a back button that does
  what you expect, a keyboard that does not cover the field.

## Privacy

No account, no analytics, no tracking. The link you paste goes to the site it belongs to,
the update check asks GitHub for the newest release, and AI search sends only the words
you typed to this project's server (see [`server/`](server/README.md)), which passes them
to Groq and keeps no copy. Downloads and history stay on the phone.

## Build

```bash
./gradlew :app:assembleDebug      # x86_64, for the emulator
./gradlew :app:assembleRelease    # arm64-v8a, needs your own signing key
```

Release builds are aligned with `zipalign -P 16 4` and signed with `apksigner`. The signing
key is never in the repository. `tools/emulator.sh` starts the test emulator.

## License

[GNU General Public License v3.0](LICENSE), same as the desktop app. Bundled through the
[youtubedl-android](https://github.com/yausername/youtubedl-android) library (GPL-3.0):
yt-dlp (Unlicense), FFmpeg (GPL) and Python (PSF).

Security problems: see [SECURITY](.github/SECURITY.md). Everything else:
[issues](https://github.com/yt2mp/yt2mp/issues).
