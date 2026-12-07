> [!NOTE]
> **关于本仓库 / About this Fork**
>
> 本仓库是基于开源项目 [kys0ff/Backtalk](https://github.com/kys0ff/Backtalk)（MIT License）的个人定制修改版。需求定义与真机测试由仓库维护者完成，代码改动由 AI 辅助实现。
>
> This is a personal fork of [kys0ff/Backtalk](https://github.com/kys0ff/Backtalk) (MIT License) with custom privacy, media, and Threads improvements, designed by the maintainer and implemented with AI assistance.
>
> - **包名隔离**：使用独立包名 `off.kys.backtalk.personal`，可与官方版 Backtalk 同时安装互不冲突。
> - **主要定制内容**：
>   - **背后注意模式（防窥伪装）**：主聊天顶栏、Threads 顶栏及「设置 → 隐私与安全」一键开关；文字消息（含置顶与引用）默认伪装为符号/字母/Emoji，点击单条气泡查看原样、再点切回乱码，10 秒无操作自动恢复；图片与视频封面默认高斯模糊防窥，点一次变清晰、再点查看大图/播放视频，10 秒无操作自动恢复模糊。
>   - **原生 Threads 视图与嵌套评论**：内置 Meta Threads 风格信息流（每条独立消息为推文，仅显式回复归入评论），支持多级嵌套回复与钻取查看，主时间线气泡新增评论数徽标直达，父消息删除后显示「原消息已删除」占位提示。
>   - **语音录音交互修复**：修复原版麦克风单击/长按无法启动录音的问题，改为「点击开始录音、再点完成、录音中左滑取消」，并补齐录音异常保护。
>   - **视频全链路支持 & 拍照配文**：相册同时支持选图与选视频、内置相机支持「拍照 / 录像」切换并在确认页提供同款配文输入框、内置原生全屏视频播放器与首帧封面缓存。
>   - **相册精细隐私权限**：完整适配 Android 14+「仅允许访问所选的照片和视频」（带顶部「管理」按钮随时增减），并支持零相册权限下通过系统安全选择器选图/视频配文发送。
>   - **界面细节打磨**：链接预览改为 Telegram 风格紧凑横排卡片；置顶条/置顶弹窗/回复条/Threads 统一渲染 Markdown；简体中文下格式工具栏恢复简洁 `B / I / U / S / M` 字母并修复 `zh-CN` 语言标签。
> - **本地签名构建**：如需构建签名 Release 包，请在被 `.gitignore` 忽略的 `local.properties` 中配置 `release.storeFile` / `release.storePassword` / `release.keyAlias` / `release.keyPassword`（仓库内不包含任何密钥与密码）。

---

> [!TIP]
> **Enjoying the app?** Give it a **Star** to show your support!
>
> `[ ★ Star ]` ➔ `[ 🌟 Starred ]`

---

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/featureGraphic.png" width="1895" alt="Backtalk Header">
</p>

# <p align="center">Backtalk 🗨️</p>

<p align="center">
  <img src="https://img.shields.io/badge/Kotlin-1.9+-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin">
  <img src="https://img.shields.io/badge/Jetpack%20Compose-UI-4285F4?logo=android&logoColor=white" alt="Jetpack Compose">
  <img src="https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white" alt="Platform">
  <img src="https://img.shields.io/badge/Min%20SDK-23-green" alt="Min SDK">
  <img src="https://img.shields.io/badge/License-MIT-blue" alt="License">
  <img src="https://img.shields.io/badge/Architecture-MVVM-orange" alt="Architecture">
  <img src="https://img.shields.io/badge/Version-0.4.1-informational" alt="Version">
  <a href="https://liberapay.com/kys0ff"><img src="https://img.shields.io/badge/Liberapay-Support%20me-F6C915" alt="Liberapay"></a>
</p>

**Backtalk** is a private, self-chat notes app built with **Kotlin** and **Jetpack Compose**. It
provides a familiar chat interface to talk to yourself—reply, reflect, and organize your
thoughts—with a strong focus on privacy and simplicity.

> *Backtalk — because sometimes the most important conversation is the one where you talk back to
yourself.*

---

## Philosophy

Backtalk is guided by a strict set of architectural principles to ensure it remains a fast, private, and focused sanctuary for raw thought. 

- **The Immutable Timeline**: A single, continuous stream. No folders, no fragments.
- **Lightweight & Fast**: Optimized for near-zero capture latency.
- **Local-First Privacy**: Your data belongs to your hardware, period.

Read the full [Backtalk Philosophy](./PHILOSOPHY.md) to learn more about why we build the way we do.

---

## Screenshots

|                                                                                                          |                                                                                                          |
|:--------------------------------------------------------------------------------------------------------:|:--------------------------------------------------------------------------------------------------------:|
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="360" alt="Screenshot 1"> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="360" alt="Screenshot 2"> |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="360" alt="Screenshot 3"> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="360" alt="Screenshot 4"> |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5.png" width="360" alt="Screenshot 5"> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/6.png" width="360" alt="Screenshot 6"> |

---

## Features

- **Media Support**: Attach images from your gallery or capture them directly with the built-in camera.
- **Message Pinning**: Keep important notes at the top for easy access.
- **Hashtags & Reminders**: Organize your thoughts with tags and never forget a note with reminders.
- **Self-Chat Interface**: Write messages and reply to yourself in a familiar layout.
- **Threaded Conversations**: Easily organize replies to specific thoughts.
- **Biometric Security**: Protect your notes with fingerprint or face unlock.
- **Secure Backups**: Periodic automatic backups with encryption support.
- **Material 3 Design**: Modern, clean UI that adapts to your device.
- **Offline-First**: All data stays on your device, no internet required.
- **Intuitive Gestures**: Swipe to edit or reply to messages for a seamless flow.

## Recent Changes (v0.4.1)

- **Search Enhancement**: Implemented debouncing and improved cursor handling for a smoother search experience.
- **Rich Formatting**: Added clipboard actions and Markdown escaping support directly in the input bar.
- **Streak Tracking**: Overhauled Statistics UI with a new "Best Streak" metric to track your journaling habits.
- **Reliability**: Optimized backup operations on background threads and fixed onboarding crashes.
- **Permissions**: Improved microphone permission flow for seamless voice note recording.

See the full [CHANGELOG.md](./CHANGELOG.md) for more details.

---

## Tech Stack

- **UI Framework**: [Jetpack Compose](https://developer.android.com/jetpack/compose) with Material3.
- **Navigation**: [Voyager](https://voyager.adriel.cafe/) for multiplatform-friendly navigation.
- **Dependency Injection**: [Koin](https://insert-koin.io/) for lightweight DI.
- **Database**: [Room](https://developer.android.com/training/data-storage/room) for local
  persistence.
- **Background Work**: [WorkManager](https://developer.android.com/topic/libraries/architecture/workmanager) for
  periodic backups.
- **Architecture**: Clean MVVM architecture.

---

## Getting Started

### Download

<a href="https://f-droid.org/en/packages/off.kys.backtalk">
  <img src="https://fdroid.gitlab.io/artwork/badge/get-it-on.png" alt="Get it on F-Droid" height="80">
</a>

You can also find the latest APKs on the [Releases](../../releases/latest) page.

### Building from Source

1. **Clone the repository**:
   ```bash
   git clone https://github.com/kys0ff/Backtalk.git
   cd Backtalk
   ```
2. **Open in Android Studio**: Use Android Studio Ladybug or newer for the best experience.
3. **Run**: Sync Gradle and deploy to your device or emulator.

---

## Privacy & Security

Backtalk is built on the principle of **Privacy by Design**:

- **Local Only**: Your notes never leave your device unless you manually export/sync them.
- **No Analytics**: We don't track you. No telemetry, no logs, no trackers.
- **Encryption**: Manual and automatic exports can be encrypted for extra security.

---

## Contributing

Contributions are welcome! If you'd like to improve Backtalk:

1. Fork the repository.
2. Create a feature branch (`git checkout -b feature/amazing-feature`).
3. Commit your changes (`git commit -m 'Add some amazing feature'`).
4. Push to the branch (`git push origin feature/amazing-feature`).
5. Open a Pull Request.

---

## Support Development

If you find Backtalk useful, consider supporting its development
via [Liberapay](https://liberapay.com/kys0ff). Every contribution helps keep the project alive and
open source!

## License

Backtalk is licensed under the **MIT License**. See the [LICENSE](./LICENSE) file for more
information.

Copyright © 2026 **kys0ff**
