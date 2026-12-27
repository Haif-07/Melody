# Melody

Melody 是一款开源 Android 音乐播放器，支持本地与 WebDAV 曲库、沉浸播放、歌词显示和听歌统计。

![Android](https://img.shields.io/badge/Android-13%2B-3DDC84?logo=android) ![Kotlin](https://img.shields.io/badge/Kotlin-purple?logo=kotlin) ![License](https://img.shields.io/badge/License-AGPL--3.0-blue)

[问题反馈](https://github.com/Haif-07/Melody/issues)

[下载最新正式版 APK](https://github.com/Haif-07/Melody/releases/latest)

## 界面预览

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

<img src="assets/screenshots/album-details.jpg" width="900" alt="Melody 横屏专辑展开页，左侧展示专辑封面，右侧展示曲目列表">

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

## 功能

- **曲库管理**：本地音乐扫描、WebDAV 播放与离线缓存，歌单、专辑和歌手收藏。
- **专辑架**：立体封面与倒影，使用系统横屏转场，支持横屏浏览、展开曲目和直接播放。
- **沉浸播放**：封面背景、逐字歌词与翻译，支持歌词排版和播放背景设置。
- **听歌记录**：日历足迹、每日听歌高峰与轨迹、周/月/年统计、歌曲排行和常听艺人。
- **音源管理**：支持链接与本地 JS 文件导入、音源测试和播放偏好设置。
- **听歌报告**：月度与年度总结，展示常听专辑、艺人与歌曲、专辑墙，支持 PNG 长图分享。左右箭头切换月度与年度，点击报告开头的日期选择月份或年份。
- **界面自定义**：深浅色主题、动态取色、壁纸和材质，首页与曲库模块可排序、隐藏。
- **播放控制**：后台播放、系统媒体控制、播放队列、均衡器与设备切换。
- **电台与下载**：在线电台、后台歌曲下载队列、下载进度通知与失败重试、播放历史。
- **应用更新**：启动时提醒新版本、应用内检查更新与后台下载安装包，可关闭启动提醒。
- **数据管理**：本地备份与恢复、WebDAV 云端备份、缓存清理。

## 运行要求

- Android 13（API 33）及以上。
- `arm64-v8a` 架构。
- 扫描本地曲库需要“音乐和音频”权限，播放通知需要通知权限。

## 开发与构建

项目使用 JDK 21、Android SDK 37.2 和 Gradle Wrapper。默认版本为 3.2（88）。

发布包使用 `signing/melody-release.jks`，通过 `MELODY_KEYSTORE_PASSWORD`、`MELODY_KEY_PASSWORD` 和 `MELODY_KEY_ALIAS` 配置签名，或在本地提供 `signing/release.properties`。签名资料不提交到仓库。

```sh
./gradlew :app:assembleRelease
```

正式包启用 R8 代码优化与资源裁剪，仅包含 `arm64-v8a`，关闭调试标记和开发测试数据。开发测试开关仅对 Debug 构建生效。

`third_party/miuix-nav` 包含项目使用的 Android 导航源码与局部渲染修复，来源、修改说明和 Apache-2.0 许可证保留在该目录中。

横竖屏专辑架共用基于 Classipod 源码移植的 CoverFlow，保留其透视、缩放、倒影比例和切换动效，并按窗口调整封面大小、居中位置与间距。竖屏保留原有圆角和打开专辑详情的容器展开动画；随机选中的初始专辑位于展示列表中间。正面封面轻微遮住相邻封面，后续侧面专辑的间距略微增加，滑动切换专辑时提供轻微震动反馈。

横屏背景采用封面实际上下边缘颜色的连续渐变，展开时保持封面位置，右侧展示五行曲目，首行与末行文字分别对齐封面上下边缘。当前曲目的文字与播放状态图标固定采用与专辑主色相关的浅色，配合同色系深色边缘提高可读性，颜色不随列表位置变化；播放时图标动态变化。原始源码、修改说明及 BSD-4-Clause 许可证保留在 `third_party/classipod`，许可证与来源说明同时随 APK 分发。

两侧封面的显示范围随屏幕宽度调整。横屏封面采用轻微圆角，展开专辑后隐藏倒影，封面下方不再显示专辑名与歌手信息。

This product includes software developed by Aditya R.

## 项目来源与许可

Melody fork 自 [misaka10902/Megurine](https://github.com/misaka10902/Megurine)（寻音），在上游基础上独立维护。感谢原作者及贡献者。

本项目采用 [AGPL-3.0](./LICENSE) 协议，保留上游与依赖项目的版权及许可声明。

## 致谢

- [Classipod](https://github.com/adeeteya/Classipod) — 横竖屏专辑架的 CoverFlow 实现。
- [Compose Miuix](https://github.com/compose-miuix-ui/miuix) — 界面组件与材质基础。
- [AndroidX Media3](https://developer.android.com/media/media3) — 音频播放与媒体会话框架。
- [OkHttp](https://github.com/square/okhttp) — 网络请求框架。
- [LISTEN.moe](https://listen.moe/) — 在线电台服务。
- [Melox](https://github.com/Inefy-03/Melox) — 部分 UI/UX 与本地音乐处理方案参考。
- [LyricProvider](https://github.com/tomakino/LyricProvider) — 歌词优化方案参考。
- [Lyrico](https://github.com/Replica0110/Lyrico-Plugins) — 歌词插件服务支持。
- [山水有清音 / Sonance](https://github.com/gxslcl/Sonance) — 高级音效方案参考。
- [Halcyon](https://github.com/Kifranei/Halcyon) — 流光进度条及交互方案参考。
- [Nexio Scheduler](https://github.com/HaoZai000/NexioSchedule) — 上游项目构建早期参考。
