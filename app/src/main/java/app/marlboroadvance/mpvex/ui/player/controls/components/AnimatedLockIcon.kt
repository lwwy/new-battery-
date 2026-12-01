package app.marlboroadvance.mpvex.ui.player.controls.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate

/**
 * 自绘锁图标（空心细描边挂锁，参考用户截图）：
 *  - 锁体：细描边空心圆角矩形
 *  - 钥匙孔：白色实心圆点 + 下方小梯形
 *  - 锁梁：细描边半圆拱
 *
 * 动画手法取自 Android AnimatedVectorDrawable 的经典锁动画：
 * 锁梁始终【水平向右滑移】，不旋转、不下掉；解锁时滑出锁体、与锁身明显分离。
 * 用一条连续进度 [progress] + spring 弹簧驱动（用户主动触发要快）。
 *
 * @param locked true=锁定（锁梁闭合在锁体上），false=解锁（锁梁水平右移、脱离锁身）
 * @param color 图标颜色（一般传控件前景色）
 */
@Composable
fun AnimatedLockIcon(
  locked: Boolean,
  color: Color,
  modifier: Modifier = Modifier,
) {
  val progress by animateFloatAsState(
    targetValue = if (locked) 0f else 1f,
    animationSpec =
      spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium,
      ),
    label = "lock_progress",
  )

  Canvas(modifier = modifier) {
    val s = size.minDimension
    if (s <= 0f) return@Canvas
    val u = s / 100f // 以 100x100 设计稿为基准等比缩放

    val open = progress // 0 = 锁定，1 = 解锁

    // 细描边宽度（比上一版更细）
    val strokeW = 4f * u

    // ---- 锁体：空心圆角矩形（细描边）----
    drawRoundRect(
      color = color,
      topLeft = Offset(26f * u, 47f * u),
      size = Size(48f * u, 38f * u),
      cornerRadius = CornerRadius(9f * u, 9f * u),
      style = Stroke(width = strokeW),
    )

    // ---- 钥匙孔：实心圆点 + 下方小梯形 ----
    val cx = 50f * u
    val cy = 61f * u
    drawCircle(color = color, center = Offset(cx, cy), radius = 4.2f * u)
    val holePath =
      Path().apply {
        moveTo(cx - 2.2f * u, cy + 2.5f * u)
        lineTo(cx + 2.2f * u, cy + 2.5f * u)
        lineTo(cx + 4.2f * u, cy + 9f * u)
        lineTo(cx - 4.2f * u, cy + 9f * u)
        close()
      }
    drawPath(path = holePath, color = color)

    // ---- 锁梁：倒 U 形细描边，解锁时水平右移 26，与锁身明显分离（不旋转、不下掉）----
    val shackle =
      Path().apply {
        moveTo(38f * u, 47f * u)
        lineTo(38f * u, 38f * u)
        arcTo(
          rect = Rect(38f * u, 26f * u, 62f * u, 50f * u),
          startAngleDegrees = 180f,
          sweepAngleDegrees = 180f,
          forceMoveTo = false,
        )
        lineTo(62f * u, 47f * u)
      }

    translate(left = 26f * u * open) {
      drawPath(
        path = shackle,
        color = color,
        style = Stroke(width = strokeW, cap = StrokeCap.Round),
      )
    }
  }
}
