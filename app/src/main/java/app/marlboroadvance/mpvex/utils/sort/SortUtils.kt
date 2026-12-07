package app.marlboroadvance.mpvex.utils.sort

import app.marlboroadvance.mpvex.domain.browser.FileSystemItem
import app.marlboroadvance.mpvex.domain.media.model.Video
import app.marlboroadvance.mpvex.domain.media.model.VideoFolder
import app.marlboroadvance.mpvex.preferences.FolderSortType
import app.marlboroadvance.mpvex.preferences.SortOrder
import app.marlboroadvance.mpvex.preferences.VideoSortType
import java.io.File
import java.math.BigInteger
import java.text.Collator
import java.util.Locale

object SortUtils {
  /**
   * Sort videos by the specified type and order
   */
  fun sortVideos(
    videos: List<Video>,
    sortType: VideoSortType,
    sortOrder: SortOrder,
  ): List<Video> {
    val sorted =
      when (sortType) {
        VideoSortType.Title -> videos.sortedWith { t1, t2 -> NaturalOrderComparator.DEFAULT.compare(t1.displayName, t2.displayName) }
        VideoSortType.Duration -> videos.sortedBy { it.duration }
        VideoSortType.Date -> videos.sortedBy { it.dateAdded }
        VideoSortType.Size -> videos.sortedBy { it.size }
        // When custom order is requested but no explicit order is supplied here,
        // fall back to the caller-provided list order (the UI passes an already
        // reordered list). See sortVideosByCustomOrder for the ordering itself.
        VideoSortType.Custom -> videos
      }
    return if (sortOrder.isAscending) sorted else sorted.reversed()
  }

  /**
   * Order [videos] by a persisted list of paths.
   *
   * Videos whose path appears in [order] are placed first, in exactly that
   * order. Any remaining videos (newly added since the order was saved) are
   * appended afterwards in natural title order, so nothing disappears from
   * the list. The ascending/descending toggle does not apply to custom order.
   */
  fun sortVideosByCustomOrder(
    videos: List<Video>,
    order: List<String>,
  ): List<Video> {
    if (order.isEmpty()) return videos
    val rank = order.mapIndexed { index, path -> path to index }.toMap()
    val known = mutableListOf<Video>()
    val unknown = mutableListOf<Video>()
    for (video in videos) {
      if (video.path in rank) known.add(video) else unknown.add(video)
    }
    known.sortBy { rank[it.path] }
    unknown.sortWith { t1, t2 -> NaturalOrderComparator.DEFAULT.compare(t1.displayName, t2.displayName) }
    return known + unknown
  }

  /**
   * Sort folders by the specified type and order
   */
  fun sortFolders(
    folders: List<VideoFolder>,
    sortType: FolderSortType,
    sortOrder: SortOrder,
  ): List<VideoFolder> {
    val sorted =
      when (sortType) {
        FolderSortType.Title -> folders.sortedWith { t1, t2 -> NaturalOrderComparator.DEFAULT.compare(t1.name, t2.name) }
        FolderSortType.Date -> folders.sortedBy { it.lastModified }
        FolderSortType.Size -> folders.sortedBy { it.totalSize }
        FolderSortType.VideoCount -> folders.sortedBy { it.videoCount }
      }
    return if (sortOrder.isAscending) sorted else sorted.reversed()
  }

