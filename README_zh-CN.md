<p align="center">
  <a href="./README.md">English</a> | <strong>简体中文</strong>
</p>

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/featureGraphic.png" width="1895" alt="Backtalk Header">
</p>

# <p align="center">Backtalk（个人定制版）🗨️</p>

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
> **关于本仓库**
>
> 本仓库是基于开源项目 [kys0ff/Backtalk](https://github.com/kys0ff/Backtalk)（MIT 许可证）的个人定制修改版。需求规划、交互取舍与真机测试由维护者完成，代码修改由 AI 辅助实现。
>
> - **独立包名不冲突**：包名为 `off.kys.backtalk.personal`，可与官方版 Backtalk 同时安装在同一台手机上，互不覆盖。
> - **致谢原作者**：核心架构与原版设计均归原作者 [kys0ff](https://github.com/kys0ff) 所有，欢迎通过 [Liberapay](https://liberapay.com/kys0ff) 支持原项目。

**Backtalk** 是一款基于 **Kotlin** 和 **Jetpack Compose** 打造的本地优先“和自己聊天”笔记应用。它让你像发消息一样把日常想法、碎碎念、语音、图片和视频发给自己，所有数据完全保存在本地设备，无云端、无追踪。

> *Backtalk —— 因为有时候，最重要的对话是与自己的对话。*

---

## 本分支定制功能

- **背后注意模式（防窥伪装）**
  - 主聊天顶栏、Threads 顶栏及 **设置 → 隐私与安全** 均提供一键开关，状态持久化同步。
  - **文字乱码伪装**：开启后，所有消息文字（含置顶条、置顶列表和引用预览）默认伪装为奇怪符号、字母与 Emoji；**点击单条气泡查看原样，再点一次切回乱码，10 秒无操作自动恢复乱码**。
  - **图片/视频封面模糊防窥**：开启后，图片与视频缩略图默认处于模糊遮罩状态（Android 12+ 使用原生高斯模糊，旧版系统自动降级为高不透明度遮罩）；**点一次变清晰，清晰状态下再点一次查看大图或全屏播放视频，10 秒不碰自动恢复模糊**。
- **原生 Threads 视图与嵌套评论**
  - 主界面右上角菜单内置 **Threads** 入口，还原 Meta Threads 风格的推文信息流排版：每条独立消息展示为一条推文，仅显式引用的回复归入评论区。
  - 支持**多级嵌套评论**（可以引用“引用别的信息的信息”），按分支层级展示并支持钻取单条评论查看上下文引用框，详情页底部支持直接回复任意评论。
  - 主聊天时间线气泡底部新增可点击的评论数徽标直达对话串；原父消息被删除时显示斜体 **「原消息已删除」** 占位条，不再静默消失。
- **语音录音交互修复**
  - 修复原版麦克风按钮单击/原地长按无法启动录音的问题，改为：**点一下开始录音 → 再点一下完成并试听发送 → 录音中向左滑动取消**（滑不够距离松手继续录音不误触），并补充 `MediaRecorder` 异常保护。
- **视频全链路支持 & 拍照附文字**
  - 相册选择器同时支持图片与视频（带首帧缩略图与时长角标），支持图片/视频混选上滑配文。
  - 内置相机接入 `CameraX VideoCapture`，支持 **「拍照 / 录像」** 切换；拍照与录像确认页的「重拍 / 发送」按钮下方新增与选图同款样式的配文输入框。
  - 内置原生全屏视频播放器（支持播放/暂停与进度条拖动），视频原画质保存在本地并随 `.bkt` 完整备份。
- **相册精细隐私权限（仅允许访问所选照片和视频）**
  - 完整适配 Android 14+ **「仅允许访问所选的照片和视频」** 局部授权，自定义相册弹窗顶部提供 **「管理」** 按钮随时增减授权照片。
  - 即使**完全拒绝相册权限**，也可在弹窗内通过 Android 系统安全选择器（`PickMultipleVisualMedia`）按次选图/视频，并继续使用内置实时相机和配文发送。
  - 在 **设置 → 隐私与安全** 新增 **「照片和视频访问权限」** 状态项，点击直达系统权限页随时调整。
- **界面细节与中文体验优化**
  - 链接预览重构为 **Telegram 风格紧凑横排卡片**（左侧竖条 + 站点/标题/简介 + 右侧 56dp 圆角缩略图），不再拉成占半屏的大横幅。
  - 置顶条、置顶列表弹窗、回复预览条与 Threads 正文全面接入 **Markdown 渲染**，不再裸露 `**...**` 等符号。
  - 简体中文下格式工具栏恢复简洁的 **`B / I / U / S / M`** 字母，并修复应用内切换简体中文的 `zh-CN` 语言标签。

---

## 设计理念

本项目延续 Backtalk 的三项核心原则（详见 [PHILOSOPHY.md](./PHILOSOPHY.md)）：

- **不可变时间线**：所有记录汇聚于一条按时间推进的连续流中，默认保留 1 小时编辑/删除窗口。
- **轻量与迅捷**：打开即写，尽量降低记录想法的阻力。
- **本地优先隐私**：数据完全属于你的设备，零服务器、零埋点、支持加密备份。

---

## 界面预览（原版）

|                                                                                                          |                                                                                                          |
|:--------------------------------------------------------------------------------------------------------:|:--------------------------------------------------------------------------------------------------------:|
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="360" alt="Screenshot 1"> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="360" alt="Screenshot 2"> |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="360" alt="Screenshot 3"> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="360" alt="Screenshot 4"> |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5.png" width="360" alt="Screenshot 5"> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/6.png" width="360" alt="Screenshot 6"> |

---

## 技术栈

- **UI 框架**：[Jetpack Compose](https://developer.android.com/jetpack/compose) + Material 3
- **导航**：[Voyager](https://voyager.adriel.cafe/)
- **依赖注入**：[Koin](https://insert-koin.io/)
- **本地数据库**：[Room](https://developer.android.com/training/data-storage/room)
- **相机与录像**：[CameraX](https://developer.android.com/training/camerax)（`camera2`、`lifecycle`、`video`、`view`）
- **后台任务**：[WorkManager](https://developer.android.com/topic/libraries/architecture/workmanager)
- **架构**：MVVM

---

## 从源码构建

1. **克隆仓库**：
   ```bash
   git clone https://github.com/moa868/Backtalk.git
   cd Backtalk
   ```
2. **可选：配置本地 Release 签名**（请勿将密钥或口令提交到 Git）：
   在被 `.gitignore` 忽略的 `local.properties` 中添加：
   ```properties
   release.storeFile=../your-keystore.jks
   release.storePassword=your_store_password
   release.keyAlias=your_key_alias
   release.keyPassword=your_key_password
   ```
3. **编译打包**：
   使用 Android Studio（Ladybug 及以上）打开项目，或直接运行：
   ```bash
   ./gradlew :app:assembleFdroidRelease
   ```

---

## 开源协议

Backtalk 基于 **MIT License** 开源，详见 [LICENSE](./LICENSE)。

原项目版权归属 Copyright © 2026 **kys0ff**。
