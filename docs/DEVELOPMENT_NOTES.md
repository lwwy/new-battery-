# 本地改动技术说明（供后续开发者）

本文解释 `main` 分支上各项改动的**动机、根因、当前实现与维护注意事项**。版本与提交索引见根目录 [CHANGELOG.md](../CHANGELOG.md)。

---

## 1. 关键文件地图

| 文件 | 职责 |
|---|---|
| `utils/sort/SortUtils.kt` | 中文自然排序 `NaturalOrderComparator`、视频/文件夹/文件系统排序、`sortVideosByCustomOrder` |
| `utils/media/MediaUtils.kt` | 统一播放出口 `playVideos(...)`，按当前 UI 顺序组装 playlist |
| `preferences/BrowserPreferences.kt` | `VideoSortType.Custom`、按 bucketId 的自定义顺序偏好 |
| `repository/MediaFileRepository.kt` | 快扫 `getAllVideoFoldersFast`、后台富化 `enrichVideoFolders`、快显时长读缓存 |
| `database/repository/VideoMetadataCacheRepository.kt` | Room 元数据缓存；`getCachedMetadataBatch` 只读不解析 |
| `ui/browser/folderlist/FolderListViewModel.kt` | 首页两阶段加载、缓存快显、真实快扫集合发射、显示字段去重 |
| `ui/browser/cards/FolderCard.kt` | 时长 chip 的 `--:--` 占位 |
| `ui/browser/videolist/VideoListViewModel.kt` | 视频列表排序、`customOrder` 乐观更新与持久化 |
| `ui/browser/videolist/VideoListScreen.kt` | 列表排序切换刷新、拖动排序、缩略图预取、滚动位置护栏 |
| `ui/browser/videolist/SmoothScrollState.kt` | 边缘自动滚动逐帧平滑包装 |
| `ui/browser/dialogs/SortDialog.kt` | 视频列表 / 首页 / 文件系统浏览器共用的排序弹窗 |
| `app/build.gradle.kts` | `preview` 变体、commit 数版本号、ABI 过滤 |

---

## 2. 排序与播放队列一致性

### 中文自然排序

`SortUtils.NaturalOrderComparator` 用 `Collator(Locale.SIMPLIFIED_CHINESE)` 比较文字段、用 `BigInteger` 比较数字段，使 `video2.mp4 < video10.mp4`、`第2集 < 第10集`。视频标题、文件夹名、文件系统项均走同一比较器。

### 播放队列

此前播放入口各自用媒体库查询结果拼队列，与当前列表的排序不一致。现在视频列表、文件夹列表、文件系统浏览器统一调用 `MediaUtils.playVideos(context, videos, startVideo, launchSource)`，其中 `videos` 是**当前 UI 已排好序的列表**，内部按 `id / path / uri` 定位起始 index 并写入 `playlist` / `playlist_index`。

> 维护约束：新增播放入口时不要自行 query 媒体库拼队列，直接传入当前显示列表；否则播放顺序与列表顺序会再次分叉。

### 自定义顺序

`VideoSortType.Custom` 下顺序由 `BrowserPreferences.customVideoOrder(bucketId)` 以 path 列表持久化。`VideoListViewModel` 持 `_customOrder` 做乐观更新并异步落盘，`reconcileCustomOrder()` 负责删除/新增视频后与真实文件集合对齐；未知视频按自然序追加在已知项之后（`sortVideosByCustomOrder`）。

---

## 3. 首页两阶段加载：时长 chip 闪动与幽灵文件夹

### 加载链路

```
SharedPreferences "folder_cache" 快显  ──┐
                                          ├─→ _allVideoFolders → 过滤黑名单 → UI
MediaFileRepository.getAllVideoFoldersFast ┘        │
                                                    └─→ enrichVideoFolders() 后台补时长 → 再发射
```

1. **快显**：从 `folder_cache` 立即恢复上次列表；冷启动时它为空。
2. **快扫**：`getAllVideoFoldersFast()` 只做文件枚举，不解析 MediaInfo；同时用 `VideoMetadataCacheRepository.getCachedMetadataBatch()` 读已缓存时长（纯查库，零解析）。
3. **富化**：`enrichVideoFolders()` 在后台对缺时长文件夹解析并写回 Room 缓存。

