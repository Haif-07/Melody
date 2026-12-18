# Melody

Melody 是一款基于 Kotlin、Jetpack Compose、Compose Miuix 和 AndroidX Media3 的 Android 多源音乐播放器。目前仅使用英文名称 **Melody**，暂未设定中文名。

支持 MusicFree 在线音源、LISTEN.moe 电台、WebDAV 云端曲库与本地音乐，围绕曲库管理、播放体验和个性化界面持续改进。

![Android](https://img.shields.io/badge/Android-13%2B-3DDC84?logo=android) ![Kotlin](https://img.shields.io/badge/Kotlin-purple?logo=kotlin) ![License](https://img.shields.io/badge/License-AGPL--3.0-blue)

## 界面预览

以下为 Melody 2.6.9 的真机截图。

### 首页与曲库

<table>
  <tr>
    <th>首页 · 猜你想听</th>
    <th>曲库 · 专辑架</th>
  </tr>
  <tr>
    <td><img src="assets/screenshots/home.jpg" width="360" alt="Melody 首页，展示猜你想听推荐卡片与悬浮播放栏"></td>
    <td><img src="assets/screenshots/library.jpg" width="360" alt="Melody 曲库，展示立体专辑架、封面倒影与最近播放"></td>
  </tr>
</table>

### 横屏专辑架

<img src="assets/screenshots/album-shelf.jpg" width="900" alt="Melody 横屏专辑架，展示立体封面、唱片侧面与倒影">

### 专辑曲目

<img src="assets/screenshots/album-details.jpg" width="900" alt="Melody 横屏专辑展开页，左侧展示专辑封面与当前歌曲，右侧展示曲目列表">

### 播放与听歌统计

<table>
  <tr>
    <th>沉浸播放</th>
    <th>个人 · 听歌统计</th>
  </tr>
  <tr>
    <td><img src="assets/screenshots/player.jpg" width="360" alt="Melody 沉浸播放页，封面边缘色彩延伸到背景与播放控制区"></td>
    <td><img src="assets/screenshots/profile.jpg" width="360" alt="Melody 个人页，展示累计听歌时长、播放次数与最近七天统计"></td>
  </tr>
</table>

## 项目来源

本项目 fork 自 [misaka10902/Megurine](https://github.com/misaka10902/Megurine)（原项目名称：寻音）。感谢原作者及上游贡献者提供的播放器基础、音源接入、歌词功能和界面实现。

Melody 在上游基础上独立维护，已对界面样式、导航、曲库与音源管理等进行调整。本仓库的界面和后续规划以 Melody 为准，问题反馈与更新请使用本仓库渠道。

- 当前仓库：[Haif-07/Melody](https://github.com/Haif-07/Melody)
- 上游仓库：[misaka10902/Megurine](https://github.com/misaka10902/Megurine)
- 问题反馈：[Issues](https://github.com/Haif-07/Melody/issues)
- 代码贡献：[Pull Requests](https://github.com/Haif-07/Melody/pulls)

## 功能

### 在线音乐与电台

- 导入、管理与排序 MusicFree 音源插件，搜索歌曲并切换音源。
- 网易云歌手、专辑与歌单元数据匹配，以及歌单搜索与导入。
- 歌词、翻译、逐字歌词与封面匹配。
- LISTEN.moe 在线电台及歌曲信息展示。
- 歌曲下载、收藏、播放历史与播放队列。
- 音源可用性测试、异常地址校验与有次数限制的播放失败恢复。
- 推荐卡片刷新时同步分页数量、歌曲内容与卡片标识，避免歌曲列表缩短或清空引起越界闪退。

本项目不内置第三方音源接口，暂不支持 LX Music 音源。请自行导入可信的 MusicFree 插件；插件兼容性与服务可用性由具体音源决定。

### 曲库与数据管理

- 本地音乐扫描、WebDAV 云端歌曲播放与离线缓存。
- 歌单管理、收藏歌手、保存专辑与曲库展示自定义。
- 曲库和个人页支持拖动调整模块顺序、隐藏模块；歌单卡片顺序会保存，最爱歌曲保留独立身份。
- 专辑架右侧支持进入横屏全屏展示，放大立体封面、唱片侧面与倒影；点击封面可展开曲目列表并播放，返回后恢复原来的屏幕方向，兼容锁定旋转的设备。
- 本地数据导出与恢复、WebDAV 云端备份。
- 缓存管理与隐藏歌曲、文件夹管理。

### 播放与界面

- 深浅色主题、动态取色、壁纸与高级材质设置。
- 沉浸封面、多种播放背景与歌词排版设置；沉浸背景沿封面实际上下边缘取色，保留浅色与深色封面的明暗特点。
- 手机与大屏布局、底部导航与侧边导航。
- 个人页展示实际听歌时长、播放次数、最近七天趋势及常听歌曲与艺人；歌曲榜展示播放次数前 10 首，艺人榜展示听歌时长前 5 位，设置入口位于个人页右上角。
- 后台播放、系统媒体控制、均衡器与播放设备切换。
- 部分小米澎湃 OS 系统能力适配。
- 跳转至外部播放器、歌词工具与音频标签工具。

听歌统计从 2.6.0 开始在本机记录，不推算此前的听歌时长。暂停和缓冲不计入时长，实际播放满 30 秒记为一次播放。

部分系统能力依赖设备和系统版本，不同设备上的体验可能有所差异。

## 运行要求

- Android 13（API 33）及以上。
- 当前 APK 仅提供 `arm64-v8a` 架构。
- 通知权限用于播放通知；读取本地曲库时需要“音乐和音频”权限。
- 在线音源、电台与 WebDAV 服务需要网络连接。

## 下载与构建

下载入口：[最新正式版](https://github.com/Haif-07/Melody/releases/latest) · [全部发行版本](https://github.com/Haif-07/Melody/releases)。

当前正式版为 **2.6.9（80）**，提供签名的 `arm64-v8a` APK；同一应用签名下可覆盖安装并保留数据。

构建需要 JDK 21 与 Android SDK；SDK 版本及依赖以仓库内 Gradle 配置为准。在 Android Studio 中打开项目，并配置本机 SDK 路径。

```bash
git clone https://github.com/Haif-07/Melody.git
cd Melody

# Debug
bash ./gradlew :app:assembleDebug

# 单元测试
bash ./gradlew :app:testDebugUnitTest

# Release：需先配置本地签名文件
bash ./gradlew :app:assembleRelease
```

产物路径：

```text
app/build/outputs/apk/debug/app-debug.apk
app/build/outputs/apk/release/app-release.apk
```

Release 已启用 R8 代码优化、混淆和资源压缩，关闭调试开关与 Compose 诊断标记；仅打包 `arm64-v8a`，不包含 Debug 的 UI 工具依赖。

Release 签名使用本地 `signing/release.properties`，配置项为 `storeFile`、`storePassword`、`keyAlias` 和 `keyPassword`；也可通过 `MELODY_KEYSTORE_PASSWORD`、`MELODY_KEY_ALIAS` 和 `MELODY_KEY_PASSWORD` 环境变量提供签名凭据。默认密钥路径为 `signing/melody-release.jks`。整个 `signing/` 目录已加入 Git 忽略规则，密钥和密码不应提交到仓库。

### 应用标识与数据目录

应用显示名称和 Gradle 项目名称均为 Melody，正式版应用 ID 和代码命名空间为 `moe.melody.music`，测试版应用 ID 为 `moe.melody.music.debug`，显示名称为“Melody（测试）”。

备份、更新文件及封面保存目录均使用 Melody 名称，备份格式标识为 `melody-backup`。WebDAV 曲库和备份使用服务器根目录下的 `Melody` 文件夹。本项目使用独立的应用身份，不迁移旧版应用的数据。

## 后续完善方向

- 补充深色主题、更多大屏布局与歌词界面截图。
- 完善首次使用引导，说明音源导入、权限和 WebDAV 配置。
- 补充音源兼容性说明与便于反馈的诊断信息。
- 增加播放、音源切换、备份恢复等关键流程的验证。
- 完善自动构建、发行说明与签名配置管理。

## 开源许可与使用说明

本项目沿用上游的 **AGPL-3.0** 协议，完整条款见 [LICENSE](./LICENSE)。上游作者及各依赖项目的版权与许可声明应予保留，依赖组件遵循各自的开源协议。

Melody 为免费开源软件。本项目不提供音乐内容，不内置第三方音源服务；使用插件及在线服务时，请遵守相关服务条款，并尊重音乐作品的版权。

## 致谢

- [misaka10902/Megurine](https://github.com/misaka10902/Megurine) — 本项目的 fork 来源，感谢原作者与贡献者。
- [Compose Miuix](https://github.com/compose-miuix-ui/miuix) — 界面组件与材质基础。
- [AndroidX Media3](https://developer.android.com/media/media3) — 音频播放与媒体会话框架。
- [OkHttp](https://github.com/square/okhttp) — 网络请求框架。
- [MusicFree](https://github.com/maotoumao/MusicFree) — 音源插件体系与接入参考。
- [LISTEN.moe](https://listen.moe/) — 在线电台服务。
- [Melox](https://github.com/Inefy-03/Melox) — 部分 UI/UX 与本地音乐处理方案参考。
- [LyricProvider](https://github.com/tomakino/LyricProvider) — 歌词优化方案参考。
- [Lyrico](https://github.com/Replica0110/Lyrico-Plugins) — 歌词插件服务支持。
- [山水有清音 / Sonance](https://github.com/gxslcl/Sonance) — 高级音效方案参考。

同时保留对上游历史版本参考项目的感谢：

- [GD Studio](https://music.gdstudio.org/) — 历史音源服务。
- [Halcyon](https://github.com/Kifranei/Halcyon) — 流光进度条及交互方案参考。
- [Otter Music](https://github.com/DJChanahCJD/otter-music) — API 接入思路参考。
- [Nexio Scheduler](https://github.com/HaoZai000/NexioSchedule) — 上游项目构建早期参考。

感谢所有开源项目作者、贡献者与反馈问题的使用者。
