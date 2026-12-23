# Melody 工作目录遗漏核对

> 历史同步说明：本清单中的遗漏已在本地提交 `f3f068e` 中同步到主目录，该次同步保持 2.6.12（84），保留原有设计草稿和本地 AGENTS.md。下文记录同步前的核对结果；后续 3.0 的整理、构建和发布核对见 `release-3.0-review.md`。

本次只核对文件和代码调用关系，没有修改应用代码、构建、安装、运行测试或操作真机页面。以下“遗漏”指当前主目录没有包含其他工作副本中的对应实现，未据此判断真机效果。

## 工作目录关系

五个目录的 Git HEAD 都是 `6b88123a530aedecae971bab53f1c924bcec8282`；后续功能主要存在于未提交的文件中，单看分支/提交号不能判断是否为同一版本。

| 目录 | 与当前主目录的关系 |
| --- | --- |
| `/Users/ahong/Documents/Melody` | 当前构建目录；刚恢复今日/日历合并和日期详情，其他部分仍有旧实现 |
| `/Users/ahong/.codex/worktrees/5c50/Melody` | 应用源码/配置与本次恢复前主目录一致；现有 6 处差异均来自刚恢复的日历相关代码，没有额外独有功能 |
| `/Users/ahong/.codex/worktrees/1cc6/Melody` | 较早的优化副本，尚为四页记录布局；与最新两个副本有 20 个文件差异 |
| `/Users/ahong/.codex/worktrees/e7c7/Melody` | 当前核对的应用源码、测试源码、构建配置和版本文档，与 d8b6 相同 |
| `/Users/ahong/.codex/worktrees/d8b6/Melody` | 与 e7c7 相同，可作为已有改动的同步参考；不代表这些改动已经远程发布 |

主目录与 d8b6 共 **86 个文件有差异**：70 个应用代码/资源文件、11 个现有测试源码、2 个构建配置、3 个版本文档/忽略规则。差异中包含新增、替换、旧文件清理、导入整理及本次修复的兼容调整，不能等同于 86 项功能遗漏。

计数排除了构建输出、缓存、签名资料、APK、设计草稿和截图。第三方导航源码也参与比较，没有发现额外版本差异。

## 确认未同步的功能与修复