### 为什么时长 chip 会闪

- 快扫阶段 `totalDuration = 0` → chip 显示 `0` 或空；后台富化后再发射带真实时长 → chip 跳变。
- 首次尝试 119 只加了读缓存；120 发现**部分缓存命中**时 `cached.size != files.size`，若直接累加会把缺失视频当 0，并且抑制后台富化，导致新视频时长永远为 0。因此只有 `cached.size == files.size` 且总和 > 0 才作为首屏完整值。
- 121（方案 A+C）：
  - **A**：有缓存热启动时不再发射 `duration=0` 的快扫中间态；富化后调用 `sameDisplayData()`，按 `path` 逐项比较 `videoCount / totalSize / totalDuration / lastModified`，显示字段一致则不重绘。
  - **C**：`FolderCard` 在有视频但时长未就绪时常驻 `--:--` 占位，只有真正新增数据才从占位变为真实时长。

### 幽灵文件夹（122）与根因

121 的 `val hadCachedFolders = _allVideoFolders.value.isNotEmpty(); if (!hadCachedFolders) { _allVideoFolders.value = fastFolders }` 带来副作用：热启动时真实快扫集合变化**不发射**。用户删除某个文件夹下全部录屏后，缓存里的旧文件夹仍留在首页，点进去却是 0 个视频。

日志证据：`Loaded 3 folders from cache instantly` → `Removed 2 stale cache entries` → `Fast scan completed: 2 folders`（无后续富化发射）。

**当前实现（`FolderListViewModel.loadVideoFolders`）**：

```kotlin
val displayedByPath = _allVideoFolders.value.associateBy { it.path }
val mergedFolders = fastFolders.map { fast ->
  if (fast.totalDuration > 0) fast
  else displayedByPath[fast.path]
    ?.takeIf { it.totalDuration > 0 }
    ?.let { fast.copy(totalDuration = it.totalDuration) }
    ?: fast
}
_allVideoFolders.value = mergedFolders   // 真实集合始终发射
```

先按 `path` 补回已知时长再发射：集合以真实快扫为准（幽灵文件夹消失），已有时长不归零（chip 不闪），仅新增/缓存缺失的文件夹保持 0 并等待富化。

> 维护约束：不要再引入「有缓存就跳过快扫集合发射」的短路；「集合真实性」和「时长不闪」必须同时满足，靠补时长而非拦截发射来解决。

---

## 4. 拖动排序与边缘自动滚动

### reorderable 3.0.0 的集成要点

- 只在 `VideoSortType.Custom` 下显示拖动手柄（`Modifier.draggableHandle()`），普通浏览完全不受影响。
- `items(key = ...)` 与 `ReorderableItem(key = ...)` 必须一致；`onReorder(from, to)` 回调的 index 由 `VideoListViewModel` 映射回 path 顺序。
- **`animateItem` 只能有一层**：库通过 `ReorderableItem` 的 `animateItemModifier` 参数应用，若在 `modifier` 上再叠一层，拖动避让会变成「一格一格跳」。当前统一传 `placementSpec = spring(NoBouncy, StiffnessMediumLow)`。
- **缩略图预取**：`LaunchedEffect(prefetchVideoId)` 以稳定 video id 为 key，从 `rememberUpdatedState(videosWithInfo)` 读取当前下标；若用 `index` 作 key，拖动时每行下标每帧变化会导致全表预取取消+重启，产生磁盘 I/O 风暴与卡顿。
- **排序映射 O(n)**：`videosWithPlaybackInfo.associateBy { it.video.id }` 替代 `find { ... }`，避免大目录 O(n²)。

### SmoothScrollState（边缘自动滚动）

反编译 `sh.calvin.reorderable` 3.0.0 确认：边缘自动滚动由一串独立的 `animateScrollBy(diff, tween(100ms, LinearEasing))` 组成，段与段之间存在协程调度空档。调速度或阈值无法消除空档，问题不是「快/慢」而是「不连贯」。

`SmoothScrollState` 只包装传给 `rememberScroller` 的 `ScrollableState`：