  /**
   * Sort filesystem items (folders and videos) by the specified type and order
   * Folders are always shown first, then videos
   */
  fun sortFileSystemItems(
    items: List<FileSystemItem>,
    sortType: FolderSortType,
    sortOrder: SortOrder,
  ): List<FileSystemItem> {
    // Separate folders and videos
    val folders = items.filterIsInstance<FileSystemItem.Folder>()
    val videos = items.filterIsInstance<FileSystemItem.VideoFile>()

    // Sort folders
    val sortedFolders =
      when (sortType) {
        FolderSortType.Title -> folders.sortedWith { t1, t2 -> NaturalOrderComparator.DEFAULT.compare(t1.name, t2.name) }
        FolderSortType.Date -> folders.sortedBy { it.lastModified }
        FolderSortType.Size -> folders.sortedBy { it.totalSize }
        FolderSortType.VideoCount -> folders.sortedBy { it.videoCount }
      }

    // Sort videos (by corresponding properties)
    val sortedVideos =
      when (sortType) {
        FolderSortType.Title -> videos.sortedWith { t1, t2 -> NaturalOrderComparator.DEFAULT.compare(t1.name, t2.name) }
        FolderSortType.Date -> videos.sortedBy { it.lastModified }
        FolderSortType.Size -> videos.sortedBy { it.video.size }
        // A video file has no "item count"; fall back to natural name order
        // instead of the previous (incorrect) use of duration.
        FolderSortType.VideoCount -> videos.sortedWith { t1, t2 -> NaturalOrderComparator.DEFAULT.compare(t1.name, t2.name) }
      }

    // Apply sort order
    val orderedFolders = if (sortOrder.isAscending) sortedFolders else sortedFolders.reversed()
    val orderedVideos = if (sortOrder.isAscending) sortedVideos else sortedVideos.reversed()

    // Return folders first, then videos
    return orderedFolders + orderedVideos
  }

  /**
   * Sort raw files for the auto-generated playlist fallback in PlayerActivity.
   *
   * This is used when playback is launched on a single file (e.g. from an
   * external app) without an explicit queue. To keep that fallback consistent
   * with the in-app browser, it honours the user's [VideoSortType] preference:
   * - Title -> natural order (Chinese pinyin aware)
   * - Date  -> lastModified
   * - Size  -> file length
   * - Duration -> not available from a bare [File]; falls back to natural name order
   */
  fun sortFiles(
    files: List<File>,
    sortType: VideoSortType,
    sortOrder: SortOrder,
  ): List<File> {
    val sorted =
      when (sortType) {
        VideoSortType.Title -> files.sortedWith { t1, t2 -> NaturalOrderComparator.DEFAULT.compare(t1.name, t2.name) }
        VideoSortType.Date -> files.sortedBy { it.lastModified() }
        VideoSortType.Size -> files.sortedBy { it.length() }
        VideoSortType.Duration -> files.sortedWith { t1, t2 -> NaturalOrderComparator.DEFAULT.compare(t1.name, t2.name) }
        // A bare folder scan has no persisted per-video order; keep the provided
        // order (which is already the browser's custom order when available).
        VideoSortType.Custom -> files
      }
    return if (sortOrder.isAscending) sorted else sorted.reversed()
  }

  // Legacy string-based sorting (for backward compatibility)
  @Deprecated(
    "Use enum-based sortVideos instead",
    ReplaceWith(
      "sortVideos(videos, VideoSortType.valueOf(sortType), if (sortOrderAsc) SortOrder.Ascending else SortOrder.Descending)",
    ),
  )
  fun sortVideos(
    videos: List<Video>,
    sortType: String,
    sortOrderAsc: Boolean,
  ): List<Video> {
    val type = VideoSortType.entries.find { it.displayName == sortType } ?: VideoSortType.Title
    val order = if (sortOrderAsc) SortOrder.Ascending else SortOrder.Descending
    return sortVideos(videos, type, order)
  }

  @Deprecated(
    "Use enum-based sortFolders instead",
    ReplaceWith(
      "sortFolders(folders, FolderSortType.valueOf(sortType), if (sortOrderAsc) SortOrder.Ascending else SortOrder.Descending)",
    ),
  )
  fun sortFolders(
    folders: List<VideoFolder>,
    sortType: String,
    sortOrderAsc: Boolean,
  ): List<VideoFolder> {
    val type = FolderSortType.entries.find { it.displayName == sortType } ?: FolderSortType.Title
    val order = if (sortOrderAsc) SortOrder.Ascending else SortOrder.Descending
    return sortFolders(folders, type, order)
  }

