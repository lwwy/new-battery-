# 改动记录（CHANGELOG）

本文件记录 `main` 分支相对上游 mpvExtended 的全部本地改动。详细设计动机、根因分析与验证步骤见 [docs/DEVELOPMENT_NOTES.md](docs/DEVELOPMENT_NOTES.md)。

> 注：版本号等于当前 commit 数，纯文档提交也会使版本号 +1；最后一次功能/修复提交见下表加粗行，实际安装包版本以构建输出为准。

## 分支与版本约定

- 唯一主线分支：`main`（原 `fix/sort-consistency-batch1`，已改名；原 `beta`、`master`、`1.2`、`feat/player-controls-polish` 已清理）。
- `preview` 构建变体的 `versionNameSuffix = "-${getCommitCount()}"`，即 `1.2.0-<git rev-list --count HEAD>`。版本号严格跟随提交数递增，禁止使用 `BUILD_REVISION` 或本地浅 clone 计数。
- CI：`/.github/workflows/preview.yml`，仅手动触发 `workflow_dispatch`，`fetch-depth: 0` 保证完整历史，仅产出 `arm64-v8a`。

## 版本 · 提交对照表

| 版本后缀 | Commit | 日期 | 主题 | 主要改动文件 |
|---|---|---|---|---|
| 114 | `0fb8e1f` | 12-06 | 播放器控制优化基线 | PlayerActivity / PlayerViewModel 等 |
| **115** | `94210e5` | 12-06 | **第一批：中文自然排序 + 播放队列一致性** | `SortUtils.kt`、`MediaUtils.kt`、`VideoListScreen.kt`、`FolderListScreen.kt`、`FileSystemBrowserScreen.kt`、`SelectionManager.kt`、`PlayerActivity.kt` |
| 116 | `e2b1c68` | 12-06 | 清理多余 workflow，仅保留 `preview.yml` | `.github/workflows/` |
| **117** | `480dfeb` | 12-07 | **第二/三/四批：时长懒加载、拖动自定义排序、边缘自动滚动逐帧连续** | `MediaFileRepository.kt`、`VideoMetadataCacheRepository.kt`、`BrowserPreferences.kt`、`FolderListViewModel.kt`、`VideoListViewModel.kt`、`VideoListScreen.kt`、`SmoothScrollState.kt`、`SortDialog.kt`、`FileSystemBrowserViewModel.kt`、`PlayerViewModel.kt`、`SortUtils.kt`、`app/build.gradle.kts` |
| 118 | `2babad6` | 12-10 | 版本号恢复纯 commit 数 | `app/build.gradle.kts` |
| 119 | `b71e3ca` | 12-10 | 快显阶段读取 Room 元数据缓存填时长 | `MediaFileRepository.kt` |
| 120 | `0006019` | 12-10 | 修正部分缓存命中误判，确保后台富化仍执行 | `MediaFileRepository.kt` |
| **121** | `cfa983c` | 12-11 | **首页时长 chip 闪动修复（方案 A+C）** | `FolderListViewModel.kt`、`FolderCard.kt` |
| **122** | `5da269c` | 12-12 | **幽灵文件夹修复** | `FolderListViewModel.kt` |
| 123 | `ff310c6` | 12-30 | MT 风格排序刷新动画初版、拖动抬升反馈、O(n) 排序映射 | `VideoListScreen.kt` |
| **124** | `de7ca34` | 12-30 | **共用排序弹窗紧凑化 + 标题字号收紧** | `SortDialog.kt` |
| 125 | `d187249` | 12-30 | 纯刷新式排序切换（去淡入位移） | `VideoListScreen.kt` |
| 126 | `252237c` | 12-30 | 排序刷新锁定滚动位置 | `VideoListScreen.kt` |
| **127** | `a586268` | 12-30 | **Windows 刷新式：整表换代重绘 + 锁滚动位置** | `VideoListScreen.kt` |
| 128 | `b576687` | 12-30 | 补齐本地改动记录（CHANGELOG / 技术说明 / README 入口） | `README.md`、`CHANGELOG.md`、`docs/DEVELOPMENT_NOTES.md` |
| **129** | `781b75a` | 12-30 | **树状视图排序弹窗与页面提示统一中文化** | `FileSystemBrowserScreen.kt` |
| 130 | `78e969b` | 12-30 | 补记 128/129 改动与树状视图文案维护注意 | `CHANGELOG.md`、`docs/DEVELOPMENT_NOTES.md` |
| **131** | `8280a18` | 12-30 | **树状视图隐藏右下角悬浮播放按钮，与文件夹视图一致** | `FileSystemBrowserScreen.kt`、`CHANGELOG.md`、`docs/DEVELOPMENT_NOTES.md` |
| **132** | `7d475d4` | 12-30 | **首页排序弹窗隐藏「视图模式」，默认文件夹视图** | `FolderListScreen.kt`、`CHANGELOG.md`、`docs/DEVELOPMENT_NOTES.md` |
| **133** | `297753e` | 12-30 | **播放界面左侧竖排戏曲名显示 + 标记/批量标记** | `OperaTitleOverlay.kt`、`OperaTitleUtils.kt`、`OperaTitleMark*.kt`、`MpvExDatabase.kt`、`DatabaseModule.kt`、`PlayerPreferences*.kt`、`PlayerControls.kt`、`MPVView.kt`、`BrowserBottomBar.kt`、`VideoListScreen.kt`、`App.kt` |
| **134** | `a3fc070` | 01-02 | **戏曲名字号缩小、过滤《》等符号、常显不随控件隐藏、底栏 T 图标按标记状态变色** | `OperaTitleOverlay.kt`、`OperaTitleUtils.kt`、`BrowserBottomBar.kt`、`VideoListScreen.kt`、`PlayerControls.kt` |
| **135** | `6a36156` | 01-02 | **修正竖排字号 px→sp 换算、剧名去数字并按剧种补空格** | `OperaTitleOverlay.kt`、`OperaTitleUtils.kt` |
| **136** | `8cf2d9a` | 01-02 | **戏曲名字号调大、去掉胶囊底板只留文字** | `OperaTitleOverlay.kt` |
| **137** | `70711e5` | 01-02 | **戏曲名改为参考图同款：小剧种 + 细竖线 + 加大加粗剧名** | `OperaTitleOverlay.kt`、`OperaTitleUtils.kt` |
| **138** | `75ef4f2` | 01-02 | **剧名字号略收至 19sp，仍明显大于剧种** | `OperaTitleOverlay.kt` |
| **139** | `1bcb10c` | 01-02 | **剧种用思源黑体、剧名用思源宋体** | `OperaTitleOverlay.kt`、`res/font/source_han_sans_sc_medium.ttf`、`res/font/source_han_serif_sc_bold.ttf` |
| **140** | `9f4f5b7` | 01-02 | **剧种 15sp 思源黑体加粗、剧名 18sp 思源宋体** | `OperaTitleOverlay.kt`、`res/font/source_han_sans_sc_bold.ttf` |
| **141** | `58de309` | 01-02 | **去掉剧种与剧名之间的细竖线，改为 18dp 段落间距** | `OperaTitleOverlay.kt` |
| **142** | 本提交 | 01-02 | **剧种也改为思源宋体 Bold，移除内置思源黑体以减小体积** | `OperaTitleOverlay.kt`、`res/font/source_han_sans_sc_bold.ttf`（删除） |

