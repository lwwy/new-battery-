package app.marlboroadvance.mpvex.ui.browser.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Title
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Mark state of the currently selected videos, used to tint the opera-title action. */
enum class OperaTitleMarkState {
  NONE,
  PARTIAL,
  ALL,
}

@Composable
fun BrowserBottomBar(
  isSelectionMode: Boolean,
  onCopyClick: () -> Unit,
  onMoveClick: () -> Unit,
  onRenameClick: () -> Unit,
  onDeleteClick: () -> Unit,
  onAddToPlaylistClick: () -> Unit,
  onMarkOperaTitleClick: () -> Unit = {},
  modifier: Modifier = Modifier,
  showCopy: Boolean = true,
  showMove: Boolean = true,
  showRename: Boolean = true,
  showDelete: Boolean = true,
  showAddToPlaylist: Boolean = true,
  showMarkOperaTitle: Boolean = false,
  operaTitleMarkState: OperaTitleMarkState = OperaTitleMarkState.NONE,
) {
  AnimatedVisibility(
    visible = isSelectionMode,
    enter = slideInVertically(initialOffsetY = { it }),
    exit = slideOutVertically(targetOffsetY = { it }),
  ) {
    BottomAppBar(
      modifier = modifier,
      containerColor = MaterialTheme.colorScheme.surfaceContainer,
      tonalElevation = 3.dp,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (showCopy) {
          IconButton(onClick = onCopyClick) {
            Icon(
              imageVector = Icons.Default.ContentCopy,
              contentDescription = "Copy",
              tint = MaterialTheme.colorScheme.secondary,
            )
          }
        }

        if (showMove) {
          IconButton(onClick = onMoveClick) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.DriveFileMove,
              contentDescription = "Move",
              tint = MaterialTheme.colorScheme.secondary,
            )
          }
        }

        if (showAddToPlaylist) {
          IconButton(onClick = onAddToPlaylistClick) {
            Icon(
              imageVector = Icons.Default.PlaylistAdd,
              contentDescription = "Add to Playlist",
              tint = MaterialTheme.colorScheme.secondary,
            )
          }
        }

        IconButton(
          onClick = onRenameClick,
          enabled = showRename,
        ) {
          Icon(
            imageVector = Icons.Default.DriveFileRenameOutline,
            contentDescription = "Rename",
            tint = if (showRename) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface.copy(
              alpha = 0.38f,
            ),
          )
        }

        if (showMarkOperaTitle) {
          val markTint =
            when (operaTitleMarkState) {
              OperaTitleMarkState.ALL -> Color(0xFFF0B429)
              OperaTitleMarkState.PARTIAL -> Color(0xFFF0B429).copy(alpha = 0.6f)
              OperaTitleMarkState.NONE -> MaterialTheme.colorScheme.secondary
            }
          IconButton(onClick = onMarkOperaTitleClick) {
            Icon(
              imageVector = Icons.Filled.Title,
              contentDescription = "标记戏曲名",
              tint = markTint,
            )
          }
        }

        if (showDelete) {
          IconButton(onClick = onDeleteClick) {
            Icon(
              imageVector = Icons.Default.Delete,
              contentDescription = "Delete",
              tint = MaterialTheme.colorScheme.error,
            )
          }
        }
      }
    }
  }
}
