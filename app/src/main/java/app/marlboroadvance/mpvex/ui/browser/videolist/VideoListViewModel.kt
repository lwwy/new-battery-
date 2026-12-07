package app.marlboroadvance.mpvex.ui.browser.videolist

import android.app.Application
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import app.marlboroadvance.mpvex.domain.media.model.Video
import app.marlboroadvance.mpvex.domain.playbackstate.repository.PlaybackStateRepository
import app.marlboroadvance.mpvex.preferences.BrowserPreferences
import app.marlboroadvance.mpvex.repository.MediaFileRepository
import app.marlboroadvance.mpvex.ui.browser.base.BaseBrowserViewModel
import app.marlboroadvance.mpvex.utils.media.MediaLibraryEvents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

data class VideoWithPlaybackInfo(
  val video: Video,
  val timeRemaining: Long? = null, // in seconds
  val progressPercentage: Float? = null, // 0.0 to 1.0
  val isOldAndUnplayed: Boolean = false, // true if video is older than threshold and never played
)

class VideoListViewModel(
  application: Application,
  private val bucketId: String,
) : BaseBrowserViewModel(application),
  KoinComponent {
  private val playbackStateRepository: PlaybackStateRepository by inject()
  private val browserPreferences: BrowserPreferences by inject()
  // Using MediaFileRepository singleton directly

  private val _videos = MutableStateFlow<List<Video>>(emptyList())
  val videos: StateFlow<List<Video>> = _videos.asStateFlow()

  // Persisted manual (drag-to-reorder) order for this folder, as video paths.
  private val customOrderPref = browserPreferences.customVideoOrder(bucketId)
  private val _customOrder = MutableStateFlow<List<String>>(customOrderPref.get())
  val customOrder: StateFlow<List<String>> = _customOrder.asStateFlow()
  private var persistOrderJob: Job? = null

  private val _videosWithPlaybackInfo = MutableStateFlow<List<VideoWithPlaybackInfo>>(emptyList())
  val videosWithPlaybackInfo: StateFlow<List<VideoWithPlaybackInfo>> = _videosWithPlaybackInfo.asStateFlow()

  private val _isLoading = MutableStateFlow(true)
  val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

  // Track if items were deleted/moved leaving folder empty
  private val _videosWereDeletedOrMoved = MutableStateFlow(false)
  val videosWereDeletedOrMoved: StateFlow<Boolean> = _videosWereDeletedOrMoved.asStateFlow()

  // Track previous video count to detect if folder became empty
  private var previousVideoCount = 0

  private val tag = "VideoListViewModel"

  init {
    loadVideos()

    // Listen for global media library changes and refresh this list when they occur
    viewModelScope.launch(Dispatchers.IO) {
      MediaLibraryEvents.changes.collectLatest {
        // Clear cache when media library changes
        MediaFileRepository.clearCacheForFolder(bucketId)
        loadVideos()
      }
    }
  }

  override fun refresh() {
    // Clear cache for this folder to force fresh data
    MediaFileRepository.clearCacheForFolder(bucketId)
    loadVideos()
  }

  private fun loadVideos() {
    viewModelScope.launch(Dispatchers.IO) {
      try {
        // First attempt to load videos (cache-only first paint, instant)
        val videoList = MediaFileRepository.getVideosInFolder(getApplication(), bucketId)

        // Check if folder became empty after having videos
        if (previousVideoCount > 0 && videoList.isEmpty()) {
          _videosWereDeletedOrMoved.value = true
          Log.d(tag, "Folder became empty (had $previousVideoCount videos before)")
        } else if (videoList.isNotEmpty()) {
          // Reset flag if folder now has videos
          _videosWereDeletedOrMoved.value = false
        }

        // Update previous count
        previousVideoCount = videoList.size

        val listToShow =
          if (videoList.isEmpty()) {
            Log.d(tag, "No videos found for bucket $bucketId - attempting media rescan")
            triggerMediaScan()
            delay(1000)
            val retryVideoList = MediaFileRepository.getVideosInFolder(getApplication(), bucketId)

            if (previousVideoCount > 0 && retryVideoList.isEmpty()) {
              _videosWereDeletedOrMoved.value = true
            } else if (retryVideoList.isNotEmpty()) {
              _videosWereDeletedOrMoved.value = false
            }
            previousVideoCount = retryVideoList.size
            retryVideoList
          } else {
            videoList
          }

        // Show the list immediately (durations may be 0 for uncached videos)
        _videos.value = listToShow
        // Reconcile the persisted custom order with the current file set: drop
        // paths that no longer exist and append newly-added videos. New items
        // are appended in the repository's natural order so nothing vanishes.
        reconcileCustomOrder(listToShow)
        loadPlaybackInfo(listToShow)

        // LAZY ENRICHMENT: fill durations in the background without blocking first paint.
        // When the enriched list is emitted, the Screen recomputes sorting automatically.
        if (listToShow.any { it.duration <= 0 }) {
          val enriched = MediaFileRepository.enrichVideosInFolder(getApplication(), listToShow)
          if (enriched != listToShow) {
            MediaFileRepository.updateVideosCache(bucketId, enriched)
            _videos.value = enriched
            loadPlaybackInfo(enriched)
          }
        }
      } catch (e: Exception) {
        Log.e(tag, "Error loading videos for bucket $bucketId", e)
        _videos.value = emptyList()
        _videosWithPlaybackInfo.value = emptyList()
      } finally {
        _isLoading.value = false
      }
    }
  }

  /**
   * Replace the custom order with a new path sequence (produced by a drag in
   * the UI). The UI updates optimistically via [customOrder]; the write to
   * disk is debounced so a fast drag does not hammer SharedPreferences.
   */
  fun setCustomOrder(newOrder: List<String>) {
    if (newOrder == _customOrder.value) return
    _customOrder.value = newOrder
    persistOrderDebounced(newOrder)
  }

  /**
   * Make sure the custom order stays in sync with the files on disk:
   * - paths that were deleted / moved away are removed
   * - newly added videos are appended (in the repository's natural order)
   *
   * If there was no saved order yet, seed it from the current list so that
   * switching to "custom" sorting immediately shows a stable, complete order.
   */
  private fun reconcileCustomOrder(videos: List<Video>) {
    if (videos.isEmpty()) return
    val allPaths = videos.map { it.path }.toSet()
    val saved = _customOrder.value
    val kept = saved.filter { it in allPaths }
    val added = videos.map { it.path }.filter { it !in kept.toSet() }
    val reconciled = kept + added
    if (reconciled != saved) {
      _customOrder.value = reconciled
      persistOrderDebounced(reconciled)
    }
  }

  private fun persistOrderDebounced(order: List<String>) {
    persistOrderJob?.cancel()
    persistOrderJob =
      viewModelScope.launch(Dispatchers.IO) {
        delay(350)
        withContext(Dispatchers.IO) {
          runCatching { customOrderPref.set(order) }
        }
      }
  }

  /**
   * Set flag indicating videos were deleted or moved
   */
  fun setVideosWereDeletedOrMoved() {
    _videosWereDeletedOrMoved.value = true
  }

  private suspend fun loadPlaybackInfo(videos: List<Video>) {
    val videosWithInfo =
      videos.map { video ->
        val playbackState = playbackStateRepository.getVideoDataByTitle(video.displayName)

        // Calculate watch progress (0.0 to 1.0)
        val progress = if (playbackState != null && video.duration > 0) {
          // Duration is in milliseconds, convert to seconds
          val durationSeconds = video.duration / 1000
          val timeRemaining = playbackState.timeRemaining.toLong()
          val watched = durationSeconds - timeRemaining
          val progressValue = (watched.toFloat() / durationSeconds.toFloat()).coerceIn(0f, 1f)

          // Only show progress for videos that are 1-99% complete
          if (progressValue in 0.01f..0.99f) progressValue else null
        } else {
          null
        }

        // Check if video is old and unplayed
        // Video is old if it's been more than threshold days since it was added/modified
        // Video is unplayed if there's no playback state record
        val isOldAndUnplayed = playbackState == null

        VideoWithPlaybackInfo(
          video = video,
          timeRemaining = playbackState?.timeRemaining?.toLong(),
          progressPercentage = progress,
          isOldAndUnplayed = isOldAndUnplayed,
        )
      }
    _videosWithPlaybackInfo.value = videosWithInfo
  }

  private fun triggerMediaScan() {
    try {
      // Trigger a comprehensive media scan
      val externalStorage = android.os.Environment.getExternalStorageDirectory()

      android.media.MediaScannerConnection.scanFile(
        getApplication(),
        arrayOf(externalStorage.absolutePath),
        arrayOf("video/*"),
      ) { path, uri ->
        Log.d(tag, "Media scan completed for: $path -> $uri")
      }

      Log.d(tag, "Triggered media scan for: ${externalStorage.absolutePath}")
    } catch (e: Exception) {
      Log.e(tag, "Failed to trigger media scan", e)
    }
  }

  companion object {
    fun factory(
      application: Application,
      bucketId: String,
    ) = object : ViewModelProvider.Factory {
      @Suppress("UNCHECKED_CAST")
      override fun <T : ViewModel> create(modelClass: Class<T>): T = VideoListViewModel(application, bucketId) as T
    }
  }
}