## 按批次说明

### 第一批 · 排序与播放一致性（115）

- 中文文件名改用 `Collator(Locale.SIMPLIFIED_CHINESE)` + `BigInteger` 的自然序比较（`SortUtils.NaturalOrderComparator`），解决 `video2.mp4` 排在 `video10.mp4` 之后的问题；文件夹、文件系统浏览器同步受益。
- 视频列表、文件夹列表、文件系统浏览器点击播放时，统一走 `MediaUtils.playVideos(...)`，传入**当前 UI 显示的排序结果**，保证播放队列顺序与列表所见一致。
- 顺带收敛 `SelectionManager` 与 `PlayerActivity` 中的排序入口。

### 第二 / 三 / 四批 · 性能与拖动体验（117）

- **时长 / 元数据懒加载**：首页与文件夹列表首屏改为只做快扫（不解析 MediaInfo），元数据通过 Room `VideoMetadataCacheRepository` 批量读取，耗时的解析放到后台富化阶段。
- **自定义拖动排序**：新增 `VideoSortType.Custom`，按 `bucketId` 在 DataStore 持久化 path 顺序；列表接入 `sh.calvin.reorderable` 3.0.0，拖动只出现在自定义模式，保留原有长按/点击选择手势。
- **柔和避让 + 5 图标不挤**：`ReorderableItem` 单一 `animateItem(placementSpec = spring(NoBouncy, StiffnessMediumLow))`；排序弹窗 `FlowRow(maxItemsInEachRow = 4)` + 48dp 方块。
- **边缘自动滚动逐帧连续**：反编译确认 reorderable 内部按 100ms 分段 `animateScrollBy`，段间有调度空档；新增 `SmoothScrollState` 仅包装传给 `rememberScroller` 的 `ScrollableState`，逐帧消费 delta 并用衰减残速填补空档，避免「一格一格跳」。

