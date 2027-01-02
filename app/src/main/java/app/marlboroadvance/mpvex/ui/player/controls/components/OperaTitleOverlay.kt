package app.marlboroadvance.mpvex.ui.player.controls.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.min

/**
 * Vertical opera title drawn on the left edge of the *actual video frame*.
 *
 * - The horizontal position is anchored to `videoLeft + inset`, never inside the
 *   letterbox/pillarbox black bars.
 * - It also respects the left display cutout by taking `max(videoLeft, cutoutLeft) + inset`,
 *   so a punch-hole camera on the left side is avoided by horizontal indentation.
 * - Characters are stacked vertically (not rotated), with the genre prefix and
 *   its space preserved: e.g. "豫剧 卷席筒".
 *
 * No click/pointer modifiers are applied, so touches pass through to GestureHandler.
 */
@Composable
fun OperaTitleOverlay(
  title: String,
  videoAspect: Float?,
  cutoutLeftPx: Int,
  modifier: Modifier = Modifier,
) {
  val words =
    title
      .substringAfterLast('/')
      .trim()
      .split(Regex("""\s+"""))
      .filter { it.isNotEmpty() }
  if (words.isEmpty()) return

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val density = LocalDensity.current
    val containerW = with(density) { maxWidth.toPx() }
    val containerH = with(density) { maxHeight.toPx() }
    if (containerW <= 0f || containerH <= 0f) return@BoxWithConstraints

    val aspect = videoAspect?.takeIf { it > 0.1f } ?: (containerW / containerH)
    val contentW = if (containerW / containerH > aspect) containerH * aspect else containerW
    val videoLeft = (containerW - contentW) / 2f
    val insetPx = with(density) { 12.dp.toPx() }
    val leftPx =
      min(
        max(videoLeft, cutoutLeftPx.toFloat()) + insetPx,
        containerW * 0.42f,
      )

    val totalChars = words.sumOf { it.length }
    val wordGaps = maxOf(0, words.size - 1)
    val gapPx = with(density) { 4.dp.toPx() }
    val maxOverlayHeight = containerH * 0.78f - with(density) { 12.dp.toPx() }
    val stepPx =
      min(
        with(density) { 11.dp.toPx() },
        (maxOverlayHeight - wordGaps * gapPx) / maxOf(1, totalChars),
      ).coerceAtLeast(with(density) { 7.dp.toPx() })
    // stepPx is already in pixels; converting to sp must divide by density * fontScale,
    // otherwise the font ends up density-times too large.
    val pxToSp = 1f / (density.density * density.fontScale)
    val fontSize = (stepPx * 0.84f * pxToSp).sp
    val lineHeight = (stepPx * pxToSp).sp

    Box(
      modifier =
        Modifier
          .offset(x = with(density) { leftPx.toDp() })
          .fillMaxHeight(),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier =
          Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(Color(0x99000000))
            .border(0.75.dp, Color(0x66F5D98B), RoundedCornerShape(5.dp))
            .padding(horizontal = 3.dp, vertical = 5.dp),
      ) {
        words.forEachIndexed { wordIndex, word ->
          if (wordIndex > 0) {
            Spacer(modifier = Modifier.height(with(density) { gapPx.toDp() }))
          }
          for (char in word) {
            Text(
              text = char.toString(),
              color = Color(0xFFF7E3A1),
              fontSize = fontSize,
              fontWeight = FontWeight.SemiBold,
              lineHeight = lineHeight,
              style =
                TextStyle(
                  shadow = Shadow(color = Color.Black, offset = Offset(1f, 1f), blurRadius = 2f),
                ),
            )
          }
        }
      }
    }
  }
}
