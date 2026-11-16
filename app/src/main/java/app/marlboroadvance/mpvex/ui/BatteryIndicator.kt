package app.marlboroadvance.mpvex.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext

@Composable
fun BatteryIndicator(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var batteryLevel by remember { mutableIntStateOf(100) }

    // 监听系统电量广播（极致省电，不主动轮循）
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                intent ?: return
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)

                if (level != -1 && scale > 0) {
                    batteryLevel = ((level * 100f) / scale).toInt().coerceIn(0, 100)
                }
            }
        }

        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val initialIntent = context.registerReceiver(null, filter)
        receiver.onReceive(context, initialIntent)
        context.registerReceiver(receiver, filter)

        onDispose {
            context.unregisterReceiver(receiver)
        }
    }

    // 颜色逻辑：低电量红 -> 正常绿
    val fillColor = if (batteryLevel > 20) {
        Color(0xFF4CAF50) // 绿色
    } else {
        Color(0xFFF44336) // 红色
    }

    val shellShape = RoundedCornerShape(10.dp)
    // 融合了 OperaPlayer 的填充条形状（左圆右方，视觉更还原真实电池）
    val fillShape = RoundedCornerShape(
        topStart = 6.dp, bottomStart = 6.dp,
        topEnd = 0.dp, bottomEnd = 0.dp
    )

    Row(
        modifier = modifier.semantics { contentDescription = "当前电量 $batteryLevel" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 电池主体
        Box(
            modifier = Modifier
                .width(82.dp)
                .height(40.dp)
                .background(Color.Black.copy(alpha = 0.6f), shellShape)
                .border(width = 3.dp, color = Color.White, shape = shellShape)
        ) {
            // 内层统一 3dp 留白
            Box(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                // 内部绿色/红色电量条
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxWidth((batteryLevel / 100f).coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .background(fillColor, fillShape)
                )

                // 👇👇👇 完美融合的“绝对居中”文字绘制 👇👇👇
                val textMeasurer = rememberTextMeasurer()
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            val layout = textMeasurer.measure(
                                text = "$batteryLevel",
                                style = TextStyle(
                                    color = Color.White,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Black,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    shadow = Shadow(
                                        color = Color.Black,
                                        offset = Offset(1.5f, 1.5f),
                                        blurRadius = 3f
                                    )
                                ),
                                maxLines = 1
                            )
                            // 求所有字符字形的上下边界
                            var glyphTop = Float.MAX_VALUE
                            var glyphBottom = -Float.MAX_VALUE
                            for (i in 0 until layout.layoutInput.text.length) {
                                val bb = layout.getBoundingBox(i)
                                if (bb.top < glyphTop) glyphTop = bb.top
                                if (bb.bottom > glyphBottom) glyphBottom = bb.bottom
                            }
                            val glyphH = glyphBottom - glyphTop
                            // 计算绝对居中的 X 和 Y 坐标
                            val x = (size.width - layout.size.width) / 2f
                            val y = (size.height - glyphH) / 2f - glyphTop
                            drawText(textLayoutResult = layout, topLeft = Offset(x, y))
                        }
                )
                // 👆👆👆 融合结束 👆👆👆
            }
        }

        // 右侧凸起小正极
        Box(
            modifier = Modifier
                .padding(start = 1.dp)
                .width(6.dp)
                .height(16.dp)
                .background(
                    Color.White,
                    RoundedCornerShape(
                        topStart = 0.dp,
                        topEnd = 3.dp,
                        bottomEnd = 3.dp,
                        bottomStart = 0.dp
                    )
                )
        )
    }
}