### 首页时长闪动与幽灵文件夹（119 ~ 122）

- 119 / 120：快扫阶段读 `getCachedMetadataBatch()`；仅当**该文件夹全部视频**都命中缓存时才把累加时长作为首屏值，否则保留 0 让后台富化继续。
- 121（方案 A+C）：有缓存热启动时跳过 `duration=0` 的中间态发射，富化后按显示字段 `sameDisplayData()` 比较才重绘；`FolderCard` 时长 chip 常驻 `--:--` 占位。
- 122：121 的 `hadCachedFolders` 拦截导致真实快扫集合变化被挡住，删除录屏文件后首页仍显示空文件夹。改为**始终发射真实快扫集合**，发射前按 `path` 从当前显示缓存补回已有时长，兼顾集合正确性与 chip 不闪。

### 排序动画迭代（123 ~ 127）

| 版本 | 做法 | 结果 |
|---|---|---|
| 123 | `snap()` + 整表 150ms `alpha 0.55→1` + 8dp 位移；`isSortChanging` 由 `LaunchedEffect` 写回 | 视觉像「抖动」；`spring` 抢跑会把顶部行带向新槽位，列表跟着跳到底部 |
| 124 | 共用排序弹窗全面紧凑化（见下） | 弹窗高度约降 50% |
| 125 | 删除整表淡入位移，`remember(sortKey)` 同帧启用 `snap()` | 仍有逐行重排感与锚定漂移 |
| 126 | 两帧后 `scrollToItem` 校正滚动位置 | 跳底问题解决，但仍像逐行重排「抖」 |
| **127** | **排序切换时所有行 key 换代（`${sortType}_${sortOrder}_${video.id}`），整表一次性销毁重建；composition 阶段 `requestScrollToItem` 锁位置** | **整表瞬时重绘、零逐行动画、位置不变；验证通过** |

关键认知：只改 `placementSpec` 不够，只要 `items(key = video.id)` 不变，Compose 就会复用旧行并做位置插值。Windows 右键刷新的本质是「整表作废重绘」，必须让旧 key 全部消失。

### 排序弹窗紧凑化（124，三处共用）

只改 `ui/browser/dialogs/SortDialog.kt`，视频列表、首页、文件系统浏览器同步生效：

| 位置 | 改动前 | 改动后 |
|---|---|---|
| 容器 | `AlertDialog` + 空按钮栏 | `BasicAlertDialog` + `Surface`，右上角 ✕ 关闭 |
| 标题 | `headlineSmall` 32sp | `titleMedium` 16sp Medium |
| 排序方式 | 48dp 方块 + 下方文字（4+1 两行） | 36dp「18dp 图标 + 14sp 文字」Chip（3+2 两行） |
| 顺序 / 视图模式 | 独立标题 + 全宽 40dp `SegmentedButton` | 行内 12sp 标签 + 两个 36dp 方向 Chip |
| 区块标题 / 显示字段 | 16sp / 14sp | 14sp / 12sp |
| 间距 | 块距 16dp、标题距 12dp | 10dp / 6dp，容器 padding 20×12dp |

预估高度：视频列表 ~600dp → ~300dp；首页相册视图 ~590dp → ~280dp；首页文件夹视图 ~380dp → ~200dp。

### 树状视图中文化（129）

首页排序弹窗点「树状视图」后，页面切换到 `FileSystemBrowserScreen`，其排序弹窗 `FileSystemSortDialog` 与页面提示是上游残留的英文硬编码，导致中英混排。129 将这套文案统一为中文，与首页 `FolderSortDialog` 术语一致：

