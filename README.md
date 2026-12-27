<p align="center">
  <img src="docs/banner.svg" alt="VidSnap: Browse. Detect. Download." width="100%">
</p>

<p align="center">
  <a href="https://github.com/BlazeFTL/VidSnap/releases/latest"><img src="https://img.shields.io/github/v/release/BlazeFTL/VidSnap?style=for-the-badge&color=6a35d9&label=Release" alt="Latest release"></a>
  <a href="https://github.com/BlazeFTL/VidSnap/releases"><img src="https://img.shields.io/github/downloads/BlazeFTL/VidSnap/total?style=for-the-badge&color=6a35d9&label=Downloads" alt="Total downloads"></a>
  <img src="https://img.shields.io/badge/Android-10%2B-3ddc84?style=for-the-badge&logo=android&logoColor=white" alt="Android 10+">
  <a href="https://github.com/BlazeFTL/VidSnap/actions/workflows/build.yml"><img src="https://img.shields.io/github/actions/workflow/status/BlazeFTL/VidSnap/build.yml?style=for-the-badge&label=Build&logo=githubactions&logoColor=white" alt="Build status"></a>
</p>

<p align="center">
  <b>A video-downloading browser for Android with a built-in ad blocker.</b><br>
  Open a page, tap the download button, pick a quality.
</p>

<p align="center">
  <a href="https://github.com/BlazeFTL/VidSnap/releases/latest"><b>Download APK</b></a> ·
  <a href="#screenshots">Screenshots</a> ·
  <a href="#features">Features</a> ·
  <a href="#build">Build</a>
</p>

## Screenshots

<table align="center">
  <tr>
    <td align="center" width="33%"><img src="docs/screenshots/home.png" alt="Home screen"><br><b>Home</b></td>
    <td align="center" width="33%"><img src="docs/screenshots/detect.png" alt="Videos detected on a page"><br><b>Video detection</b></td>
    <td align="center" width="33%"><img src="docs/screenshots/download.png" alt="Download sheet with quality list"><br><b>Quality picker</b></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/menu.png" alt="Browser menu"><br><b>Menu</b></td>
    <td align="center"><img src="docs/screenshots/filters.png" alt="Filter lists"><br><b>Filter lists</b></td>
    <td align="center"><img src="docs/screenshots/settings.png" alt="Settings and themes"><br><b>Settings</b></td>
  </tr>
</table>

## Features

### <img src="docs/icons/download.svg" width="28" align="top" alt=""> Video detection
- Finds MP4, WebM, MOV, M4V, HLS and DASH streams, plus subtitles.
- Shows resolution, size, format and duration.
- Sorts by quality or size and can hide media under 1 MB.

### <img src="docs/icons/engine.svg" width="28" align="top" alt=""> Multiple engines
- VidSnap's own downloader for direct files and streams.
- [NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor) for YouTube.
- [yt-dlp](https://github.com/yt-dlp/yt-dlp) for sites such as Facebook and Instagram, updatable inside the app.

### <img src="docs/icons/speed.svg" width="28" align="top" alt=""> Fast downloads
- 1 to 32 connections per download.
- Up to 5 downloads at once, with pause and resume.
- Custom download folder.

### <img src="docs/icons/play.svg" width="28" align="top" alt=""> Preview first
- Play a stream before downloading it.
- Rename the file before saving.

### <img src="docs/icons/filter.svg" width="28" align="top" alt=""> Ad blocker
- uBlock Origin, EasyList and AdGuard filter lists.
- Add your own lists by URL or from storage.
- On/off switch in the menu and in Settings.

### <img src="docs/icons/shield.svg" width="28" align="top" alt=""> Popup blocker
- Block or allow popups per site.
- Asks before a page opens another app.
- Can be turned off in Settings.

### <img src="docs/icons/tabs.svg" width="28" align="top" alt=""> Browser
- Tabs with pinning, history and bookmarks.
- Long-press links to open, copy or share them.
- Desktop site mode.

### <img src="docs/icons/theme.svg" width="28" align="top" alt=""> Look and updates
- Light Material design with 6 solid and 6 gradient themes.
- Wavy progress indicators.
- In-app update checks: weekly, every 15 days or monthly.

## Install

1. Get the APK from [Releases](https://github.com/BlazeFTL/VidSnap/releases/latest).

| Your device | APK suffix |
|---|---|
| Most phones | `arm64-v8a` |
| Older 32-bit phones | `armeabi-v7a` |
| Emulators, x86 devices | `x86_64` or `x86` |
| Not sure | `universal` |

2. Install it and allow **All files access** so videos can be saved.
3. Let the filter lists download, then start browsing.

## Build

Requires JDK 17, Android SDK 34 and Gradle 8.7.

```bash
git clone https://github.com/BlazeFTL/VidSnap.git
cd VidSnap
gradle assembleRelease -Pabis=arm64-v8a
```

APKs are written to `build/outputs/apk/release/`. Add `-Pshrink=false` to skip R8 and resource shrinking.

With **GitHub Actions**, open **Actions → build → Run workflow**. Options: `release`, `bump` (version) and `shrink`.

## Credits

[NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor) ·
[yt-dlp](https://github.com/yt-dlp/yt-dlp) ·
[youtubedl-android](https://github.com/yausername/youtubedl-android) ·
[FFmpeg](https://ffmpeg.org) ·
[AndroidX Media3](https://github.com/androidx/media) ·
[uBlock Origin](https://github.com/gorhill/uBlock) ·
[EasyList](https://easylist.to) ·
[AdGuard Filters](https://github.com/AdguardTeam/AdguardFilters)

> [!NOTE]
> Download only content you have the right to save, and follow each site's terms.