- 覆写 `scroll`，把库每帧的 `scrollBy(delta)` 收进 `pendingDelta` 而不立即应用；
- 常驻 `withFrameNanos` pump 每帧调用 `delegate.dispatchRawDelta(step)`；
- 段间无新 delta 且 `framesSinceRequest < 4` 时按衰减残速 `residualVelocity *= 0.7f` 继续滚动，桥接空档；
- 拖动停止后 pump 自动取消，无常驻逐帧开销。

真实 `listState` 仍由 `LazyColumn` 与 `rememberReorderableLazyListState` 使用，用户抛掷和拖拽换位不受影响。

---

## 5. 排序切换动画：从「抖」到 Windows 刷新式（123 → 127）

这是本分支迭代次数最多的一块，**不要回退到中间方案**。

| 版本 | 实现 | 为什么不行 |
|---|---|---|
| 123 | `isSortChanging` + `snap()`，整表 `alpha 0.55→1` + `translationY 8dp→0` 150ms | 整表先暗再下沉回弹 = 肉眼「抖一下」；`isSortChanging` 由 `LaunchedEffect` 写回，下一次任意重组就变回 `spring`，已在归位的行被弹簧再拉一次 |
| 125 | 删除整表 `graphicsLayer`，`remember(sortKey) { mutableStateOf(true) }` 同帧启用 `snap()` | 仍复用相同 item key，Compose 逐行重排，视觉还是逐行挪动 |
| 126 | composition 阶段记锚点，两帧后 `scrollToItem` 校正 | 解决「在顶部点排序跳到底部」，但逐行重排感仍在 |
| **127** | **行 key 加排序前缀，整表换代重绘 + composition 阶段锁位置** | **通过真机验证** |

### 127 当前实现（`VideoListScreen.VideoListContent`）

```kotlin
val sortKey = Pair(videoSortType, videoSortOrder)
val rowKeyPrefix = remember(sortKey) { "${sortKey.first.name}_${sortKey.second.name}_" }

val sortScrollAnchor = remember(sortKey) {
  val anchor = listState.firstVisibleItemIndex to
    listState.firstVisibleItemScrollOffset.coerceAtLeast(0)
  listState.requestScrollToItem(anchor.first, anchor.second)
  anchor
}
LaunchedEffect(sortKey, sortScrollAnchor) {
  withFrameNanos {}
  withFrameNanos {}
  if (listState.firstVisibleItemIndex != sortScrollAnchor.first ||
      listState.firstVisibleItemScrollOffset != sortScrollAnchor.second) {
    listState.scrollToItem(sortScrollAnchor.first, sortScrollAnchor.second)
  }
}

// items() 与 ReorderableItem() 都使用 rowKeyPrefix + video.id
// animateItem 恒定使用 reorderPlacementSpec（拖动避让用）
```

**原理**：Windows 右键刷新时桌面所有图标作废重绘，没有任何图标被「移动」过去。给行 key 加 `${sortType}_${sortOrder}_` 前缀后，排序切换瞬间所有旧 key 消失、新 key 一次性新建，没有任何行被复用，因此不存在 placement 插值、spring 抢跑或滚动锚定逐行拉扯。`requestScrollToItem` 在 composition 阶段发出，使新表首帧就布局在原滚动位置，避免「先回顶再跳回」；两帧后的校正兜住 LazyList 的 anchoring 漂移。

**为什么不影响拖动排序**：拖动只改 `customOrder`，不改 `sortKey`，所以 `rowKeyPrefix` 与所有行 key 保持稳定，柔和避让 spring 与边缘自动滚动照旧。

> 维护约束：
> - 不要恢复 `snap()`/`spring` 条件切换或整表 alpha / translationY 动画。
> - `items` 和 `ReorderableItem` 的 key 必须同步加 `rowKeyPrefix`，否则 reorderable 状态错位。
> - 排序切换时**保持当前滚动位置**，不回顶、不跳底。

---

## 6. 共用排序弹窗紧凑化（124）

`SortDialog` 被三处调用：