| 内容 | 主目录现状 | 工作副本中已有的改动 | 关键文件 |
| --- | --- | --- | --- |
| 报告 PNG 分享 | 报告页没有“分享图片”按钮；旧导出类未接入当前页面 | 报告底部分享按钮、按需预加载封面、捕获整段报告、后台生成 PNG、顶部留白与 FileProvider 共享路径 | `ProfileMonthlyReport.kt`、`ProfileReportShare.kt`、`ReportImageShare.kt`、`file_paths.xml` |
| 专辑墙新版布局 | 使用 13 张一组的方格跨度布局，单独间距与圆角 | 25 张一组、按列安排不同高度、错落接缝、统一圆角外框及轻阴影；保留列表滚动位置 | `ProfileMonthlyReport.kt` |
| 返回箭头和状态栏共用取色 | 部分详情仍使用固定深色圆底/独立状态栏处理 | 根据当前滚动位置、箭头实际区域和状态栏两侧共同判断黑白颜色；考虑原有封面渐变/玻璃背景，增加临界缓冲与页面归属协调 | `ArtworkTopBarContrast.kt`、`ScrollingArtworkTopBarContrast.kt`、`StatusBarAppearance.kt`、`DetailScreens.kt`、`TopBarIcons.kt`、`MainActivity.kt`、`HyperPlayerPage.kt` |
| 封面取色一致性与返回闪色相关处理 | 不同页面仍分别重复取色；专辑封面回退优先级有旧逻辑 | 96×96 统一采样、每图独立取色缓存、当前封面切换重置、收藏专辑封面优先、艺人头像/颜色保留和短期重试 | `AlbumArtworkTheme.kt`、`AlbumArtworkSample.kt`、`ArtworkColorCache.kt`、`ArtistArtworkColorCache.kt`、`MusicDetailComponents.kt`、`ProfileReportCards.kt` |
| 曲库处理开销 | 过滤/排序/分组在组合逻辑内执行；首次进入会触发额外淡出 | 后台预处理与按快照身份缓存、按需文件夹整理、首次进入不额外闪烁、减少相邻页预组合和重复行分组 | `LibraryContentData.kt`、`LibraryScreen.kt` |
| 云端歌曲标签更新 | 每处理一首歌复制整张列表并发布 | 直接更新工作副本，按 16 项或 250ms 批量发布，增加取消检查 | `WebDavApi.kt` |
| 同图并发及缓存清理 | 旧锁可能在等待者仍存在时移除；清理中的旧请求仍可回填 | 等待者计数锁、缓存代次检查、普通/固定图片缓存互相复用、共享取色缓存清理 | `KeyedMutex.kt`、`CoverImage.kt`、`LruCacheMap.kt`、`AppCache.kt` |
| 统计查询和专辑分组 | 上期对比仍读取整期详情；日历每日封面与报告专辑分组不是同一逻辑 | 仅查比较总数、按页面计算风格/专辑、日历复用已解析歌曲并共用统计分组；完整性检查改用差值绝对值 | `ListeningStatsStore.kt`、`ListeningPeriod.kt`、`ProfileScreen.kt` |
| 音乐源切换及请求取消 | 推荐歌单加载状态不完整监听当前源；普通 runCatching 会吞掉取消 | 共用推荐/榜单状态、切源后重载、失败重试、取消检查，避免旧请求写回；共用顶部适配入口 | `CoroutineResult.kt`、`OnlinePlaylistBoardsState.kt`、`OnlinePlaylistBrowseScreen.kt`、`RankingScreen.kt`、`RecommendedPlaylistsScreen.kt`、`ArtistScreen.kt`、`DetailScreens.kt` |
| 跨来源歌曲识别 | 部分高亮及推荐封面索引只比较歌曲 ID | 用“来源 + ID”共同识别，减少同号歌曲误高亮/串用封面 | `MusicModels.kt`、`TrackRow.kt`、`AlbumShelfScreen.kt`、`ExploreScreen.kt` |
| 通知及损坏标签边界 | 通知发送缺少权限撤销处理；损坏标签长度校验仍有旧实现 | 通知发送捕获权限异常，ID3/FLAC 剩余长度和元数据块边界校验、固定 Locale | `LiveLyricNotifier.kt`、`LocalTagReader.kt` |
| 测试数据开关 | `ListeningStatsStore.init` 仍直接尝试 seedOnce | `listeningDemoData` 必须构建时显式开启，普通构建默认 false；测试封面专辑也有独立开关 | `app/build.gradle.kts`、`ListeningStatsStore.kt`、`ArtworkContrastTestAlbum.kt`、`MusicLibrary.kt` |
| 版本及记录文档 | 版本为 2.6.12（84），缺少新 CHANGELOG | 副本配置为 3.0（85），补充 README、CHANGELOG、封面顶部规则及代码检查记录 | `gradle.properties`、`app/build.gradle.kts`、`README.md`、`CHANGELOG.md`、`design/cover-top-bar-rules.md`、`design/code-audit-2026-12-23.md` |

测试数据开关只控制后续生成，不能把它当作清理既有听歌记录的操作。本次没有清理任何数据。

## 已经在主目录的内容

- 沉浸质感长屏字号自适应：以 2670/1200 比例为基准，标题/歌手/两行歌词最多放大 20%，主目录与副本的这部分逻辑一致。
- 今日/日历合并、日历日期详情、每日高峰与可缩放轨迹：刚才已经恢复；`ProfileDayRecap` 的类名差异是为保留旧轨迹文件而作的兼容调整。
- 报告“最爱的专辑”、前三常听专辑、累计小时及比较文案：主目录已有，不能把整份报告文件不同误判为这些内容全部丢失。
- 公共容器动画补丁：本地 `third_party/miuix-nav` 源码在这些目录中相同；本次没有发现另一个独有的导航运行时补丁。
- 底部“记录”名称、统计基础卡片、当前日历月汇总结构等已有内容仍在。副本中部分相应文件只改了导入或缓存查询，不属于新页面丢失。