- 弹窗：`Sort & View Options` → 「排序与视图选项」，`Oldest/Newest` → 「最旧/最新」，`Smallest/Largest` → 「最小/最大」，`View Mode / Folder View / Tree View` → 「视图模式 / 文件夹视图 / 树状视图」，8 个显示字段改为「完整名称 / 路径 / 视频总数 / 文件夹大小 / 大小 / 分辨率 / 帧率 / 进度条」。
- 页面：面包屑回退标题、搜索框提示与无障碍描述、目录加载失败、空文件夹、搜索空状态提示全部中文化。

### 树状视图隐藏悬浮播放按钮（131）

首页文件夹视图 `FolderListScreen` 早已移除右下角悬浮播放按钮，但切换到树状视图后的 `FileSystemBrowserScreen` 仍保留 `MediaActionFab`（按钮图标为 `Icons.Filled.PlayArrow`），在根目录且有条目时显示大播放图标。131 将 `floatingActionButton` 置空，与文件夹视图保持一致，并清理随之失效的死代码：`fabMenuExpanded`、`hasRecentlyPlayed`、`enableRecentlyPlayed`、`showLinkDialog` / `PlayLinkSheet`、`filePicker` / `ActivityResultContracts.OpenDocument` 及其两个 `LaunchedEffect`。

> 注意：该 FAB 原来承载「打开文件 / 最近播放 / 播放链接」三个入口，隐藏后树状视图不再提供这三个悬浮入口；若日后需要恢复，应作为顶栏菜单项实现，不要单独把 FAB 加回树状视图造成两种视图不一致。

### 首页隐藏视图模式（132）

`BrowserPreferences.folderViewMode` 默认即为 `FolderViewMode.AlbumView`（「文件夹视图」）。首页 `FolderSortDialog` 移除 `viewModeSelector`，固定 `showSortOptions = true`，不再出现「文件夹视图 / 树状视图」切换行；标题固定为「排序与视图选项」。

> 树状视图 `FileSystemSortDialog` 中的「视图模式」保留作为回退开关：若设备此前已把 `folderViewMode` 持久化成 `FileManager`，仍可从树状视图弹窗切回文件夹视图，不会卡在树状视图。首页已无进入树状视图的入口。

### 播放界面戏曲名显示与批量标记（133）

面向画面未烧录剧名的戏曲视频：在播放界面**视频画面左侧**竖排显示从文件名解析出的剧名，保留剧种前缀与空格（如「豫剧 卷席筒」），去掉集数 / 卷数 / 画质后缀；不进黑边、避开左侧挖孔、不遮挡中心画面（133 初版随控制栏淡出，134 起改为常显）。

- **标记数据**：Room 数据库升到 v5，新增 `opera_title_mark` 表（`displayName` 主键 + `markedAt`），配套 `MIGRATION_4_5`，不会清空历史播放记录。以 MediaStore 显示名作为标记键，使 `content://` 播放与列表扫描得到一致匹配。
- **标记入口**：
  - 视频列表多选底栏新增「T」图标按钮，可一次标记 / 取消标记多个视频（弹窗确认）。
  - 播放器设置新增「显示戏曲名（画面左侧竖排）」总开关，以及「管理戏曲名标记」页面，支持全选、清空、逐项勾选；默认关闭，只有开关开启且当前视频已标记时才显示。
