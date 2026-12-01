package app.marlboroadvance.mpvex.ui.player.controls.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CatchingPokemon
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.marlboroadvance.mpvex.preferences.AppearancePreferences
import app.marlboroadvance.mpvex.preferences.preference.collectAsState
import app.marlboroadvance.mpvex.ui.player.controls.LocalPlayerButtonsClickEvent
import app.marlboroadvance.mpvex.ui.theme.spacing
import app.marlboroadvance.mpvex.ui.utils.debouncedCombinedClickable
import org.koin.compose.koinInject

@Suppress("ModifierClickableOrder")
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ControlsButton(
  icon: ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  onLongClick: () -> Unit = {},
  title: String? = null,
  color: Color? = null,
  iconSize: Dp = 20.dp,
  iconPadding: Dp? = null,
  customContent: (@Composable () -> Unit)? = null,
  glass: Boolean = false,
  squircle: Boolean = false,
  noBackground: Boolean = false,
  rippleEnabled: Boolean = true,
) {
  val resolvedIconPadding = iconPadding ?: MaterialTheme.spacing.small
  val interactionSource = remember { MutableInteractionSource() }
  val appearancePreferences = koinInject<AppearancePreferences>()
  val hideBackground by appearancePreferences.hidePlayerButtonsBackground.collectAsState()

  val clickEvent = LocalPlayerButtonsClickEvent.current
  val buttonShape = if (squircle) RoundedCornerShape(16.dp) else CircleShape
  Surface(
    modifier =
      modifier
        .debouncedCombinedClickable(
          debounceTime = 300L,
          onClick = {
            clickEvent()
            onClick()
          },
          onLongClick = onLongClick,
          interactionSource = interactionSource,
          indication = if (rippleEnabled) ripple() else null,
        )
        .clip(buttonShape),
    shape = buttonShape,
    color =
      when {
        noBackground -> Color.Transparent
        glass -> Color.White.copy(alpha = 0.14f)
        squircle -> Color.Black.copy(alpha = 0.6f)
        hideBackground -> Color.Transparent
        else -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f)
      },
    contentColor = color ?: MaterialTheme.colorScheme.onSurface,
    tonalElevation = 0.dp,
    shadowElevation = if (glass) 8.dp else 0.dp,
    border =
      when {
        noBackground -> null
        glass -> BorderStroke(1.5.dp, Color.White.copy(alpha = 0.55f))
        hideBackground -> null
        else ->
          BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
          )
      },
  ) {
    // 玻璃质感：对角高光渐变（左上亮、右下暗），叠加在半透明底色上
    if (glass) {
      Box(
        Modifier
          .fillMaxSize()
          .drawBehind {
            drawRect(
              brush =
                Brush.linearGradient(
                  colors =
                    listOf(
                      Color.White.copy(alpha = 0.28f),
                      Color.White.copy(alpha = 0.04f),
                      Color.Black.copy(alpha = 0.10f),
                    ),
                  start = Offset(0f, 0f),
                  end = Offset(size.width, size.height),
                )
            )
          },
      )
    }
    if (customContent != null) {
      customContent()
    } else {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = color ?: MaterialTheme.colorScheme.onSurface,
        modifier =
          Modifier
            .padding(resolvedIconPadding)
            .size(iconSize),
      )
    }
  }
}

@Composable
fun ControlsGroup(
  modifier: Modifier = Modifier,
  content: @Composable RowScope.() -> Unit,
) {
  val spacing = MaterialTheme.spacing

  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement =
      androidx.compose.foundation.layout.Arrangement
        .spacedBy(spacing.extraSmall),
    content = content,
  )
}

@Preview
@Composable
private fun PreviewControlsButton() {
  ControlsButton(
    Icons.Default.CatchingPokemon,
    onClick = {},
  )
}
