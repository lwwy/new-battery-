package app.marlboroadvance.mpvex.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Marks a video as "no burned-in opera title", so the player overlays the title
 * parsed from its file name when the display switch is enabled.
 *
 * Keyed by MediaStore DISPLAY_NAME (e.g. "豫剧 卷席筒 第3集.mp4") rather than a
 * filesystem path: the player receives a resolved playable URI and exposes the
 * display name through `media-title`, while the browser list has the same
 * display name. Matching on the display name therefore works consistently for
 * both content:// URIs and direct file paths.
 */
@Entity(tableName = "opera_title_mark")
data class OperaTitleMarkEntity(
  @PrimaryKey
  val displayName: String,
  val markedAt: Long,
)
