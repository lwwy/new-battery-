package app.marlboroadvance.mpvex.utils.media

/**
 * Parses the opera title displayed by the player from a video's display name.
 *
 * Rules confirmed for the local build:
 * - Keep the genre prefix and the space between genre and title, e.g. "豫剧 卷席筒".
 * - Strip the file extension and episode/volume/quality suffixes (e.g. "第3集", "01", "全本").
 * - Normalize underscores and repeated whitespace to a single space.
 * - Remove all punctuation/symbols (e.g. 《》「」() ·), keeping only letters,
 *   digits and spaces.
 */
object OperaTitleUtils {
  private val nonTextSymbols = Regex("""[^\p{L}\p{N}\s]+""")
  private val videoExtension = Regex("""\.[A-Za-z0-9]{1,5}$""")

  private val trailingEpisodePattern =
    Regex(
      """[\s_\-.]*(?:第\s*[0-9０-９一二三四五六七八九十百千零〇两]+\s*[集部场回折段期]|[上下][集部]|全本|全集|完整版|高清|超清|蓝光|1080[Pp]|720[Pp]|480[Pp]|4[Kk]|[Ee][Pp]?\s*0?[0-9]{1,3}|[0-9]{1,3}\s*集|[0-9]{1,3})\s*$""",
    )

  fun parse(displayName: String): String {
    var name = displayName.trim().substringAfterLast('/')
    name = name.replace(videoExtension, "")
    name = name.replace('_', ' ').replace('-', ' ').replace(nonTextSymbols, "")
    repeat(5) {
      val stripped = name.replace(trailingEpisodePattern, "")
      if (stripped == name) return@repeat
      name = stripped
    }
    name = name.replace(Regex("""\s+"""), " ").trim()
    return name.ifBlank {
      displayName.substringBeforeLast('.').replace(nonTextSymbols, " ").trim().ifBlank { displayName }
    }
  }
}
