package app.marlboroadvance.mpvex.ui.browser.folderlist

import android.app.Application
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import app.marlboroadvance.mpvex.database.repository.VideoMetadataCacheRepository
import app.marlboroadvance.mpvex.domain.media.model.VideoFolder
import app.marlboroadvance.mpvex.domain.playbackstate.repository.PlaybackStateRepository
import app.marlboroadvance.mpvex.preferences.AppearancePreferences
import app.marlboroadvance.mpvex.preferences.FoldersPreferences
import app.marlboroadvance.mpvex.ui.browser.base.BaseBrowserViewModel
import app.marlboroadvance.mpvex.utils.media.MediaLibraryEvents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

data class FolderWithNewCount(
  val folder: VideoFolder,
  val newVideoCount: Int = 0,
)

class FolderListViewModel(
  application: Application,
) : BaseBrowserViewModel(application),
  KoinComponent {
  private val foldersPreferences: FoldersPreferences by inject()
  private val appearancePreferences: AppearancePreferences by inject()
  private val playbackStateRepository: PlaybackStateRepository by inject()

  private val _allVideoFolders = MutableStateFlow<List<VideoFolder>>(emptyList())
  private val _videoFolders = MutableStateFlow<List<VideoFolder>>(emptyList())
  val videoFolders: StateFlow<List<VideoFolder>> = _videoFolders.asStateFlow()

  private val _foldersWithNewCount = MutableStateFlow<List<FolderWithNewCount>>(emptyList())
  val foldersWithNewCount: StateFlow<List<FolderWithNewCount>> = _foldersWithNewCount.asStateFlow()

  // Only show loading on fresh install (when there's no cached data)
  private val _isLoading = MutableStateFlow(false)
  val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

  // Track if initial load has completed to prevent empty state flicker
  private val _hasCompletedInitialLoad = MutableStateFlow(false)
  val hasCompletedInitialLoad: StateFlow<Boolean> = _hasCompletedInitialLoad.asStateFlow()

  // Track if folders were deleted leaving list empty
  private val _foldersWereDeleted = MutableStateFlow(false)
  val foldersWereDeleted: StateFlow<Boolean> = _foldersWereDeleted.asStateFlow()

  // Track previous folder count to detect if all folders were deleted
  private var previousFolderCount = 0

  companion object {
    private const val TAG = "FolderListViewModel"

    fun factory(application: Application) =
      object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = FolderListViewModel(application) as T
      }
  }

  init {
    // Load cached folders instantly for immediate display
    val hasCachedData = loadCachedFolders()

    // If no cached data (first launch), scan immediately. Otherwise defer to not slow down app launch
    if (!hasCachedData) {
      loadVideoFolders()
    } else {
      viewModelScope.launch(Dispatchers.IO) {
        kotlinx.coroutines.delay(2000) // Wait 2 seconds before refreshing
        loadVideoFolders()
      }
    }

    // Refresh folders on global media library changes
    viewModelScope.launch(Dispatchers.IO) {
      MediaLibraryEvents.changes.collectLatest {
        // Clear cache when media library changes
        app.marlboroadvance.mpvex.repository.MediaFileRepository.clearCache()
        loadVideoFolders()
      }
    }

    // Filter folders based on blacklist
    viewModelScope.launch {
      combine(_allVideoFolders, foldersPreferences.blacklistedFolders.changes()) { folders, blacklist ->
        folders.filter { folder -> folder.path !in blacklist }
      }.collectLatest { filteredFolders ->
        // Check if folders became empty after having folders
        if (previousFolderCount > 0 && filteredFolders.isEmpty()) {
          _foldersWereDeleted.value = true
          Log.d(TAG, "Folders became empty (had $previousFolderCount folders before)")
        } else if (filteredFolders.isNotEmpty()) {
          // Reset flag if folders now exist
          _foldersWereDeleted.value = false
        }

        // Update previous count
        previousFolderCount = filteredFolders.size

        _videoFolders.value = filteredFolders
        // Calculate new video counts for each folder
        calculateNewVideoCounts(filteredFolders)

        // Save to cache for next app launch (save unfiltered list)
        saveFoldersToCache(_allVideoFolders.value)
      }
    }
  }

  private fun loadCachedFolders(): Boolean {
    var hasCachedData = false
    val prefs =
      getApplication<Application>().getSharedPreferences("folder_cache", android.content.Context.MODE_PRIVATE)
    val cachedJson = prefs.getString("folders", null)

    if (cachedJson != null) {
      try {
        // Parse JSON and restore folders
        val folders = parseFoldersFromJson(cachedJson)
        if (folders.isNotEmpty()) {
          Log.d(TAG, "Loaded ${folders.size} folders from cache instantly")
          hasCachedData = true
          viewModelScope.launch(Dispatchers.IO) {
            _allVideoFolders.value = folders
            _hasCompletedInitialLoad.value = true
          }
        }
      } catch (e: Exception) {
        Log.e(TAG, "Error loading cached folders", e)
      }
    }

    return hasCachedData
  }

  private fun saveFoldersToCache(folders: List<VideoFolder>) {
    viewModelScope.launch(Dispatchers.IO) {
      try {
        val prefs =
          getApplication<Application>().getSharedPreferences("folder_cache", android.content.Context.MODE_PRIVATE)
        val json = serializeFoldersToJson(folders)
        prefs.edit().putString("folders", json).apply()
        Log.d(TAG, "Saved ${folders.size} folders to cache")
      } catch (e: Exception) {
        Log.e(TAG, "Error saving folders to cache", e)
      }
    }
  }

  private fun serializeFoldersToJson(folders: List<VideoFolder>): String {
    // Simple JSON serialization
    return folders.joinToString(separator = "|") { folder ->
      "${folder.bucketId}::${folder.name}::${folder.path}::${folder.videoCount}::${folder.totalSize}::${folder.totalDuration}::${folder.lastModified}"
    }
  }

  private fun parseFoldersFromJson(json: String): List<VideoFolder> {
    return try {
      json.split("|").mapNotNull { item ->
        val parts = item.split("::")
        if (parts.size == 7) {
          VideoFolder(
            bucketId = parts[0],
            name = parts[1],
            path = parts[2],
            videoCount = parts[3].toIntOrNull() ?: 0,
            totalSize = parts[4].toLongOrNull() ?: 0L,
            totalDuration = parts[5].toLongOrNull() ?: 0L,
            lastModified = parts[6].toLongOrNull() ?: 0L,
          )
        } else null
      }
    } catch (e: Exception) {
      Log.e(TAG, "Error parsing cached folders", e)
      emptyList()
    }
  }

  private fun calculateNewVideoCounts(folders: List<VideoFolder>) {
    viewModelScope.launch(Dispatchers.IO) {
      try {
        val showLabel = appearancePreferences.showUnplayedOldVideoLabel.get()
        if (!showLabel) {
          // If feature is disabled, just return folders with 0 count
          _foldersWithNewCount.value = folders.map { FolderWithNewCount(it, 0) }
          return@launch
        }

        val thresholdDays = appearancePreferences.unplayedOldVideoDays.get()
        val thresholdMillis = thresholdDays * 24 * 60 * 60 * 1000L
        val currentTime = System.currentTimeMillis()

        val foldersWithCounts = folders.map { folder ->
          try {
            // Get all videos in this folder
            val videos = app.marlboroadvance.mpvex.repository.MediaFileRepository
              .getVideosInFolder(getApplication(), folder.bucketId)

            // Count new unplayed videos
            val newCount = videos.count { video ->
              // Check if video was added within threshold days
              val videoAge = currentTime - (video.dateAdded * 1000)
              val isRecent = videoAge <= thresholdMillis

              // Check if video has been played
              // A video is considered "played" if it has playback state with meaningful progress (>1%)
              val playbackState = playbackStateRepository.getVideoDataByTitle(video.displayName)
              val isUnplayed = if (playbackState != null && video.duration > 0) {
                // Calculate progress
                val durationSeconds = video.duration / 1000
                val watched = durationSeconds - playbackState.timeRemaining.toLong()
                val progressValue = (watched.toFloat() / durationSeconds.toFloat()).coerceIn(0f, 1f)
                // Consider unplayed if progress is less than 1%
                progressValue < 0.01f
              } else {
                // No playback state = truly unplayed
                playbackState == null
              }

              isRecent && isUnplayed
            }

            FolderWithNewCount(folder, newCount)
          } catch (e: Exception) {
            Log.e(TAG, "Error counting new videos for folder ${folder.name}", e)
            FolderWithNewCount(folder, 0)
          }
        }

        _foldersWithNewCount.value = foldersWithCounts
      } catch (e: Exception) {
        Log.e(TAG, "Error calculating new video counts", e)
        _foldersWithNewCount.value = folders.map { FolderWithNewCount(it, 0) }
      }
    }
  }

  override fun refresh() {
    // Clear cache to force fresh data
    app.marlboroadvance.mpvex.repository.MediaFileRepository.clearCache()
    loadVideoFolders()
  }

  /**
   * Recalculate new video counts without refreshing the entire folder list
   * Useful when returning to the screen after playing videos
   */
  fun recalculateNewVideoCounts() {
    calculateNewVideoCounts(_videoFolders.value)
  }

  /**
   * Scans the filesystem recursively to find all folders containing videos.
   *
   * LAZY LOADING: first paint uses the ultra-fast parallel scan (no MediaInfo
   * extraction) so folders appear immediately. Folder durations are then filled
   * in the background via enrichment and the list is updated in place, which
   * re-triggers sorting on the Screen if "duration" sort is selected.
   */
  private fun loadVideoFolders() {
    viewModelScope.launch(Dispatchers.IO) {
      try {
        // Show loading state if no folders yet
        if (_allVideoFolders.value.isEmpty()) {
          _isLoading.value = true
        }

        val showHiddenFiles = appearancePreferences.showHiddenFiles.get()
        val repo = app.marlboroadvance.mpvex.repository.MediaFileRepository

        // Phase 1: fast scan, no duration extraction — instant first paint
        val fastFolders = repo.getAllVideoFoldersFast(
          context = getApplication(),
          showHiddenFiles = showHiddenFiles,
        )
        Log.d(TAG, "Fast scan completed: ${fastFolders.size} folders")

        // The real scan is authoritative for folder membership: a folder whose
        // videos were all deleted no longer appears in fastFolders, so we must
        // always publish it — otherwise a stale "ghost" folder stays on the home
        // screen while opening it shows nothing.
        //
        // To avoid re-introducing the duration-chip flash, carry over any
        // already-known duration from the currently displayed (cached) list,
        // keyed by path, before publishing. Only folders with no known duration
        // keep 0 and show the "--:--" placeholder until background enrichment
        // fills them in — that is a genuine data change, not a flash.
        val displayedByPath = _allVideoFolders.value.associateBy { it.path }
        val mergedFolders =
          fastFolders.map { fast ->
            if (fast.totalDuration > 0) {
              fast
            } else {
              val known = displayedByPath[fast.path]
              if (known != null && known.totalDuration > 0) {
                fast.copy(totalDuration = known.totalDuration)
              } else {
                fast
              }
            }
          }
        _allVideoFolders.value = mergedFolders
        _hasCompletedInitialLoad.value = true
        _isLoading.value = false

        // Phase 2: enrich folder durations in the background (chunked + cached)
        val needsEnrich = mergedFolders.any { it.totalDuration <= 0 }
        if (needsEnrich) {
          val enriched = repo.enrichVideoFolders(
            context = getApplication(),
            folders = mergedFolders,
          )
          // Compare by displayed fields, not object identity. Only publish when
          // something the user actually sees changed; identical data means the
          // on-screen (cached) list is already correct, so skip the re-emit.
          if (!sameDisplayData(enriched, _allVideoFolders.value)) {
            Log.d(TAG, "Background enrichment completed for folder durations")
            _allVideoFolders.value = enriched
          }
        }
      } catch (e: Exception) {
        Log.e(TAG, "Error loading video folders", e)
        if (_allVideoFolders.value.isEmpty()) {
          _allVideoFolders.value = emptyList()
        }
        _hasCompletedInitialLoad.value = true
      } finally {
        _isLoading.value = false
      }
    }
  }

  /**
   * True when two folder lists render identically. Compares only the fields a
   * folder card actually displays, keyed by path and order-independent, so a
   * pure re-scan that yields the same data does not trigger a redraw (which is
   * what makes the duration chip appear to "flash").
   */
  private fun sameDisplayData(
    a: List<app.marlboroadvance.mpvex.domain.media.model.VideoFolder>,
    b: List<app.marlboroadvance.mpvex.domain.media.model.VideoFolder>,
  ): Boolean {
    if (a.size != b.size) return false
    val byPath = b.associateBy { it.path }
    return a.all { folder ->
      val other = byPath[folder.path] ?: return false
      folder.videoCount == other.videoCount &&
        folder.totalSize == other.totalSize &&
        folder.totalDuration == other.totalDuration &&
        folder.lastModified == other.lastModified
    }
  }
}