- `ui/browser/videolist/VideoListScreen.kt` → `VideoSortDialog`（5 种排序方式 + 顺序 + 5 个显示字段）
- `ui/browser/folderlist/FolderListScreen.kt` → `FolderSortDialog`（3 种排序方式 + 顺序 + 5 个显示字段；132 起无 `viewModeSelector`，`showSortOptions = true`）
- `ui/browser/filesystem/FileSystemBrowserScreen.kt` → `FileSystemSortDialog`（树状视图，中文标签，Chip 自动换行，保留视图模式回退开关）

改动要点：`BasicAlertDialog + Surface` 替代 `AlertDialog + 空按钮栏`，右上角 32dp ✕ 关闭；标题 `titleMedium`(16sp)；`CompactChoiceChip` 36dp 高（18dp 图标 + 14sp 文字）；「顺序」与「视图模式」用 `CompactInlineChoices` 行内前缀标签 + 两个 Chip；显示字段 `FilterChip` 12sp；内容区 `heightIn(max = 460.dp)` 可滚动，短屏不溢出。

> 维护约束：三处共用同一组件，改动需兼顾长标签；首页 `FolderSortDialog` 固定 `showSortOptions = true` 且不传 `viewModeSelector`。另外首页点「树状视图」后切换的是 `FileSystemBrowserScreen`，它自带独立的 `FileSystemSortDialog`；129 已将其文案统一为中文，后续修改「显示字段」文案时需同步 `FolderListScreen.FolderSortDialog` 与 `FileSystemBrowserScreen.FileSystemSortDialog` 两处，避免出现中英混排。

> 视图模式约束：`folderViewMode` 默认 `AlbumView`（文件夹视图）。132 起首页弹窗不再提供视图模式切换，树状视图弹窗保留「文件夹视图 / 树状视图」开关用于回退，避免历史已切到 `FileManager` 的设备无法返回。不要把视图模式切换加回首页弹窗。

> 悬浮按钮约束：`FolderListScreen`（131 之前）与 `FileSystemBrowserScreen`（131）的 `floatingActionButton` 均已置空，两种视图都不显示 `MediaActionFab` 大播放图标。新增首页快捷入口请走顶栏菜单，不要只在其中一种视图里把 FAB 加回来。

---

## 7. 戏曲名竖排叠加层与标记存储（133）

**需求约束**：仅对画面没有烧录剧名的戏曲视频显示；剧名从文件名读取，保留「豫剧 卷席筒」这类剧种前缀与空格、去掉集数后缀；放在视频画面左侧竖排，不进黑边，左侧挖孔水平内缩避让，优先不挡画面；设置里提供总开关与批量标记入口。

**为什么用显示名做标记键**：播放器接收的 intent data 是 `resolveUri()` 解析后的可播放 URI，mpv 的 `path` 属性可能是 `file://`、解码后的绝对路径或 `content://`；而 `PlayerActivity` 通过 `force-media-title` 把 MediaStore `DISPLAY_NAME` 暴露为 `media-title`，与列表 `Video.displayName` 完全一致。因此 `opera_title_mark` 以 `displayName` 为主键，避免路径形态差异导致标记失效。

**数据链路**：
- `MpvExDatabase` v5 + `MIGRATION_4_5` 新建 `opera_title_mark(displayName TEXT PRIMARY KEY, markedAt INTEGER NOT NULL)`；`App.onCreate()` 在 `applicationScope` 中异步 `refresh()` 到 `OperaTitleMarkRepository.markedNames` 内存 StateFlow。
- 列表多选底栏（`BrowserBottomBar` 的 `showMarkOperaTitle = true`）与「管理戏曲名标记」页共同写同一 Repository；写操作后重新读表刷新 StateFlow，播放器与设置页重组即时生效。
- `PlayerPreferences.showOperaTitle`（默认 false）是总开关；`PlayerControls` 里 `mediaTitle in markedNames` 才显示叠加层。