- **定位计算**：用 `video-out-params/dw`、`dh`（兜底 `video-params/aspect`）算出 fit 后的真实视频内容左缘，`x = max(videoLeft, cutoutLeft) + 12dp`，既在画面内又水平内缩避开左侧挖孔；字号随标题长度自适应，超长剧名不溢出屏幕。
- **解析规则**：`OperaTitleUtils.parse()` 去扩展名、反复剥离 `第N集`、`上/下集`、`全本`、`01`、`EP02`、`1080P` 等尾缀，下划线 / 连字符归一为空格，保留「剧种 空格 剧名」。
- **134 细调**：竖排字号从约 15.6sp 降到约 10.3sp，底板 padding / 圆角同步收紧；解析先剔除 `《》「」【】·()` 等所有非文字符号只保留文字、数字与空格，再剥离集数尾缀；戏曲名改为**常显**，不随控制栏 / Sheet / Panel 隐藏；多选底栏 T 图标按所选视频标记状态变色（全部已标记亮金色、部分已标记半透明金色、未标记保持次要色）。
- **135 修正**：截图发现 134 的字号仍过大，根因是 `stepPx` 已是像素，转 `TextUnit.Sp` 时只除了 `fontScale`、漏除 `density`，导致实际字号被放大约 `density` 倍（约 3 倍）。修正为 `px / (density * fontScale)` 并把步进上限收到 11dp（实际字号约 9.2sp、行高 11dp）。同时名字规则去掉所有数字，并在识别出常见剧种前缀但缺少空格时补一个空格：`京剧春草闯堂202.mp4` → `京剧 春草闯堂`。
- **136 细调**：135 字号偏小，步进上限提到 17dp（实际字号约 14.6sp、行高 17dp，词间距 6dp）；**去掉深色半透明胶囊底板、金边与内边距**，只保留文字本身，改用白色粗体 + 柔和黑色阴影保证浅色画面上的可读性。
- **137 分层排版**：参照 CCTV 戏曲竖排标注，改为「小剧种 + 细竖线 + 大剧名」：剧种维持 14.6sp Medium（步进 17dp），中间 1.5×18dp 半透明白竖线、上下各留 8dp，剧名加大到 22sp Bold（步进 26dp，约 1.5 倍）。`OperaTitleUtils.isGenre()` 判定首词是否为已知剧种（43 个，按长度降序匹配）；无剧种前缀时整段按大剧名显示、不画竖线；剧名过长时按画面高度 80% 等比收缩两段字号与间距。
- **138 字号微调**：实机截图显示 137 的剧名偏大，剧名收到 19sp Bold（步进 22dp，约剧种的 1.3 倍），剧种 14.6sp、竖线与留白均不变。
- **139 字体分层**：内置思源黑体 Medium（Noto Sans SC，剧种）与思源宋体 Bold（Noto Serif SC，剧名），从 Google Fonts 可变字体按目标字重实例化并子集化到 GB2312 汉字 + 常用标点（约 2.4MB + 3.3MB），`OperaTitleOverlay` 分别用 `GenreFontFamily` / `NameFontFamily` 渲染，字号、竖线与位置保持不变；GB2312 以外的生僻字自动回退系统字体。
- **140 字号与字重微调**：剧种 14.6sp Medium → **15sp 思源黑体 Bold**（步进 17.44dp，内置字重替换为 `source_han_sans_sc_bold.ttf`，避免系统合成假粗）；剧名 19sp → **18sp 思源宋体 Bold**（步进 20.83dp）。竖线、位置、常显与标记逻辑不变。
- **141 去掉分隔竖线**：移除 137 起剧种与剧名之间的 1.5×18dp 细竖线及其上下 8dp 留白，改为 **18dp 纯段落间距**（约一个字高，分段清晰而不松散），形成「京剧 春草闯堂」的纯文字竖排；`baseHeight` 同步按 `sectionGapBase` 计算，长剧名等比缩放仍生效。
- **142 统一思源宋体**：剧种也改为思源宋体 Bold（`source_han_serif_sc_bold.ttf`），与剧名共用 `OperaFontFamily`，保留 15sp Bold / 白色 90% 与 18sp Bold / 纯白的字号、透明度层级；删除已无引用的 `source_han_sans_sc_bold.ttf`，APK 减少约 2.4MB。

## 分支整理记录

整理前 5 条分支：`beta`（默认，265）、`master`（260）、`1.2`（111）、`feat/player-controls-polish`（115）、`fix/sort-consistency-batch1`（127）。

- `1.2` 是 127 的严格祖先；`feat/player-controls-polish` 的 3 笔播放器优化已全部包含在 127 中，唯一独有的 CI 简化提交与 127 的 `e2b1c68` 等价。
- `master` 是旧 `beta` 的祖先；旧 `beta` 与当前工作线自 `a16f8f5`（2025-12-25）起分叉 230 vs 92 提交、54 文件差异，直接 merge 会大规模冲突，且版本号会从 127 跳到 265+。
- 因此把当前工作线设为默认分支并改名为 `main`，删除其余 4 条分支。CI 仅 `workflow_dispatch` 触发，不受分支名影响。