  /**
   * Natural ("human") ordering comparator with CJK pinyin awareness.
   *
   * Behaviour:
   * - Digit runs are compared by their numeric value (so "ep2" < "ep10"),
   *   using [BigInteger] so very long numbers (e.g. 20240101120000) never
   *   overflow into a fallback char-by-char comparison.
   * - Non-digit text is compared with a [Collator] for `zh_CN`, which orders
   *   Chinese characters by pinyin. Latin text still compares case-insensitively.
   * - [shouldSkip] characters (whitespace by default) are ignored, so a space
   *   in a title does not change its relative order.
   *
   * Mixed runs (one side numeric, the other textual) are resolved deterministically:
   * digits sort before letters. This keeps the comparator transitive, which is
   * required by [kotlin.collections.sortedWith] (a non-transitive comparator can
   * throw "Comparison method violates its general contract").
   *
   * Thread-safety: [Collator] is not thread-safe, so each comparator instance owns
   * its own copy and [compareText] guards access with [synchronized].
   */
  class NaturalOrderComparator(
    private val ignoreCase: Boolean,
    private val shouldSkip: (Char) -> Boolean,
  ) : Comparator<String> {

    private val baseCollator: Collator =
      Collator.getInstance(Locale.SIMPLIFIED_CHINESE).apply {
        strength = if (ignoreCase) Collator.SECONDARY else Collator.TERTIARY
      }

    companion object {
      val DEFAULT = NaturalOrderComparator(
        ignoreCase = true,
        shouldSkip = { it.isWhitespace() },
      )
    }

    override fun compare(a: String, b: String): Int {
      var ia = 0
      var ib = 0

      while (true) {
        // Skip ignored characters (whitespace by default)
        while (ia < a.length && shouldSkip(a[ia])) ia++
        while (ib < b.length && shouldSkip(b[ib])) ib++

        // One or both strings ended => shorter string is smaller
        if (ia >= a.length || ib >= b.length) {
          return when {
            ia >= a.length && ib >= b.length -> 0
            ia >= a.length -> -1
            else -> 1
          }
        }

        val numA = parseNumber(a, ia)
        val numB = parseNumber(b, ib)

        when {
          numA != null && numB != null -> {
            // Both numeric: compare by value (BigInteger, no overflow)
            val cmp = numA.value.compareTo(numB.value)
            if (cmp != 0) return cmp

            // Values equal: prefer fewer digits (shorter run first) so that
            // "1" sorts before "01" deterministically.
            val lenCmp = numA.rawLength.compareTo(numB.rawLength)
            if (lenCmp != 0) return lenCmp

            ia = numA.exclusiveEndIndex
            ib = numB.exclusiveEndIndex
          }

          numA != null && numB == null -> {
            // digits before letters/text
            return -1
          }

          numB != null && numA == null -> {
            return 1
          }

          else -> {
            // Both are non-digit text runs. Compare the whole run with a
            // pinyin-aware Collator so Chinese sorts by pronunciation, and
            // advance past the entire run (not a single char).
            val runA = readTextRun(a, ia)
            val runB = readTextRun(b, ib)
            val cmp = compareText(runA.text, runB.text)
            if (cmp != 0) return cmp
            ia = runA.exclusiveEndIndex
            ib = runB.exclusiveEndIndex
          }
        }
      }
    }

    /** Read a consecutive run of non-digit, non-skipped characters. */
    private fun readTextRun(s: String, start: Int): TextRun {
      var i = start
      val sb = StringBuilder()
      while (i < s.length) {
        val c = s[i]
        if (c.isDigit()) break
        if (!shouldSkip(c)) sb.append(c)
        i++
      }
      return TextRun(sb.toString(), i)
    }

    /** Collator is stateful; clone per call to stay thread-safe. */
    private fun compareText(a: String, b: String): Int =
      synchronized(baseCollator) { baseCollator.compare(a, b) }

    private data class TextRun(val text: String, val exclusiveEndIndex: Int)

    private data class ParsedNumber(
      val value: BigInteger,
      val rawLength: Int,
      val exclusiveEndIndex: Int,
    )

    private fun parseNumber(s: String, start: Int): ParsedNumber? {
      var i = start
      while (i < s.length && s[i].isDigit()) i++
      if (i == start) return null

      val raw = s.substring(start, i)
      return ParsedNumber(
        value = BigInteger(raw),
        rawLength = raw.length,
        exclusiveEndIndex = i,
      )
    }
  }
}
