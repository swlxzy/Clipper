
<div align="center">

# Clipper

**Android YouTube Video Clipper**

Download, preview, and cut YouTube videos directly on your Android device.

[![Android](https://img.shields.io/badge/Platform-Android-green?logo=android)](https://www.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-purple?logo=kotlin)](https://kotlinlang.org/)
[![Min SDK](https://img.shields.io/badge/Min%20SDK-26-orange)](https://developer.android.com/)
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

</div>

---

## Overview

Clipper is an Android application that lets you download and trim YouTube videos directly on your device.

It provides a built-in video preview, flexible trimming controls, multiple resolution options, and background processing. You can quickly cut videos without re-encoding or use precise mode when frame accuracy is required.

## Features

- **Video Information:** Retrieve video title, thumbnail, duration, and available formats.
- **Built-in Preview:** Preview videos through an integrated WebView player.
- **Flexible Trimming:** Set start and end points using the current playback position.
- **Resolution Selection:** Choose available video resolutions, including up to 2160p when supported.
- **Fast Cutting:** Use stream copying to trim videos without re-encoding whenever possible.
- **Precise Mode:** Re-encode videos for more accurate cuts.
- **Background Processing:** Download and process videos using WorkManager.
- **Custom Output Folder:** Save clips to a folder selected through Android's Storage Access Framework.
- **Recent Clips:** Keep track of recently created clips.
- **Cookie Support:** Securely store authentication cookies using Android Keystore and AES-256-GCM encryption.
- **Automatic Updates:** Update yt-dlp from PyPI with SHA-256 verification and staged replacement.
- **Diagnostics:** Access diagnostic information for troubleshooting.
- **Themes:** Support for light, dark, and system themes.
- **Languages:** Turkish and English interface support.

## Screenshots

<!-- Add application screenshots here. -->

## Installation

1. Open the [Releases](https://github.com/swlxzy/Clipper/releases) page.
2. Download the latest APK.
3. Install the APK on your Android device.
4. Open Clipper and start using it.

## Usage

1. Paste a YouTube video URL.
2. Retrieve the video information.
3. Preview the video using the built-in player.
4. Select the desired start and end positions.
5. Choose a resolution.
6. Select the cutting mode.
7. Start processing and wait for the clip to be exported.

## Cutting Modes

| Mode | Description |
|---|---|
| Fast | Uses FFmpeg stream copying when possible. No video re-encoding is required. |
| Precise | Re-encodes the video to provide more accurate cutting positions. |

The fast mode prioritizes processing speed. If stream copying fails, the application attempts alternative encoding methods.

## Settings and Storage

Clipper uses Android's Storage Access Framework (SAF) to let users select an output directory.

Authentication cookies are encrypted before being stored. Temporary decrypted cookie files are removed after processing.

## Technology Stack

| Technology | Purpose |
|---|---|
| Kotlin | Main application language |
| XML | User interface |
| Android Jetpack | Application architecture and components |
| StateFlow | Reactive state management |
| WorkManager | Background processing |
| Chaquopy | Python integration |
| yt-dlp | Video information and downloading |
| yt-dlp-ejs | YouTube extraction support |
| QuickJS-NG | JavaScript runtime |
| FFmpegKit Maintained | Video processing |

## Architecture

The application follows an MVVM-based architecture with Repository and UseCase layers.

- **Presentation:** Activities, UI components, and ViewModels.
- **Domain:** Application logic and UseCases.
- **Data:** Repositories and data sources.
- **Background:** WorkManager-based processing pipeline.
- **Media:** yt-dlp and FFmpeg integration.

## Building from Source

### Requirements

- Android Studio
- JDK 17
- Android SDK
- Python 3.13 support through Chaquopy

### Build

Clone the repository:

```bash
git clone https://github.com/swlxzy/Clipper.git
cd Clipper
```

Build the debug APK:

```bash
./gradlew assembleDebug
```

Run tests:

```bash
./gradlew test
```

The generated APK can be found under:

```text
app/build/outputs/apk/debug/
```

### Release Signing

Release builds use the following GitHub Actions secrets:

| Secret            | Description                     |
| ----------------- | ------------------------------- |
| KEYSTORE_BASE64   | Base64-encoded Android keystore |
| KEYSTORE_PASSWORD | Keystore password               |
| KEY_ALIAS         | Signing key alias               |
| KEY_PASSWORD      | Signing key password            |

Release builds can be triggered through version tags (`v*`) or manually using GitHub Actions.

### Project Structure

```text
Clipper/
├── app/
│   └── src/
│       └── main/
│           ├── java/
│           ├── python/
│           ├── res/
│           └── AndroidManifest.xml
├── .github/
│   └── workflows/
├── gradle/
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

### Limitations

* Video availability and supported formats depend on YouTube and yt-dlp.

* Some videos may require authentication cookies.

* Maximum available resolution depends on the source video.

* Processing speed depends on the device's hardware and selected cutting mode.

### Contributing

Bug reports, suggestions, and contributions are welcome.

If you encounter a problem, please open an issue with relevant details and diagnostic information.

### License

This project is licensed under the MIT License. See the LICENSE file for details.