## 后续同步时需要保留的内容

以 d8b6/e7c7 的现有代码为参考逐模块合并。不要再把 1cc6 的旧四页布局或 5c50 的旧记录页整套叠加。主目录本次恢复的兼容调整、既有未提交修改和本地 AGENTS.md 都应保留。

旧 `ListeningReportExporter`、`ProfileTodayTrajectory`、`ProfileModule`、旧个人页自定义设置和 `AlbumFlowBackdrop` 的删除/重命名属于副本中的整理，需要结合调用关系处理，不应看到“少文件”就恢复旧入口。新增测试源码可以一并保留，但本次未执行，后续交付仍遵循项目的默认 Release 构建与手动验证约定。

## 设计资料

主目录缺少副本中的 `design/cover-top-bar-rules.md` 和 `design/code-audit-2026-12-23.md`。e7c7 和 d8b6 的这两份文档一致；1cc6 的代码检查文档是较早版本。`container-transition-audit.md` 五个目录一致。

d8b6 没有旧 `design/record-report-v1` 草稿，而主目录、5c50、1cc6、e7c7 仍保留它。该草稿不是应用功能，无需随代码同步删除。副本文档记载的历史测试/安装结果不作为本次验证结果。

## 主目录与 d8b6 的逐文件差异

“副本新增”表示主目录缺少该文件；“副本没有”通常是旧实现清理或替换；“内容不同”需按上面的功能/整理分类逐项合并。

