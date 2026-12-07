<p align="center">
  <strong>English</strong> | <a href="./README_zh-CN.md">简体中文</a>
</p>

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/featureGraphic.png" width="1895" alt="Backtalk Header">
</p>

# <p align="center">Backtalk (Personal Fork) 🗨️</p>

<p align="center">
  <img src="https://img.shields.io/badge/Kotlin-2.4+-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin">
  <img src="https://img.shields.io/badge/Jetpack%20Compose-UI-4285F4?logo=android&logoColor=white" alt="Jetpack Compose">
  <img src="https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white" alt="Platform">
  <img src="https://img.shields.io/badge/Min%20SDK-23-green" alt="Min SDK">
  <img src="https://img.shields.io/badge/License-MIT-blue" alt="License">
  <img src="https://img.shields.io/badge/Architecture-MVVM-orange" alt="Architecture">
  <img src="https://img.shields.io/badge/Version-0.4.1--personal.5-informational" alt="Version">
</p>

> [!NOTE]
> **About this Fork**
>
> This repository is a personal fork of [kys0ff/Backtalk](https://github.com/kys0ff/Backtalk) (MIT License) with custom privacy, media, and Threads enhancements. Product design, UX decisions, and on-device testing are carried out by the maintainer, with code changes implemented with AI assistance.
>
> - **Independent Package ID**: Uses `off.kys.backtalk.personal`, so it can be installed alongside the official Backtalk app without conflicts.
> - **Upstream Credit**: All core architecture and original design belong to [kys0ff](https://github.com/kys0ff). Please consider supporting the original project on [Liberapay](https://liberapay.com/kys0ff).

**Backtalk** is a private, local-first self-chat notes app built with **Kotlin** and **Jetpack Compose**. It gives you a familiar chat interface to talk to yourself—reply, reflect, and organize your thoughts—while keeping all data strictly on your device.

> *Backtalk — because sometimes the most important conversation is the one where you talk back to yourself.*

---

## Customizations in This Fork

- **Watch-Your-Back Privacy Mode (Shoulder-Surf Protection)**
  - Quick eye toggle in the chat top bar, Threads top bar, and **Settings → Privacy & Security**.
  - **Text scrambling**: Scrambles displayed message text (including replies and pinned previews) into deterministic symbols, letters, and emojis. Tap any bubble once to reveal the original text, tap again to re-scramble, or leave it untouched for **10 seconds** to auto-revert.
  - **Media blur**: Blurs image and video thumbnails (native Gaussian blur on Android 12+ with an opaque privacy mask fallback on older versions). Tap once to unblur, tap a second time to open fullscreen preview/playback; auto-reblurs after **10 seconds** of inactivity.
- **Native Threads View & Nested Comments**
  - Built-in Meta Threads-style feed accessible directly from the top menu: every standalone message appears as its own post, and only explicit replies join its comments.
  - Supports **arbitrarily nested comments** (replying to replies) rendered in branch-preserving order, drilling into any comment as a focused thread with an outlined parent quote box, and replying directly inside a thread.
  - Main chat bubbles show a clickable reply-count badge to jump straight into that thread, and replies to deleted messages display an *"Original message deleted"* placeholder instead of disappearing silently.
- **Voice Recording UX Fix**
  - Fixes the upstream microphone button tap/hold gesture issue: **tap once to start recording, tap again to finish & preview, or slide left while recording to cancel** (releasing before the threshold snaps back and keeps recording). Includes defensive error handling for `MediaRecorder`.
- **Full Video Support & Camera Captions**
  - Gallery picker supports both images and videos with first-frame thumbnails and duration badges.
  - Built-in camera adds a **Photo / Video** mode switcher (`CameraX VideoCapture`) and places a matching caption input bar below the Retake / Send buttons on the review screen.
  - Native fullscreen video player with play/pause and seek bar; videos are stored locally in original quality and included in `.bkt` backups.
- **Selected Photos & Zero-Permission Gallery Access**
  - Full support for Android 14+ **"Select photos and videos"** partial access, including a top **"Manage"** banner in the media sheet to add/adjust authorized items anytime.
  - Works even with **zero gallery permissions** via Android's system Photo Picker (`PickMultipleVisualMedia`) while keeping the built-in camera tile and caption bar.
  - Added a **Photos & videos access** status shortcut in **Settings → Privacy & Security**.
- **UI & Localization Polish**
  - Compact **Telegram-style link preview cards** (left accent bar + site/title/description on the left, 56dp rounded thumbnail on the right).
  - Markdown rendering enabled across **pinned message bar, pinned list dialog, reply header, and Threads**.
  - Simplified Chinese (`zh-CN`) locale tag fix and compact `B / I / U / S / M` formatting toolbar letters.

---

## Philosophy

Backtalk follows three core principles (see [PHILOSOPHY.md](./PHILOSOPHY.md)):

- **The Immutable Timeline**: A single, continuous chronological stream with a 1-hour edit/delete window.
- **Lightweight & Fast**: Optimized for near-zero capture latency.
- **Local-First Privacy**: Your data stays on your device—no cloud, no telemetry, no trackers.

---

## Screenshots (Upstream)

|                                                                                                          |                                                                                                          |
|:--------------------------------------------------------------------------------------------------------:|:--------------------------------------------------------------------------------------------------------:|
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="360" alt="Screenshot 1"> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="360" alt="Screenshot 2"> |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="360" alt="Screenshot 3"> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="360" alt="Screenshot 4"> |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5.png" width="360" alt="Screenshot 5"> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/6.png" width="360" alt="Screenshot 6"> |

---

## Tech Stack

- **UI Framework**: [Jetpack Compose](https://developer.android.com/jetpack/compose) with Material 3
- **Navigation**: [Voyager](https://voyager.adriel.cafe/)
- **Dependency Injection**: [Koin](https://insert-koin.io/)
- **Database**: [Room](https://developer.android.com/training/data-storage/room)
- **Camera**: [CameraX](https://developer.android.com/training/camerax) (`camera2`, `lifecycle`, `video`, `view`)
- **Background Work**: [WorkManager](https://developer.android.com/topic/libraries/architecture/workmanager)
- **Architecture**: Clean MVVM

---

## Getting Started

### Building from Source

1. **Clone this repository**:
   ```bash
   git clone https://github.com/moa868/Backtalk.git
   cd Backtalk
   ```
2. **Optional Release Signing** (never commit your keystore or passwords):
   Add your keystore properties to the gitignored `local.properties` file:
   ```properties
   release.storeFile=../your-keystore.jks
   release.storePassword=your_store_password
   release.keyAlias=your_key_alias
   release.keyPassword=your_key_password
   ```
3. **Build & Run**:
   Open in Android Studio (Ladybug or newer) or run:
   ```bash
   ./gradlew :app:assembleFdroidRelease
   ```

---

## License

Backtalk is licensed under the **MIT License**. See [LICENSE](./LICENSE) for details.

Original work Copyright © 2026 **kys0ff**.
