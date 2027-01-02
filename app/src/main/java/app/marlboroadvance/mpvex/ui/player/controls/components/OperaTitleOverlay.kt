package app.marlboroadvance.mpvex.ui.player.controls.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.marlboroadvance.mpvex.R
import app.marlboroadvance.mpvex.utils.media.OperaTitleUtils
import kotlin.math.min

/** Genre prefix uses Source Han Sans Bold (思源黑体); opera name uses Source Han Serif Bold (思源宋体). */
private val GenreFontFamily =
  FontFamily(Font(R.font.source_han_sans_sc_bold, FontWeight.Bold))

private val NameFontFamily =
  FontFamily(Font(R.font.source_han_serif_sc_bold, FontWeight.Bold))

/**
 * Vertical opera title drawn on the left edge of the *actual video frame*, styled like a
 * CCTV opera watermark: small genre prefix, thin vertical divider, larger bold opera name.
 *
 * - Horizontal position is anchored to `max(videoLeft, cutoutLeft) + inset`, never inside
 *   letterbox/pillarbox black bars and horizontally indented past a left punch-hole camera.
 * - Characters are stacked vertically (not rotated), e.g. "京剧 ┃ 春草闯堂".
 * - No background pill; white text with a soft black shadow stays readable on light and dark frames.
 * - No click/pointer modifiers are applied, so touches pass through to GestureHandler.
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

  val genre = words.firstOrNull()?.takeIf { OperaTitleUtils.isGenre(it) && words.size > 1 }
  val nameWords = if (genre != null) words.drop(1) else words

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
        maxOf(videoLeft, cutoutLeftPx.toFloat()) + insetPx,
        containerW * 0.42f,
      )

    // Base metrics in pixels; scale down proportionally for very long titles.
    // genreStepBase * 0.86 = 15sp; nameStepBase * 0.864 = 18sp
    val genreStepBase = with(density) { 17.44.dp.toPx() }
    val nameStepBase = with(density) { 20.83.dp.toPx() }
    val dividerHBase = with(density) { 18.dp.toPx() }
    val dividerGapBase = with(density) { 8.dp.toPx() }
    val nameWordGapBase = with(density) { 6.dp.toPx() }

    val baseHeight =
      (genre?.length ?: 0) * genreStepBase +
        (if (genre != null) dividerHBase + 2 * dividerGapBase else 0f) +
        nameWords.sumOf { it.length } * nameStepBase +
        maxOf(0, nameWords.size - 1) * nameWordGapBase
    val maxOverlayHeight = containerH * 0.8f - with(density) { 16.dp.toPx() }
    val scale = if (baseHeight > maxOverlayHeight && baseHeight > 0f) maxOverlayHeight / baseHeight else 1f

    val genreStepPx = genreStepBase * scale
    val nameStepPx = nameStepBase * scale
    val dividerGapPx = dividerGapBase * scale
    val dividerHPx = dividerHBase * scale
    val nameWordGapPx = nameWordGapBase * scale
    // stepPx is already in pixels; converting to sp must divide by density * fontScale.
    val pxToSp = 1f / (density.density * density.fontScale)
    val genreFontSize = (genreStepPx * 0.86f * pxToSp).sp
    val genreLineHeight = (genreStepPx * pxToSp).sp
    val nameFontSize = (nameStepPx * 0.864f * pxToSp).sp
    val nameLineHeight = (nameStepPx * pxToSp).sp
    val shadowBlur = with(density) { 3.dp.toPx() }
    val textStyle =
      TextStyle(
        shadow = Shadow(color = Color(0xCC000000), offset = Offset(0f, 0f), blurRadius = shadowBlur),
      )

    Box(
      modifier =
        Modifier
          .offset(x = with(density) { leftPx.toDp() })
          .fillMaxHeight(),
      contentAlignment = Alignment.Center,
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (genre != null) {
          for (char in genre) {
            Text(
              text = char.toString(),
              color = Color.White.copy(alpha = 0.9f),
              fontFamily = GenreFontFamily,
              fontSize = genreFontSize,
              fontWeight = FontWeight.Bold,
              lineHeight = genreLineHeight,
              style = textStyle,
            )
          }
          Spacer(modifier = Modifier.height(with(density) { dividerGapPx.toDp() }))
          Box(
            modifier =
              Modifier
                .width((1.5f * scale).coerceAtLeast(1f).dp)
                .height(with(density) { dividerHPx.toDp() })
                .background(Color.White.copy(alpha = 0.78f)),
          )
          Spacer(modifier = Modifier.height(with(density) { dividerGapPx.toDp() }))
        }
        nameWords.forEachIndexed { wordIndex, word ->
          if (wordIndex > 0) {
            Spacer(modifier = Modifier.height(with(density) { nameWordGapPx.toDp() }))
          }
          for (char in word) {
            Text(
              text = char.toString(),
              color = Color.White,
              fontFamily = NameFontFamily,
              fontSize = nameFontSize,
              fontWeight = FontWeight.Bold,
              lineHeight = nameLineHeight,
              style = textStyle,
            )
          }
        }
      }
    }
  }
}
