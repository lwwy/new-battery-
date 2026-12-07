package app.marlboroadvance.mpvex.preferences

import app.marlboroadvance.mpvex.preferences.preference.Preference
import app.marlboroadvance.mpvex.preferences.preference.PreferenceStore
import app.marlboroadvance.mpvex.preferences.preference.getEnum

/**
 * Preferences for the video browser (folder and video lists)
 */
class BrowserPreferences(
  private val preferenceStore: PreferenceStore,
) {
  // Folder sorting preferences
  val folderSortType = preferenceStore.getEnum("folder_sort_type", FolderSortType.Title)
  val folderSortOrder = preferenceStore.getEnum("folder_sort_order", SortOrder.Ascending)

  // Video sorting preferences
  val videoSortType = preferenceStore.getEnum("video_sort_type", VideoSortType.Title)
  val videoSortOrder = preferenceStore.getEnum("video_sort_order", SortOrder.Ascending)

  val folderViewMode = preferenceStore.getEnum("folder_view_mode", FolderViewMode.AlbumView)

  // Visibility preferences for video card chips
  val showSizeChip = preferenceStore.getBoolean("show_size_chip", true)
  val showResolutionChip = preferenceStore.getBoolean("show_resolution_chip", true)
  val showFramerateInResolution = preferenceStore.getBoolean("show_framerate_in_resolution", true)
  val showProgressBar = preferenceStore.getBoolean("show_progress_bar", true)

  // Visibility preferences for folder card chips
  val showTotalVideosChip = preferenceStore.getBoolean("show_total_videos_chip", true)
  val showTotalDurationChip = preferenceStore.getBoolean("show_total_duration_chip", true)
  val showTotalSizeChip = preferenceStore.getBoolean("show_total_size_chip", true)
  val showFolderPath = preferenceStore.getBoolean("show_folder_path", true)

  // Auto-scroll to last played media preference (like MX Player)
  val autoScrollToLastPlayed = preferenceStore.getBoolean("auto_scroll_to_last_played", false)

  /**
   * Persisted manual order for one video folder (album / bucket), stored as an
   * ordered list of video paths. Paths are URL-encoded before joining so the
   * separator can never collide with a real path character.
   *
   * Kept as a factory (rather than a single Preference) because each folder
   * needs its own independent order.
   */
  fun customVideoOrder(bucketId: String): Preference<List<String>> =
    preferenceStore.getObject(
      key = "custom_video_order_$bucketId",
      defaultValue = emptyList(),
      serializer = { paths ->
        paths.joinToString(",") { java.net.URLEncoder.encode(it, "UTF-8") }
      },
      deserializer = { encoded ->
        if (encoded.isBlank()) {
          emptyList()
        } else {
          encoded.split(",").map { java.net.URLDecoder.decode(it, "UTF-8") }
        }
      },
    )
}

/**
 * Sort order options
 */
enum class SortOrder {
  Ascending,
  Descending,
  ;

  val isAscending: Boolean
    get() = this == Ascending
}

/**
 * Folder sorting options
 */
enum class FolderSortType {
  Title,
  Date,
  Size,
  VideoCount,
  ;

  val displayName: String
    get() =
      when (this) {
        Title -> "标题"
        Date -> "日期"
        Size -> "大小"
        VideoCount -> "数量"
      }
}

/**
 * Video sorting options
 */
enum class VideoSortType {
  Title,
  Duration,
  Date,
  Size,
  Custom,
  ;

  val displayName: String
    get() =
      when (this) {
        Title -> "标题"
        Duration -> "时长"
        Date -> "日期"
        Size -> "大小"
        Custom -> "自定义"
      }
}

/**
 * Folder view mode options
 */
enum class FolderViewMode {
  AlbumView,
  FileManager,
  ;

  val displayName: String
    get() =
      when (this) {
        AlbumView -> "文件夹视图"
        FileManager -> "树状视图"
      }
}