**画面左侧定位**（`OperaTitleOverlay.kt`）：
- `MPVView.observedProps` 新增 `path`、`video-out-params/dw`、`video-out-params/dh`（`MPV_FORMAT_INT64`），`PlayerControls` 收集后按 fit 规则算出内容宽 `contentW` 与左缘 `videoLeft`；取不到 dw/dh 时兜底 `video-params/aspect`。
- 水平位置 `min(max(videoLeft, cutoutLeft) + 12dp, containerW * 0.42f)`：左边取画面左缘与挖孔安全区左侧的较大值，既不会落进左侧黑边，也会在横屏挖孔机上水平内缩避让；`cutoutLeft` 来自 `ViewCompat.getRootWindowInsets(localView)?.getInsets(displayCutout)?.left`，旋转后在下一帧重读一次。
- 逐字 `Column` 竖排（不旋转 90°），词间留空隙；半透明黑底 + 浅金字 + 细金边；字号与行高按可用高度和字符数自适应，长剧名不溢出。
- **不添加任何 clickable / pointerInput**，触摸直接穿透到 `GestureHandler`；134 起戏曲名**常显**，不随控制栏 / Sheet / Panel 隐藏，仅由开关与标记状态驱动 `AnimatedVisibility`。**无背景胶囊 / 边框 / padding**，只绘制白色文字 + 柔和黑色阴影（`blurRadius = 3.dp.toPx()`）以适配深浅两种画面。
- **137 分层排版 / 141 去竖线**：首词命中 `OperaTitleUtils.isGenre()`（43 个剧种，按长度降序匹配）时，剧种 140 起用 15sp Bold / 17.44dp 步进、白色 90%（137~139 为 14.6sp Medium / 17dp）；剧名 140 起用 18sp Bold / 20.83dp 步进、纯白（138~139 为 19sp / 22dp，137 为 22sp / 26dp）。137~140 中间画 1.5×18dp 白色 78% 竖线、上下各留 8dp；**141 起去掉竖线，改为 18dp 纯段落间距**（`sectionGapBase`，约一个字高），呈现「京剧 春草闯堂」纯文字竖排。无剧种前缀时整段按大剧名显示、不留段落间距。总高度超画面 80% 时按 `scale = maxOverlayHeight / baseHeight` 等比收缩两段字号、字距与留白。注意 `stepPx` 是像素，转 `TextUnit.Sp` 必须除以 `density.density * density.fontScale`，否则字号被放大 `density` 倍。
- **139/140 内置字体**：`res/font/source_han_sans_sc_bold.ttf`（思源黑体 / Noto Sans SC，wght=700，剧种；140 由 Medium 换为 Bold）与 `res/font/source_han_serif_sc_bold.ttf`（思源宋体 / Noto Serif SC，wght=700，剧名）由 Google Fonts 可变字体实例化并子集化生成（GB2312 6763 汉字 + ASCII + 常用标点，7542 码位）。`OperaTitleOverlay` 顶部定义 `GenreFontFamily` / `NameFontFamily`，两段 `Text` 分别显式传入 `fontFamily`；因显式参数优先级高于 `style`，不会被主题默认字体覆盖。子集外的生僻字由 Android 字体回退机制用系统字体补字，不影响显示。若后续要扩充字库，用 `fontTools` 重新 subset 并同步改 `name` 表与 `OS/2.usWeightClass`。

> 字号换算坑：`stepPx` 已是像素，转 `TextUnit.Sp` 必须除以 `density.density * density.fontScale`（`pxToSp`）。只除 `fontScale` 会让实际字号再乘一次 `density`（约 3 倍），134 的截图大字就是这个原因。

**解析规则**（`OperaTitleUtils.parse()`）：去扩展名 → `_`/`-` 归一为空格 → 删除符号（`[^\p{L}\p{N}\s]+`，含 `《》「」【】·()`）→ 最多 5 轮剥离尾部 `第N集/部/场/回/折/段/期`、`上集/下集`、`全本/全集/完整版`、`高清/超清/蓝光/1080P/720P/480P/4K`、`EP02`、`01` 等 → 删除所有剩余数字与符号（`[^\p{L}\s]+`，只留文字与空格）→ 合并连续空白 → 若以常见剧种开头且缺空格则补一个空格。例如 `京剧春草闯堂202.mp4` → `京剧 春草闯堂`、`《豫剧 卷席筒》第3集.mp4` → `豫剧 卷席筒`。

