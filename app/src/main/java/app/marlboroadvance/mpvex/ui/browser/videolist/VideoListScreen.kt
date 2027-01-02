package app.marlboroadvance.mpvex.ui.browser.videolist

import android.content.Intent
import android.os.Environment
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import app.marlboroadvance.mpvex.database.repository.OperaTitleMarkRepository
import app.marlboroadvance.mpvex.domain.media.model.Video
import app.marlboroadvance.mpvex.domain.thumbnail.ThumbnailRepository
import app.marlboroadvance.mpvex.preferences.AppearancePreferences
import app.marlboroadvance.mpvex.preferences.BrowserPreferences
import app.marlboroadvance.mpvex.preferences.GesturePreferences
import app.marlboroadvance.mpvex.preferences.PlayerPreferences
import app.marlboroadvance.mpvex.preferences.SortOrder
import app.marlboroadvance.mpvex.preferences.VideoSortType
import app.marlboroadvance.mpvex.preferences.preference.collectAsState
import app.marlboroadvance.mpvex.presentation.Screen
import app.marlboroadvance.mpvex.presentation.components.pullrefresh.PullRefreshBox
import app.marlboroadvance.mpvex.ui.browser.cards.VideoCard
import app.marlboroadvance.mpvex.ui.browser.components.BrowserBottomBar
import app.marlboroadvance.mpvex.ui.browser.components.OperaTitleMarkState
import app.marlboroadvance.mpvex.ui.browser.components.BrowserTopBar
import app.marlboroadvance.mpvex.ui.browser.dialogs.AddToPlaylistDialog
import app.marlboroadvance.mpvex.ui.browser.dialogs.DeleteConfirmationDialog
import app.marlboroadvance.mpvex.ui.browser.dialogs.FileOperationProgressDialog
import app.marlboroadvance.mpvex.ui.browser.dialogs.FolderPickerDialog
import app.marlboroadvance.mpvex.ui.browser.dialogs.LoadingDialog
import app.marlboroadvance.mpvex.ui.browser.dialogs.RenameDialog
import app.marlboroadvance.mpvex.ui.browser.dialogs.SortDialog
import app.marlboroadvance.mpvex.ui.browser.dialogs.VisibilityToggle
import app.marlboroadvance.mpvex.ui.browser.selection.SelectionManager
import app.marlboroadvance.mpvex.ui.browser.selection.rememberSelectionManager
import app.marlboroadvance.mpvex.ui.browser.states.EmptyState
import app.marlboroadvance.mpvex.ui.utils.LocalBackStack
import app.marlboroadvance.mpvex.utils.media.CopyPasteOps
import app.marlboroadvance.mpvex.utils.media.MediaUtils
import app.marlboroadvance.mpvex.utils.sort.SortUtils
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import my.nanihadesuka.compose.LazyColumnScrollbar
import my.nanihadesuka.compose.ScrollbarSettings
import org.koin.compose.koinInject
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import sh.calvin.reorderable.rememberScroller
import java.io.File
import kotlin.math.roundToInt

