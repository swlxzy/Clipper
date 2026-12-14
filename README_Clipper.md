```{=html}
<!--
  Clipper README
  Repository: https://github.com/swlxzy/Clipper
-->
```
::: {align="center"}
# ✂️ Clipper

### Turn YouTube videos into the exact clips you need.

A lightweight, on-device Android app for downloading a selected video
segment and exporting it as an MP4 file.

```{=html}
<p>
```
`<a href="https://github.com/swlxzy/Clipper/releases/latest">`{=html}
`<img src="https://img.shields.io/github/v/release/swlxzy/Clipper?display_name=tag&style=for-the-badge&color=8b1e3f" alt="Latest release">`{=html}
`</a>`{=html}
`<a href="https://github.com/swlxzy/Clipper/blob/main/LICENSE">`{=html}
`<img src="https://img.shields.io/github/license/swlxzy/Clipper?style=for-the-badge&color=8b1e3f" alt="MIT License">`{=html}
`</a>`{=html}
`<img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android 8.0+">`{=html}
`<img src="https://img.shields.io/badge/Kotlin-2.1.0-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin">`{=html}
```{=html}
</p>
```
```{=html}
<p>
```
`<a href="https://github.com/swlxzy/Clipper">`{=html}Source`</a>`{=html}
·
`<a href="https://github.com/swlxzy/Clipper/releases">`{=html}Releases`</a>`{=html}
· `<a href="https://github.com/swlxzy/Clipper/issues">`{=html}Report a
bug`</a>`{=html}
```{=html}
</p>
```
:::

------------------------------------------------------------------------

## 📊 Project snapshot

::: {align="center"}
`<a href="https://octocounts.com/github/swlxzy/Clipper?reportId=8bfb5737f2cfaf9354e690ced78e02be0fdf52d327a1593a776d297007fe5789">`{=html}
`<img src="https://api.octocounts.com/api/reports/8bfb5737f2cfaf9354e690ced78e02be0fdf52d327a1593a776d297007fe5789/badge.svg" alt="Clipper source statistics from OctoCounts">`{=html}
`</a>`{=html}

`<a href="https://github.com/swlxzy/Clipper">`{=html}
`<img src="https://github-readme-stats.vercel.app/api/pin/?username=swlxzy&repo=Clipper&theme=dark&hide_border=true&bg_color=0d1117&title_color=c94b70&icon_color=c94b70" alt="Clipper repository card">`{=html}
`</a>`{=html}
:::

The OctoCounts badge links to the saved report used for this README. The
GitHub repository card links directly to the source repository.

## ✨ Features

-   **YouTube video information** --- paste a video URL to retrieve its
    title, channel, duration and available resolutions.
-   **Built-in preview player** --- preview the video and use the
    current playback position as the clip's start or end point.
-   **Flexible quality selection** --- choose the highest available
    quality (up to 2160p), the lowest available quality, or a specific
    resolution.
-   **Precise time ranges** --- enter start and end timestamps manually,
    then preview either boundary.
-   **Fast and precise cutting modes** --- stream-copy cutting is
    preferred; precise mode can re-encode when needed.
-   **Custom output folder** --- choose where exported clips are saved
    through Android's Storage Access Framework.
-   **Background processing** --- download, cut and export tasks
    continue through Android's foreground work system, with progress
    notifications.
-   **Recent clips** --- see previously created clips and quickly load
    their source video again.
-   **Cookie support** --- optionally import a Netscape-format
    `cookies.txt` file for videos that require an authenticated session.
-   **In-app yt-dlp updates** --- update yt-dlp and yt-dlp-ejs from the
    Settings screen.
-   **Appearance options** --- system, light and dark themes, plus
    language selection in Settings.

## 📲 Download and install