**底栏 T 图标状态色**（`OperaTitleMarkState`）：`ALL` 亮金色 `#F0B429`、`PARTIAL` 同色 60% 透明度、`NONE` 保持 `colorScheme.secondary`，在视频列表多选时即时反映所选视频的标记状态。

> 维护约束：
> - 不要改用 `mpv path` 作为标记键，也不要在升级 Room 时移除 `MIGRATION_4_5`，否则会触发 `fallbackToDestructiveMigration()` 清空历史播放记录。
> - 叠加层不要加 `clickable`，否则会拦截播放器手势；也不要把位置改成固定 `parent.start + 12dp`，否则在竖屏/非全屏比例下会落进黑边或压到挖孔。
> - 名字规则按用户要求**只保留文字与空格、不含数字和符号**；若将来需要显示阿拉伯数字（如「2012版」），需同步调整 `OperaTitleUtils.lettersAndSpacesOnly`，并重新验证文件名尾缀剥离顺序（先剥离含数字的集数再删数字，否则 `第3集` 会变成 `第集`）。

---

## 8. 构建、版本与签名

- `preview` 变体继承 `release`，使用 debug 签名，`applicationIdSuffix = ".test123"`，`abiFilters` 仅 `arm64-v8a`。
- 版本号：`versionNameSuffix = "-${getCommitCount()}"`，`getCommitCount()` 执行 `git rev-list --count HEAD`。**必须完整历史**（CI `fetch-depth: 0`；本地勿用浅 clone，否则出现 `1.2.0-2` 这类错误后缀）。
- 签名：本地 preview 包证书 SHA-256 `3df790d2…efa8e6df5`；CI 包签名不同，两者不能互相覆盖安装，切换来源需先卸载。
- 日志：已去掉时间戳前缀，保留 TAG 与关键节点（`Fast scan completed`、`Background enrichment completed`、`Removed N stale cache entries` 等），便于按日志定位两阶段加载问题。

---

## 9. 回归验证清单

| 场景 | 操作 | 预期 |
|---|---|---|
| 有缓存冷启动 | 打开首页 | 文件夹与时长 chip 一次到位，无 `--:--` → 时长跳变，无文件夹列表重排 |
| 无缓存冷启动 | 清除应用数据后打开首页 | `Saved 0 folders to cache` → `Fast scan completed` → `Background enrichment completed`；已缓存时长的文件夹首屏完整，其余 `--:--` 约 800ms 内补全 |
| 幽灵文件夹 | 删除某文件夹内全部视频后回首页 | 该文件夹立即消失；点开无视频的文件夹不会出现 |
| 排序切换刷新 | 在列表顶部 / 中段切换排序方式与升降序 | 整表瞬时重绘，无淡入、无位移、无逐行滑动；滚动位置保持不变 |
| 自定义拖动 | 选「自定义」并长按拖动手柄 | 跟手、避让柔和；拖到屏幕边缘连续滚动不卡顿；顺序重启后保留 |
| 排序弹窗 | 打开视频排序 / 首页排序 / 树状视图排序 | 弹窗紧凑、选项全部可见、窄屏不挤压、右上角 ✕ 可关闭，文案全中文 |
| 首页视图模式 | 打开首页排序弹窗 | 不出现「视图模式」行，默认文件夹视图，弹窗更矮 |
| 树状视图回退 | 若此前已切到树状视图，打开其排序弹窗选「文件夹视图」 | 能正常回到首页文件夹视图，不卡住 |
| 戏曲名标记与显示 | 视频列表多选 → 底栏「T」标记；播放器设置打开「显示戏曲名」后播放该视频 | 竖排显示「京剧 春草闯堂」样式（无符号、无数字、无集数后缀、剧种后补空格；剧种 15sp 思源黑体 Bold + 18dp 间距 + 剧名 18sp 思源宋体 Bold、无竖线、无背景胶囊），位于画面左侧内、避开挖孔与手势；控制栏弹出时仍常显；未标记或开关关闭时不显示，底栏 T 图标按标记状态变色 |
| 数据库升级 | 从 132（DB v4）覆盖安装 133 | 历史播放记录 / 收藏 / 播放列表保留，仅新增 `opera_title_mark` 表 |