| 分类 | 文件 | 状态 |
| --- | --- | --- |
| 文档/忽略 | [.gitignore](/Users/ahong/.codex/worktrees/d8b6/Melody/.gitignore) | 内容不同 |
| 文档/忽略 | [CHANGELOG.md](/Users/ahong/.codex/worktrees/d8b6/Melody/CHANGELOG.md) | 副本新增 |
| 文档/忽略 | [README.md](/Users/ahong/.codex/worktrees/d8b6/Melody/README.md) | 内容不同 |
| 构建 | [app/build.gradle.kts](/Users/ahong/.codex/worktrees/d8b6/Melody/app/build.gradle.kts) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/music/AppCache.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/music/AppCache.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/music/ArtistArtworkColorCache.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/music/ArtistArtworkColorCache.kt) | 副本新增 |
| 应用 | [app/src/main/java/moe/melody/music/music/ArtworkColorCache.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/music/ArtworkColorCache.kt) | 副本新增 |
| 应用 | [app/src/main/java/moe/melody/music/music/ArtworkContrastTestAlbum.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/music/ArtworkContrastTestAlbum.kt) | 副本新增 |
| 应用 | [app/src/main/java/moe/melody/music/music/CoroutineResult.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/music/CoroutineResult.kt) | 副本新增 |
| 应用 | [app/src/main/java/moe/melody/music/music/CoverImage.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/music/CoverImage.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/music/KeyedMutex.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/music/KeyedMutex.kt) | 副本新增 |
| 应用 | [app/src/main/java/moe/melody/music/music/ListeningPeriod.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/music/ListeningPeriod.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/music/ListeningReportExporter.kt](/Users/ahong/Documents/Melody/app/src/main/java/moe/melody/music/music/ListeningReportExporter.kt) | 副本没有 |
| 应用 | [app/src/main/java/moe/melody/music/music/ListeningStatsStore.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/music/ListeningStatsStore.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/music/LiveLyricNotifier.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/music/LiveLyricNotifier.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/music/LocalTagReader.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/music/LocalTagReader.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/music/LruCacheMap.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/music/LruCacheMap.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/music/MediaCache.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/music/MediaCache.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/music/MetadataSolver.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/music/MetadataSolver.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/music/MusicGenres.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/music/MusicGenres.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/music/MusicLibrary.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/music/MusicLibrary.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/music/MusicModels.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/music/MusicModels.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/music/MutableLruCacheEvictor.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/music/MutableLruCacheEvictor.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/music/PlaybackController.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/music/PlaybackController.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/music/PlaybackService.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/music/PlaybackService.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/music/ProfileModule.kt](/Users/ahong/Documents/Melody/app/src/main/java/moe/melody/music/music/ProfileModule.kt) | 副本没有 |
| 应用 | [app/src/main/java/moe/melody/music/music/WebDavApi.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/music/WebDavApi.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/ui/activities/MainActivity.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/activities/MainActivity.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/ui/components/ArtworkTopBarContrast.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/components/ArtworkTopBarContrast.kt) | 副本新增 |
| 应用 | [app/src/main/java/moe/melody/music/ui/components/HyperBottomBar.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/components/HyperBottomBar.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/ui/components/HyperNavigationRail.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/components/HyperNavigationRail.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/ui/components/LyricPickerSheet.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/components/LyricPickerSheet.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/ui/components/PlaybackQueueSheet.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/components/PlaybackQueueSheet.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/ui/components/ScrollingArtworkTopBarContrast.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/components/ScrollingArtworkTopBarContrast.kt) | 副本新增 |
| 应用 | [app/src/main/java/moe/melody/music/ui/components/TopBarIcons.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/components/TopBarIcons.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/ui/components/TrackRow.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/components/TrackRow.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/ui/player/AlbumArtworkSample.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/player/AlbumArtworkSample.kt) | 副本新增 |
| 应用 | [app/src/main/java/moe/melody/music/ui/player/HyperPlayerPage.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/player/HyperPlayerPage.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/ui/player/LyricPlayback.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/player/LyricPlayback.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/ui/screens/AlbumArtworkTheme.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/screens/AlbumArtworkTheme.kt) | 副本新增 |
| 应用 | [app/src/main/java/moe/melody/music/ui/screens/AlbumFlowBackdrop.kt](/Users/ahong/Documents/Melody/app/src/main/java/moe/melody/music/ui/screens/AlbumFlowBackdrop.kt) | 副本没有 |
| 应用 | [app/src/main/java/moe/melody/music/ui/screens/AlbumShelfScreen.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/screens/AlbumShelfScreen.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/ui/screens/ArtistScreen.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/screens/ArtistScreen.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/ui/screens/DetailScreens.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/screens/DetailScreens.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/ui/screens/ExploreScreen.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/screens/ExploreScreen.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/ui/screens/LibraryContentData.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/screens/LibraryContentData.kt) | 副本新增 |
| 应用 | [app/src/main/java/moe/melody/music/ui/screens/LibraryOverviewScreen.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/screens/LibraryOverviewScreen.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/ui/screens/LibraryScreen.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/screens/LibraryScreen.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/ui/screens/LibraryScreens.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/screens/LibraryScreens.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/ui/screens/LibraryShelfComponents.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/screens/LibraryShelfComponents.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/ui/screens/MusicDetailComponents.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/screens/MusicDetailComponents.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/ui/screens/OnlinePlaylistBoardsState.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/screens/OnlinePlaylistBoardsState.kt) | 副本新增 |
| 应用 | [app/src/main/java/moe/melody/music/ui/screens/OnlinePlaylistBrowseScreen.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/screens/OnlinePlaylistBrowseScreen.kt) | 副本新增 |
| 应用 | [app/src/main/java/moe/melody/music/ui/screens/PlayerSettingsScreen.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/screens/PlayerSettingsScreen.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/ui/screens/ProfileDashboardCards.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/screens/ProfileDashboardCards.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/ui/screens/ProfileDayRecap.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/screens/ProfileDayRecap.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/ui/screens/ProfileMonthlyReport.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/screens/ProfileMonthlyReport.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/ui/screens/ProfilePlayRanking.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/screens/ProfilePlayRanking.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/ui/screens/ProfileReportCards.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/screens/ProfileReportCards.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/ui/screens/ProfileReportShare.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/screens/ProfileReportShare.kt) | 副本新增 |
| 应用 | [app/src/main/java/moe/melody/music/ui/screens/ProfileScreen.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/screens/ProfileScreen.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/ui/screens/ProfileStatisticsCards.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/screens/ProfileStatisticsCards.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/ui/screens/ProfileTodayTrajectory.kt](/Users/ahong/Documents/Melody/app/src/main/java/moe/melody/music/ui/screens/ProfileTodayTrajectory.kt) | 副本没有 |
| 应用 | [app/src/main/java/moe/melody/music/ui/screens/RankingScreen.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/screens/RankingScreen.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/ui/screens/RecommendedPlaylistLayout.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/screens/RecommendedPlaylistLayout.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/ui/screens/RecommendedPlaylistsScreen.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/screens/RecommendedPlaylistsScreen.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/ui/screens/SettingsScreen.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/screens/SettingsScreen.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/ui/theme/Theme.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/theme/Theme.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/ui/utils/AlbumShelfSystemBars.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/utils/AlbumShelfSystemBars.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/ui/utils/LibraryIndex.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/utils/LibraryIndex.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/ui/utils/ReportImageShare.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/utils/ReportImageShare.kt) | 副本新增 |
| 应用 | [app/src/main/java/moe/melody/music/ui/utils/SettingsSelect.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/utils/SettingsSelect.kt) | 内容不同 |
| 应用 | [app/src/main/java/moe/melody/music/ui/utils/StatusBarAppearance.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/java/moe/melody/music/ui/utils/StatusBarAppearance.kt) | 副本新增 |
| 应用 | [app/src/main/res/xml/file_paths.xml](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/main/res/xml/file_paths.xml) | 内容不同 |
| 现有测试 | [app/src/test/java/moe/melody/music/music/CoroutineResultTest.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/test/java/moe/melody/music/music/CoroutineResultTest.kt) | 副本新增 |
| 现有测试 | [app/src/test/java/moe/melody/music/music/KeyedMutexTest.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/test/java/moe/melody/music/music/KeyedMutexTest.kt) | 副本新增 |
| 现有测试 | [app/src/test/java/moe/melody/music/music/ListeningAlbumsTest.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/test/java/moe/melody/music/music/ListeningAlbumsTest.kt) | 副本新增 |
| 现有测试 | [app/src/test/java/moe/melody/music/music/LocalTagReaderTest.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/test/java/moe/melody/music/music/LocalTagReaderTest.kt) | 副本新增 |
| 现有测试 | [app/src/test/java/moe/melody/music/music/LruCacheMapTest.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/test/java/moe/melody/music/music/LruCacheMapTest.kt) | 副本新增 |
| 现有测试 | [app/src/test/java/moe/melody/music/music/MusicGenresTest.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/test/java/moe/melody/music/music/MusicGenresTest.kt) | 副本新增 |
| 现有测试 | [app/src/test/java/moe/melody/music/music/ProfileModuleTest.kt](/Users/ahong/Documents/Melody/app/src/test/java/moe/melody/music/music/ProfileModuleTest.kt) | 副本没有 |
| 现有测试 | [app/src/test/java/moe/melody/music/music/SongTrackKeyTest.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/test/java/moe/melody/music/music/SongTrackKeyTest.kt) | 副本新增 |
| 现有测试 | [app/src/test/java/moe/melody/music/ui/components/ArtworkTopBarContrastTest.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/test/java/moe/melody/music/ui/components/ArtworkTopBarContrastTest.kt) | 副本新增 |
| 现有测试 | [app/src/test/java/moe/melody/music/ui/components/ScrollingArtworkTopBarContrastTest.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/test/java/moe/melody/music/ui/components/ScrollingArtworkTopBarContrastTest.kt) | 副本新增 |
| 现有测试 | [app/src/test/java/moe/melody/music/ui/utils/StatusBarAppearanceTest.kt](/Users/ahong/.codex/worktrees/d8b6/Melody/app/src/test/java/moe/melody/music/ui/utils/StatusBarAppearanceTest.kt) | 副本新增 |
| 构建 | [gradle.properties](/Users/ahong/.codex/worktrees/d8b6/Melody/gradle.properties) | 内容不同 |