@Serializable
data class VideoListScreen(
  private val bucketId: String,
  private val folderName: String,
) : Screen {
  @Composable
  override fun Content() {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val backstack = LocalBackStack.current
    val browserPreferences = koinInject<BrowserPreferences>()
    val playerPreferences = koinInject<PlayerPreferences>()
    val operaTitleMarkRepository = koinInject<OperaTitleMarkRepository>()
    val markedOperaNames by operaTitleMarkRepository.markedNames.collectAsState()
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current

    // ViewModel
    val viewModel: VideoListViewModel =
      viewModel(
        key = "VideoListViewModel_$bucketId",
        factory = VideoListViewModel.factory(context.applicationContext as android.app.Application, bucketId),
      )
    val videos by viewModel.videos.collectAsState()
    val videosWithPlaybackInfo by viewModel.videosWithPlaybackInfo.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val recentlyPlayedFilePath by viewModel.recentlyPlayedFilePath.collectAsState()
    val playlistMode by playerPreferences.playlistMode.collectAsState()
    val videosWereDeletedOrMoved by viewModel.videosWereDeletedOrMoved.collectAsState()

    // Sorting
    val videoSortType by browserPreferences.videoSortType.collectAsState()
    val videoSortOrder by browserPreferences.videoSortOrder.collectAsState()
    val customOrder by viewModel.customOrder.collectAsState()
    val isCustomSort = videoSortType == VideoSortType.Custom
    val sortedVideosWithInfo =
      remember(videosWithPlaybackInfo, videoSortType, videoSortOrder, customOrder) {
        val allVideos = videosWithPlaybackInfo.map { it.video }
        val sortedVideos =
          if (videoSortType == VideoSortType.Custom) {
            SortUtils.sortVideosByCustomOrder(allVideos, customOrder)
          } else {
            SortUtils.sortVideos(allVideos, videoSortType, videoSortOrder)
          }
        // Maintain the playback info mapping in O(n) instead of O(n^2):
        // a repeated linear find() on every sort change stalled large folders.
        val infoById = videosWithPlaybackInfo.associateBy { it.video.id }
        sortedVideos.map { video ->
          infoById[video.id] ?: VideoWithPlaybackInfo(video)
        }
      }

    // Selection manager
    val selectionManager =
      rememberSelectionManager(
        items = sortedVideosWithInfo.map { it.video },
        getId = { it.id },
        onDeleteItems = { viewModel.deleteVideos(it) },
        onRenameItem = { video, newName -> viewModel.renameVideo(video, newName) },
        onOperationComplete = { viewModel.refresh() },
      )

    // UI State
    val isRefreshing = remember { mutableStateOf(false) }
    val sortDialogOpen = rememberSaveable { mutableStateOf(false) }
    val deleteDialogOpen = rememberSaveable { mutableStateOf(false) }
    val renameDialogOpen = rememberSaveable { mutableStateOf(false) }
    val addToPlaylistDialogOpen = rememberSaveable { mutableStateOf(false) }
    val operaTitleMarkDialogOpen = rememberSaveable { mutableStateOf(false) }

    // Copy/Move state
    val folderPickerOpen = rememberSaveable { mutableStateOf(false) }
    val operationType = remember { mutableStateOf<CopyPasteOps.OperationType?>(null) }
    val progressDialogOpen = rememberSaveable { mutableStateOf(false) }
    val operationProgress by CopyPasteOps.operationProgress.collectAsState()

    // Private space state
    val movingToPrivateSpace = rememberSaveable { mutableStateOf(false) }
    val showPrivateSpaceCompletionDialog = rememberSaveable { mutableStateOf(false) }
    val privateSpaceMovedCount = remember { mutableIntStateOf(0) }

    val displayFolderName = videos.firstOrNull()?.bucketDisplayName ?: folderName

    val selectedOperaNames = selectionManager.getSelectedItems().map { it.displayName }
    val markedSelectedCount = selectedOperaNames.count { it in markedOperaNames }
    val operaTitleMarkState =
      when {
        selectedOperaNames.isNotEmpty() && markedSelectedCount == selectedOperaNames.size -> OperaTitleMarkState.ALL
        markedSelectedCount > 0 -> OperaTitleMarkState.PARTIAL
        else -> OperaTitleMarkState.NONE
      }

    // Predictive back: Only intercept when in selection mode
    BackHandler(enabled = selectionManager.isInSelectionMode) {
      selectionManager.clear()
    }

    // Listen for lifecycle resume events and refresh videos when coming into focus
    DisposableEffect(lifecycleOwner) {
      val observer =
        LifecycleEventObserver { _, event ->
          if (event == Lifecycle.Event.ON_RESUME) {
            viewModel.refresh()
          }
        }
      lifecycleOwner.lifecycle.addObserver(observer)
      onDispose {
        lifecycleOwner.lifecycle.removeObserver(observer)
      }
    }

    Scaffold(
      topBar = {
        BrowserTopBar(
          title = displayFolderName,
          isInSelectionMode = selectionManager.isInSelectionMode,
          selectedCount = selectionManager.selectedCount,
          totalCount = sortedVideosWithInfo.size,
          onBackClick = {
            if (selectionManager.isInSelectionMode) {
              selectionManager.clear()
            } else {
              backstack.removeLastOrNull()
            }
          },
          onCancelSelection = { selectionManager.clear() },
          onSortClick = { sortDialogOpen.value = true },
          isSingleSelection = selectionManager.isSingleSelection,
          onInfoClick = {
            if (selectionManager.isSingleSelection) {
              val video = selectionManager.getSelectedItems().firstOrNull()
              if (video != null) {
                val intent = Intent(context, app.marlboroadvance.mpvex.ui.mediainfo.MediaInfoActivity::class.java)
                intent.action = Intent.ACTION_VIEW
                intent.data = video.uri
                context.startActivity(intent)
                selectionManager.clear()
              }
            }
          },
          onShareClick = { selectionManager.shareSelected() },
          onPlayClick = { selectionManager.playSelected() },
          onSelectAll = { selectionManager.selectAll() },
          onInvertSelection = { selectionManager.invertSelection() },
          onDeselectAll = { selectionManager.clear() },
        )
      },
      bottomBar = {
        BrowserBottomBar(
          isSelectionMode = selectionManager.isInSelectionMode,
          onCopyClick = {
            operationType.value = CopyPasteOps.OperationType.Copy
            folderPickerOpen.value = true
          },
          onMoveClick = {
            operationType.value = CopyPasteOps.OperationType.Move
            folderPickerOpen.value = true
          },
          onRenameClick = { renameDialogOpen.value = true },
          onDeleteClick = { deleteDialogOpen.value = true },
          onAddToPlaylistClick = { addToPlaylistDialogOpen.value = true },
          onMarkOperaTitleClick = { operaTitleMarkDialogOpen.value = true },
          showRename = selectionManager.isSingleSelection,
          showMarkOperaTitle = true,
          operaTitleMarkState = operaTitleMarkState,
        )
      },
    ) { padding ->
      val autoScrollToLastPlayed by browserPreferences.autoScrollToLastPlayed.collectAsState()

      VideoListContent(
        videosWithInfo = sortedVideosWithInfo,
        isLoading = isLoading && videos.isEmpty(),
        isRefreshing = isRefreshing,
        recentlyPlayedFilePath = recentlyPlayedFilePath,
        videosWereDeletedOrMoved = videosWereDeletedOrMoved,
        autoScrollToLastPlayed = autoScrollToLastPlayed,
        onRefresh = { viewModel.refresh() },
        selectionManager = selectionManager,
        onVideoClick = { video ->
          if (selectionManager.isInSelectionMode) {
            selectionManager.toggle(video)
          } else if (playlistMode) {
            // Play the queue in the exact order currently shown on screen, so
            // next/previous and repeat-all follow the active sort (title/date/
            // size/duration) instead of the player's filename fallback.
            MediaUtils.playVideos(
              context = context,
              videos = sortedVideosWithInfo.map { it.video },
              startVideo = video,
              launchSource = "video_list",
            )
          } else {
            MediaUtils.playFile(video, context, "video_list")
          }
        },
        onVideoLongClick = { video -> selectionManager.toggle(video) },
        isCustomSort = isCustomSort,
        videoSortType = videoSortType,
        videoSortOrder = videoSortOrder,
        onReorder = { from, to ->
          val newOrder = sortedVideosWithInfo.map { it.video.path }.toMutableList()
          if (from in newOrder.indices && to in newOrder.indices && from != to) {
            val moved = newOrder.removeAt(from)
            newOrder.add(to, moved)
            viewModel.setCustomOrder(newOrder)
          }
        },
        modifier = Modifier.padding(padding),
      )

      // Sort Dialog
      VideoSortDialog(
        isOpen = sortDialogOpen.value,
        onDismiss = { sortDialogOpen.value = false },
        sortType = videoSortType,
        sortOrder = videoSortOrder,
        onSortTypeChange = { browserPreferences.videoSortType.set(it) },
        onSortOrderChange = { browserPreferences.videoSortOrder.set(it) },
      )

      // Delete Dialog
      DeleteConfirmationDialog(
        isOpen = deleteDialogOpen.value,
        onDismiss = { deleteDialogOpen.value = false },
        onConfirm = { selectionManager.deleteSelected() },
        itemType = "video",
        itemCount = selectionManager.selectedCount,
      )

      // Opera title mark dialog (batch mark / unmark)
      if (operaTitleMarkDialogOpen.value) {
        val selectedNames = selectionManager.getSelectedItems().map { it.displayName }
        val allMarked = operaTitleMarkState == OperaTitleMarkState.ALL
        AlertDialog(
          onDismissRequest = { operaTitleMarkDialogOpen.value = false },
          title = { Text("戏曲名标记") },
          text = {
            Text(
              if (allMarked) {
                "已选 ${selectedNames.size} 个视频，均标记为画面无烧录戏曲名。取消标记后播放时不再显示叠加戏曲名。"
              } else {
                "将已选 ${selectedNames.size} 个视频标记为画面无烧录戏曲名。打开「显示戏曲名」开关后，播放时从文件名读取剧名（如「豫剧 卷席筒」）竖排在画面左侧。"
              },
            )
          },
          confirmButton = {
            TextButton(
              onClick = {
                operaTitleMarkDialogOpen.value = false
                coroutineScope.launch {
                  if (allMarked) {
                    operaTitleMarkRepository.unmark(selectedNames)
                  } else {
                    operaTitleMarkRepository.mark(selectedNames)
                  }
                  selectionManager.clear()
                }
              },
            ) {
              Text(if (allMarked) "取消标记" else "标记为无戏曲名")
            }
          },
          dismissButton = {
            TextButton(onClick = { operaTitleMarkDialogOpen.value = false }) {
              Text("关闭")
            }
          },
        )
      }

      // Rename Dialog
      if (renameDialogOpen.value && selectionManager.isSingleSelection) {
        val video = selectionManager.getSelectedItems().firstOrNull()
        if (video != null) {
          val baseName = video.displayName.substringBeforeLast('.')
          val extension = "." + video.displayName.substringAfterLast('.', "")
          RenameDialog(
            isOpen = true,
            onDismiss = { renameDialogOpen.value = false },
            onConfirm = { newName -> selectionManager.renameSelected(newName) },
            currentName = baseName,
            itemType = "file",
            extension = if (extension != ".") extension else null,
          )
        }
      }

      // Folder Picker Dialog
      FolderPickerDialog(
        isOpen = folderPickerOpen.value,
        currentPath =
          videos.firstOrNull()?.let { File(it.path).parent }
            ?: Environment.getExternalStorageDirectory().absolutePath,
        onDismiss = { folderPickerOpen.value = false },
        onFolderSelected = { destinationPath ->
          folderPickerOpen.value = false
          val selectedVideos = selectionManager.getSelectedItems()
          if (selectedVideos.isNotEmpty() && operationType.value != null) {
            progressDialogOpen.value = true
            coroutineScope.launch {
              when (operationType.value) {
                is CopyPasteOps.OperationType.Copy -> {
                  CopyPasteOps.copyFiles(context, selectedVideos, destinationPath)
                }

                is CopyPasteOps.OperationType.Move -> {
                  CopyPasteOps.moveFiles(context, selectedVideos, destinationPath)
                }

                else -> {}
              }
            }
          }
        },
      )

      // File Operation Progress Dialog
      if (operationType.value != null) {
        FileOperationProgressDialog(
          isOpen = progressDialogOpen.value,
          operationType = operationType.value!!,
          progress = operationProgress,
          onCancel = {
            CopyPasteOps.cancelOperation()
          },
          onDismiss = {
            progressDialogOpen.value = false
            // Set flag if move operation was successful
            if (operationType.value is CopyPasteOps.OperationType.Move &&
              operationProgress.isComplete &&
              operationProgress.error == null
            ) {
              viewModel.setVideosWereDeletedOrMoved()
            }
            operationType.value = null
            selectionManager.clear()
            viewModel.refresh()
          },
        )
      }

      // Private Space Loading Dialog
      LoadingDialog(
        isOpen = movingToPrivateSpace.value,
        message = "正在移至私密空间...",
      )

      // Private Space Completion Dialog
      if (showPrivateSpaceCompletionDialog.value) {
        androidx.compose.material3.AlertDialog(
          onDismissRequest = { showPrivateSpaceCompletionDialog.value = false },
          title = {
            Text(
              text = "已移至私密空间",
              style = MaterialTheme.typography.headlineSmall,
            )
          },
          text = {
            Text(
              text =
                "成功将 ${privateSpaceMovedCount.intValue} 个视频移至私密空间。\n\n" +
                  "要访问私密空间，请长按主屏幕顶部的应用名称。",
              style = MaterialTheme.typography.bodyMedium,
            )
          },
          confirmButton = {
            androidx.compose.material3.Button(
              onClick = { showPrivateSpaceCompletionDialog.value = false },
            ) {
              Text("关闭")
            }
          },
        )
      }

      // Add to Playlist Dialog
      AddToPlaylistDialog(
        isOpen = addToPlaylistDialogOpen.value,
        videos = selectionManager.getSelectedItems(),
        onDismiss = { addToPlaylistDialogOpen.value = false },
        onSuccess = {
          selectionManager.clear()
          viewModel.refresh()
        },
      )
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VideoListContent(
  videosWithInfo: List<VideoWithPlaybackInfo>,
  isLoading: Boolean,
  isRefreshing: androidx.compose.runtime.MutableState<Boolean>,
  recentlyPlayedFilePath: String?,
  videosWereDeletedOrMoved: Boolean,
  autoScrollToLastPlayed: Boolean,
  onRefresh: suspend () -> Unit,
  selectionManager: SelectionManager<Video, Long>,
  onVideoClick: (Video) -> Unit,
  onVideoLongClick: (Video) -> Unit,
  isCustomSort: Boolean,
  videoSortType: VideoSortType,
  videoSortOrder: SortOrder,
  onReorder: (Int, Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  // Windows Explorer "Refresh" style: when the sort mode/order changes, every
  // row key is regenerated so the whole visible list is disposed and laid out
  // fresh in one pass. No row is reused, so there is no placement/spring
  // interpolation and no per-row sliding — the list simply redraws as a whole.
  // Drag-to-reorder never touches sortKey, so its keys stay stable and the
  // soft displacement spring keeps working unchanged.
  val sortKey = Pair(videoSortType, videoSortOrder)
  val rowKeyPrefix = remember(sortKey) { "${sortKey.first.name}_${sortKey.second.name}_" }

  val thumbnailRepository = koinInject<ThumbnailRepository>()
  val gesturePreferences = koinInject<GesturePreferences>()
  val tapThumbnailToSelect by gesturePreferences.tapThumbnailToSelect.collectAsState()
  val density = LocalDensity.current
  val thumbWidthDp = 128.dp
  val aspect = 16f / 9f
  val thumbWidthPx = with(density) { thumbWidthDp.roundToPx() }
  val thumbHeightPx = (thumbWidthPx / aspect).roundToInt()

  when {
    isLoading && videosWithInfo.isEmpty() -> {
      Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
      ) {
        CircularProgressIndicator(
          modifier = Modifier.size(48.dp),
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }

    videosWithInfo.isEmpty() && !isLoading && videosWereDeletedOrMoved -> {
      Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
      ) {
        EmptyState(
          icon = Icons.Filled.VideoLibrary,
          title = "此文件夹中没有视频",
          message = "您添加到此文件夹的视频将显示在这里",
        )
      }
    }

    else -> {
      // Calculate initial scroll position to avoid jank (like MX Player)
      val initialScrollIndex =
        remember(videosWithInfo, recentlyPlayedFilePath, autoScrollToLastPlayed) {
          if (autoScrollToLastPlayed && recentlyPlayedFilePath != null && videosWithInfo.isNotEmpty()) {
            val index = videosWithInfo.indexOfFirst { it.video.path == recentlyPlayedFilePath }
            if (index >= 0) index else 0
          } else {
            0
          }
        }

      val listState =
        rememberLazyListState(
          initialFirstVisibleItemIndex = initialScrollIndex,
          initialFirstVisibleItemScrollOffset = 0,
        )

      // Remember the visible scroll position on the exact frame the sort key
      // changes (composition happens before layout, so this is still the old
      // position). Request it during composition so the freshly keyed list is
      // laid out at the same place on its very first frame, with no "jump to
      // top then jump back" flicker; the frame guard below catches any later
      // drift from LazyList scroll anchoring.
      val sortScrollAnchor =
        remember(sortKey) {
          val anchor =
            listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset.coerceAtLeast(0)
          listState.requestScrollToItem(anchor.first, anchor.second)
          anchor
        }
      LaunchedEffect(sortKey, sortScrollAnchor) {
        withFrameNanos {}
        withFrameNanos {}
        if (listState.firstVisibleItemIndex != sortScrollAnchor.first ||
          listState.firstVisibleItemScrollOffset != sortScrollAnchor.second
        ) {
          listState.scrollToItem(sortScrollAnchor.first, sortScrollAnchor.second)
        }
      }

      val coroutineScope = rememberCoroutineScope()

      // Auto-scroll / reorder changes item `index` on every frame. Prefetch
      // effects keyed by index would all be cancelled and restarted each move,
      // triggering a storm of thumbnail disk I/O — a major source of jerk.
      // Keep a stable, always-current snapshot instead.
      val videosForPrefetch = rememberUpdatedState(videosWithInfo)

      // Drag-to-reorder state. Only used in "custom" sort mode; the callback
      // reports the from/to display indices which the caller maps back to the
      // persisted path order.
      //
      // Edge auto-scroll smoothness: the library scrolls in independent
      // 100ms animateScrollBy segments with a coroutine gap in between, which
      // reads as "one cell at a time" stutter. SmoothScrollState wraps ONLY
      // the scroller's ScrollableState and re-emits those per-frame deltas as
      // a continuous stream, bridging segment gaps with a decaying residual
      // velocity. The real listState is still used by the LazyColumn and by
      // the reorderable state, so dragging, placement animation and item
      // swapping are completely unaffected.
      val smoothScrollState =
        remember(listState, coroutineScope) { SmoothScrollState(listState, coroutineScope) }
      val reorderScroller =
        rememberScroller(
          scrollableState = smoothScrollState,
          pixelAmountProvider = { listState.layoutInfo.viewportSize.height * 0.10f },
          duration = 100L,
        )
      val reorderableState =
        rememberReorderableLazyListState(
          lazyListState = listState,
          scrollThreshold = 56.dp,
          scroller = reorderScroller,
        ) { from, to ->
          onReorder(from.index, to.index)
        }

      // Softer, non-bouncy placement animation for the rows that make room.
      // Passed via ReorderableItem's own `animateItemModifier` parameter so the
      // library applies exactly ONE animateItem() modifier. Adding a second one
      // to the `modifier` param stacks two placement animations and makes rows
      // visibly jump "one cell at a time" during a drag.
      val reorderPlacementSpec: FiniteAnimationSpec<IntOffset> =
        remember {
          spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
          )
        }

      // Check if at top of list to hide scrollbar during pull-to-refresh
      val isAtTop by remember {
        derivedStateOf {
          listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
        }
      }

      // Only show scrollbar if list has more than 20 items
      val hasEnoughItems = videosWithInfo.size > 20

      // Animate scrollbar alpha
      val scrollbarAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isAtTop || !hasEnoughItems) 0f else 1f,
        animationSpec =
          androidx.compose.animation.core
            .tween(durationMillis = 200),
        label = "scrollbarAlpha",
      )

      PullRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        listState = listState,
        // Pull-to-refresh is disabled in custom sort mode: its vertical
        // gesture competes with dragging and is the main source of "jank".
        enabled = !isCustomSort,
        modifier = modifier.fillMaxSize(),
      ) {
        LazyColumnScrollbar(
          state = listState,
          settings =
            ScrollbarSettings(
              thumbUnselectedColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f * scrollbarAlpha),
              thumbSelectedColor = MaterialTheme.colorScheme.primary.copy(alpha = scrollbarAlpha),
            ),
        ) {
          LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(8.dp),
          ) {
            items(
              count = videosWithInfo.size,
              key = { index -> rowKeyPrefix + videosWithInfo[index].video.id },
            ) { index ->
              val videoWithInfo = videosWithInfo[index]
              val isRecentlyPlayed = recentlyPlayedFilePath?.let { videoWithInfo.video.path == it } ?: false

              // Prefetch upcoming thumbnails. Keyed by the stable video id
              // instead of `index`: during drag/auto-scroll every item's index
              // shifts each frame, and an index-keyed effect would cancel +
              // restart for ALL visible items on every move, causing a storm
              // of disk I/O and visible jerk. With a stable key this runs once
              // per video; we read the current position from the live snapshot.
              val prefetchVideoId = videoWithInfo.video.id
              androidx.compose.runtime.LaunchedEffect(prefetchVideoId) {
                val currentList = videosForPrefetch.value
                val currentIndex = currentList.indexOfFirst { it.video.id == prefetchVideoId }
                if (currentIndex >= 0 && currentIndex < currentList.size - 1) {
                  val upcomingVideos =
                    currentList.subList(
                      (currentIndex + 1).coerceAtMost(currentList.size),
                      (currentIndex + 11).coerceAtMost(currentList.size),
                    )
                  thumbnailRepository.prefetchThumbnails(upcomingVideos.map { it.video }, thumbWidthPx, thumbHeightPx)
                }
              }

              // The library owns the placement animation via its own
              // `animateItemModifier` parameter (it applies animateItem()
              // internally). Supplying the spec THERE keeps exactly one
              // placement animation — putting a second animateItem() on the
              // `modifier` param stacks two and causes a "one-cell-at-a-time"
              // jump. The dragged row is handled by the library's graphicsLayer
              // so it still follows the finger 1:1.
              ReorderableItem(
                reorderableState,
                key = rowKeyPrefix + videoWithInfo.video.id,
                animateItemModifier = Modifier.animateItem(placementSpec = reorderPlacementSpec),
              ) { isDragging ->
                Row(
                  modifier =
                    Modifier
                      .fillMaxWidth()
                      .then(
                        if (isDragging) {
                          Modifier
                            .graphicsLayer {
                              scaleX = 1.02f
                              scaleY = 1.02f
                              shadowElevation = 12.dp.toPx()
                            }
                            .background(
                              color = MaterialTheme.colorScheme.surfaceContainerHigh,
                              shape = RoundedCornerShape(12.dp),
                            )
                        } else {
                          Modifier
                        },
                      ),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  VideoCard(
                    video = videoWithInfo.video,
                    progressPercentage = videoWithInfo.progressPercentage,
                    isRecentlyPlayed = isRecentlyPlayed,
                    isSelected = selectionManager.isSelected(videoWithInfo.video),
                    isOldAndUnplayed = videoWithInfo.isOldAndUnplayed,
                    onClick = { onVideoClick(videoWithInfo.video) },
                    onLongClick = { onVideoLongClick(videoWithInfo.video) },
                    onThumbClick =
                      if (tapThumbnailToSelect) {
                        { onVideoLongClick(videoWithInfo.video) }
                      } else {
                        { onVideoClick(videoWithInfo.video) }
                      },
                    modifier = Modifier.weight(1f),
                  )

                  // Drag handle only exists in custom sort mode, so normal
                  // browsing is completely unaffected and stays fast.
                  if (isCustomSort) {
                    androidx.compose.material3.IconButton(
                      onClick = {},
                      modifier =
                        Modifier
                          .size(48.dp)
                          .draggableHandle(),
                    ) {
                      androidx.compose.material3.Icon(
                        imageVector = Icons.Filled.DragIndicator,
                        contentDescription = "拖动排序",
                        tint = MaterialTheme.colorScheme.primary,
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun VideoSortDialog(
  isOpen: Boolean,
  onDismiss: () -> Unit,
  sortType: VideoSortType,
  sortOrder: SortOrder,
  onSortTypeChange: (VideoSortType) -> Unit,
  onSortOrderChange: (SortOrder) -> Unit,
) {
  val browserPreferences = koinInject<BrowserPreferences>()
  val appearancePreferences = koinInject<AppearancePreferences>()
  val showSizeChip by browserPreferences.showSizeChip.collectAsState()
  val showResolutionChip by browserPreferences.showResolutionChip.collectAsState()
  val showFramerateInResolution by browserPreferences.showFramerateInResolution.collectAsState()
  val showProgressBar by browserPreferences.showProgressBar.collectAsState()
  val unlimitedNameLines by appearancePreferences.unlimitedNameLines.collectAsState()

  SortDialog(
    isOpen = isOpen,
    onDismiss = onDismiss,
    title = "视频排序",
    sortType = sortType.displayName,
    showSortOrder = sortType != VideoSortType.Custom,
    onSortTypeChange = { typeName ->
      VideoSortType.entries.find { it.displayName == typeName }?.let(onSortTypeChange)
    },
    sortOrderAsc = sortOrder.isAscending,
    onSortOrderChange = { isAsc ->
      onSortOrderChange(if (isAsc) SortOrder.Ascending else SortOrder.Descending)
    },
    types =
      listOf(
        VideoSortType.Title.displayName,
        VideoSortType.Duration.displayName,
        VideoSortType.Date.displayName,
        VideoSortType.Size.displayName,
        VideoSortType.Custom.displayName,
      ),
    icons =
      listOf(
        Icons.Filled.Title,
        Icons.Filled.AccessTime,
        Icons.Filled.CalendarToday,
        Icons.Filled.SwapVert,
        Icons.Filled.DragIndicator,
      ),
    getLabelForType = { type, _ ->
      when (type) {
        VideoSortType.Title.displayName -> Pair("A-Z", "Z-A")
        VideoSortType.Duration.displayName -> Pair("最短", "最长")
        VideoSortType.Date.displayName -> Pair("最旧", "最新")
        VideoSortType.Size.displayName -> Pair("最小", "最大")
        VideoSortType.Custom.displayName -> Pair("手动", "手动")
        else -> Pair("升序", "降序")
      }
    },
    visibilityToggles =
      listOf(
        VisibilityToggle(
          label = "完整名称",
          checked = unlimitedNameLines,
          onCheckedChange = { appearancePreferences.unlimitedNameLines.set(it) },
        ),
        VisibilityToggle(
          label = "大小",
          checked = showSizeChip,
          onCheckedChange = { browserPreferences.showSizeChip.set(it) },
        ),
        VisibilityToggle(
          label = "分辨率",
          checked = showResolutionChip,
          onCheckedChange = { browserPreferences.showResolutionChip.set(it) },
        ),
        VisibilityToggle(
          label = "帧率",
          checked = showFramerateInResolution,
          onCheckedChange = { browserPreferences.showFramerateInResolution.set(it) },
        ),
        VisibilityToggle(
          label = "进度条",
          checked = showProgressBar,
          onCheckedChange = { browserPreferences.showProgressBar.set(it) },
        ),
      ),
  )
}