1.  Open the [latest GitHub
    Release](https://github.com/swlxzy/Clipper/releases/latest).
2.  Download the APK asset.
3.  Open the downloaded APK on your Android device and follow the
    installation prompt.

> **Compatibility:** Clipper currently targets **arm64-v8a** devices and
> requires **Android 8.0 (API 26) or newer**. A release may not be
> available while a build is in progress.

## 🚀 How to use Clipper

1.  **Choose an output folder.** On the home screen, tap **Select
    Folder** and grant access to the folder where you want your clips
    saved. You can also change it later in Settings.
2.  **Add a YouTube URL.** Paste a video link into the URL field, or use
    the **Paste** button.
3.  **Fetch video information.** Tap **Get Video Info** and wait for the
    title, duration and available resolutions to load.
4.  **Set the quality.** Pick automatic highest quality, automatic
    lowest quality, or one of the available resolution options. The
    automatic highest option is capped at 2160p.
5.  **Set the clip boundaries.** Enter the start and end times, or play
    the preview and tap **Set from Current Position** for either
    boundary. Use the preview buttons to jump to the selected start or
    near the selected end.
6.  **Choose the cutting mode.** Enable **Precise Cut** if you need a
    more accurate cut and are okay with re-encoding when required.
7.  **Create the clip.** Tap **Create Clip**. You can follow
    preparation, download, cutting and export progress in the app and
    notification.
8.  **Find your result.** When the operation completes, the app shows
    the saved filename. Your recent clips are listed on the home screen.

### A note about the preview player

Some YouTube videos do not allow embedded playback. If the player
reports that embedding is blocked, Clipper can still create a clip when
you provide the start and end times manually.

## ⚙️ Settings

  -----------------------------------------------------------------------
  Setting                             What it does
  ----------------------------------- -----------------------------------
  Theme                               Follows the system, or uses light
                                      or dark mode.

  Language                            System language, Turkish or
                                      English.

  Default quality                     Sets automatic highest, automatic
                                      lowest or manual quality selection.

  Manual target resolution            Choose 2160p, 1440p, 1080p, 720p,
                                      480p or 360p as the manual target.

  Output folder                       Select the destination folder using
                                      Android's folder picker.

  Cookies                             Import, enable, disable or delete a
                                      `cookies.txt` file.

  yt-dlp engine                       View the installed versions and
                                      update yt-dlp / yt-dlp-ejs.

  System diagnostics                  Check QuickJS availability and
                                      hardware encoder status.
  -----------------------------------------------------------------------

### Cookies

Some videos may require an authenticated YouTube session. In that case:

1.  Export a `cookies.txt` file in **Netscape format** using a trusted
    browser extension or tool.
2.  Open **Settings → Cookies**.
3.  Tap **Select / Change cookies.txt** and choose the file.
4.  Enable **Use cookies.txt for downloads**.

Imported cookies are encrypted with Android Keystore (AES-256-GCM)
before being stored locally. Clipper does not print cookie contents to
its logs. Treat exported cookie files as sensitive: anyone who obtains
an active cookie file may be able to access the associated account
session. Delete the imported cookies from Settings when you no longer
need them.

## 🔒 Privacy

Clipper performs video processing on your Android device. The video,
imported cookie file and user data are not uploaded to a
Clipper-operated backend.

An internet connection is required to retrieve YouTube video
information, download video streams, and check or download yt-dlp
updates. Those network requests go to the services needed for these
operations, including YouTube and PyPI. YouTube access remains subject
to YouTube's terms and the rights applicable to the content.

## 🧰 Technology

  -----------------------------------------------------------------------
  Component                           Purpose
  ----------------------------------- -----------------------------------
  Kotlin + Android XML Views          Native Android application and
                                      interface

  Chaquopy 17.2.0 + Python 3.13       Runs the Python-based yt-dlp engine

  yt-dlp 2026.12.12                   YouTube metadata and media
                                      downloads

  yt-dlp-ejs 0.9.0                    YouTube JavaScript challenge
                                      support

  QuickJS-NG 0.18.0                   JavaScript runtime used by yt-dlp

  FFmpegKit Maintained 8.1.9          Media cutting and re-encoding

  WorkManager + Foreground Service    Background processing and progress

  Android Keystore                    Local encryption for imported
                                      cookies

  Storage Access Framework            User-selected output folder
  -----------------------------------------------------------------------

### Technical details

-   **Application ID:** `com.swlxzy.clipper`
-   **Version:** `1.1.0` (`versionCode 4`)
-   **Minimum SDK:** 26 (Android 8.0)
-   **Target SDK:** 35
-   **ABI:** `arm64-v8a`
-   **Java target:** 17
-   **Gradle:** 8.11.1
-   **Android Gradle Plugin:** 8.7.3
-   **Kotlin:** 2.1.0

## 🛠️ Build from source

### Requirements

-   JDK 17
-   Android SDK Platform 35
-   Android NDK `30.0.16248370`
-   Gradle 8.11.1
-   Python 3.13 for the Chaquopy build environment
-   The QuickJS-NG native library (`libqjs.so`) generated by the
    repository's native dependency workflow

### Build with GitHub Actions

The repository includes workflows for native dependencies, tests and APK
builds:

-   **Build & Test** runs on pushes to `main`, pull requests targeting
    `main`, and manual dispatch. It runs unit tests and creates a Debug
    APK.
-   **Signed Release** runs for `v*` tags or manual dispatch. A signed
    release requires the four signing secrets listed below.

To publish a release, configure the signing secrets and push a version
tag, for example:

``` bash
git tag v1.1.0
git push origin v1.1.0
```

### Build locally

After the Android SDK, NDK and QuickJS-NG native library are available:

``` bash
gradle testDebugUnitTest assembleDebug --no-daemon
```

The Debug APK is generated under:

``` text
app/build/outputs/apk/debug/
```

### Release signing

Create a dedicated release keystore on your development machine:

``` bash
keytool -genkeypair -v -keystore clipper-release.jks -alias clipper \
  -keyalg RSA -keysize 2048 -validity 10000

base64 -w 0 clipper-release.jks > keystore.b64.txt
```

Add these repository secrets under **Settings → Secrets and variables →
Actions**:

  Secret                Value
  --------------------- ---------------------------------------
  `KEYSTORE_BASE64`     Base64 contents of `keystore.b64.txt`
  `KEYSTORE_PASSWORD`   Keystore password
  `KEY_ALIAS`           Key alias, for example `clipper`
  `KEY_PASSWORD`        Key password

Keep the keystore private and use the same signing key for every update
intended to install over an existing release. **Never commit the
keystore or its passwords to the repository.** The release workflow
intentionally fails when signing secrets are missing; it does not sign
production releases with the debug key.

## ⚡ Runtime and implementation notes

```{=html}
<details>
```
```{=html}
<summary>
```
`<strong>`{=html}Native runtime, updates and media
processing`</strong>`{=html}
```{=html}
</summary>
```
### Android 10+ executable memory policy

-   QuickJS-NG is packaged as `libqjs.so` under `jniLibs/arm64-v8a` and
    extracted to the native library directory.
-   yt-dlp uses that packaged runtime through its JavaScript runtime
    configuration.
-   yt-dlp and yt-dlp-ejs are Python packages and can be updated
    independently of the APK.

### yt-dlp update process

When **Settings → Update yt-dlp** is selected, Clipper retrieves the
latest compatible wheel metadata from the PyPI JSON API, downloads the
packages over HTTPS, verifies their SHA-256 hashes, stages the update
and checks that yt-dlp can be imported. The active package directory is
replaced atomically; if an update fails, the previous working version is
retained.

### Cutting strategy

Clipper prefers FFmpeg stream-copy mode for fast cuts without
re-encoding. When precise cutting is enabled and required, it attempts
the hardware H.264 MediaCodec encoder and falls back to software
encoding if hardware encoding is unavailable.

```{=html}
</details>
```
## 🐛 Issues and contributions

Found a bug or have an idea? Please [open an
issue](https://github.com/swlxzy/Clipper/issues) with:

-   Your Android version and device architecture.
-   The Clipper version.
-   The steps needed to reproduce the issue.
-   Relevant error details from the app.

Do not attach exported YouTube cookies, passwords, access tokens or
other private account data to an issue.

## ⚖️ License

Clipper is released under the [MIT License](LICENSE).

Clipper is an independent project and is not affiliated with, endorsed
by, or sponsored by YouTube or Google. Use it responsibly and respect
copyright and the terms that apply to the content.

------------------------------------------------------------------------

::: {align="center"}
**Made for the moments worth clipping.** ✂️

`<sub>`{=html}`<a href="https://github.com/swlxzy/Clipper">`{=html}swlxzy/Clipper`</a>`{=html}`</sub>`{=html}
:::
