package app.marlboroadvance.mpvex.utils.media

/**
 * Parses the opera title displayed by the player from a video's display name.
 *
 * Rules confirmed for the local build:
 * - Keep the genre prefix and the space between genre and title, e.g. "豫剧 卷席筒".
 * - Strip the file extension and episode/volume/quality suffixes (e.g. "第3集", "01", "全本").
 * - Normalize underscores and repeated whitespace to a single space.
 * - Remove all punctuation/symbols (e.g. 《》「」() ·) and digits, keeping only
 *   letters (Chinese/English text) and spaces.
 */
object OperaTitleUtils {
  private val nonTextSymbols = Regex("""[^\p{L}\p{N}\s]+""")
  private val lettersAndSpacesOnly = Regex("""[^\p{L}\s]+""")
  private val videoExtension = Regex("""\.[A-Za-z0-9]{1,5}$""")

  private val trailingEpisodePattern =
    Regex(
      """[\s_\-.]*(?:第\s*[0-9０-９一二三四五六七八九十百千零〇两]+\s*[集部场回折段期]|[上下][集部]|全本|全集|完整版|高清|超清|蓝光|1080[Pp]|720[Pp]|480[Pp]|4[Kk]|[Ee][Pp]?\s*0?[0-9]{1,3}|[0-9]{1,3}\s*集|[0-9]{1,3})\s*$""",
    )

  /** Insert the space after a known genre prefix when the file name omitted it. */
  private val genres =
    listOf(
      "河北梆子", "豫南花鼓戏", "山东梆子", "上党梆子", "黄梅戏", "花鼓戏", "二人转",
      "泗州戏", "柳琴戏", "皮影戏", "音乐剧", "豫剧", "京剧", "曲剧", "越调", "评剧",
      "晋剧", "秦腔", "川剧", "粤剧", "越剧", "昆曲", "昆剧", "吕剧", "潮剧", "汉剧",
      "湘剧", "赣剧", "闽剧", "婺剧", "锡剧", "淮剧", "扬剧", "楚剧", "茂腔", "道情",
      "坠子", "梆子", "话剧", "歌剧", "舞剧", "相声", "小品",
    ).sortedByDescending { it.length }

  /** Whether a parsed word is a known opera genre prefix (e.g. 豫剧, 黄梅戏, 京剧). */
  fun isGenre(word: String): Boolean = word in genres

  fun parse(displayName: String): String {
    var name = displayName.trim().substringAfterLast('/')
    name = name.replace(videoExtension, "")
    name = name.replace('_', ' ').replace('-', ' ').replace(nonTextSymbols, "")
    repeat(5) {
      val stripped = name.replace(trailingEpisodePattern, "")
      if (stripped == name) return@repeat
      name = stripped
    }
    // Digits (e.g. "202", "2024") are never part of the displayed opera name.
    name = name.replace(lettersAndSpacesOnly, "")
    name = name.replace(Regex("""\s+"""), " ").trim()
    for (genre in genres) {
      if (name.startsWith(genre) && name.length > genre.length && !name[genre.length].isWhitespace()) {
        name = name.substring(0, genre.length) + " " + name.substring(genre.length)
        break
      }
    }
    return name.ifBlank {
      displayName.substringBeforeLast('.').replace(lettersAndSpacesOnly, " ").trim().ifBlank { displayName }
    }
  }
}
