package app.marlboroadvance.mpvex.ui.preferences

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.marlboroadvance.mpvex.database.repository.OperaTitleMarkRepository
import app.marlboroadvance.mpvex.domain.media.model.Video
import app.marlboroadvance.mpvex.presentation.Screen
import app.marlboroadvance.mpvex.repository.MediaFileRepository
import app.marlboroadvance.mpvex.ui.utils.LocalBackStack
import app.marlboroadvance.mpvex.utils.media.OperaTitleUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject
import java.text.Collator
import java.util.Locale

/** Batch management of videos whose on-screen opera title is not burned into the frame. */
@Serializable
object OperaTitleMarkManagementScreen : Screen {
  @OptIn(ExperimentalMaterial3Api::class)
  @Composable
  override fun Content() {
    val backstack = LocalBackStack.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = koinInject<OperaTitleMarkRepository>()
    val markedNames by repository.markedNames.collectAsState()

    var videos by remember { mutableStateOf<List<Video>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
      val found =
        withContext(Dispatchers.IO) {
          val folders = MediaFileRepository.getAllVideoFoldersFast(context, showHiddenFiles = false)
          MediaFileRepository.getVideosForBuckets(context, folders.map { it.bucketId }.toSet())
        }
      val collator = Collator.getInstance(Locale.SIMPLIFIED_CHINESE)
      videos =
        found
          .distinctBy { it.displayName }
          .sortedWith { a, b -> collator.compare(a.displayName, b.displayName) }
      isLoading = false
    }

    Scaffold(
      topBar = {
        TopAppBar(
          title = { Text("戏曲名标记管理") },
          navigationIcon = {
            IconButton(onClick = backstack::removeLastOrNull) {
              Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null)
            }
          },
        )
      },
    ) { padding ->
      Column(
        modifier =
          Modifier
            .fillMaxSize()
            .padding(padding),
      ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
          Text(
            text = "勾选画面没有烧录戏曲名的视频，打开播放器设置中的「显示戏曲名」开关后，将在画面左侧竖排显示从文件名解析的剧名（如「豫剧 卷席筒」，不含集数后缀）。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "已标记 ${markedNames.size} 个 / 共 ${videos.size} 个视频",
              style = MaterialTheme.typography.labelLarge,
            )
            Row {
              TextButton(
                onClick = {
                  scope.launch {
                    repository.mark(videos.map { it.displayName })
                  }
                },
                enabled = videos.isNotEmpty(),
              ) {
                Text("全选")
              }
              TextButton(
                onClick = {
                  scope.launch { repository.clearAll() }
                },
                enabled = markedNames.isNotEmpty(),
              ) {
                Text("清空标记")
              }
            }
          }
        }

        if (isLoading) {
          Text(
            text = "正在扫描视频…",
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            style = MaterialTheme.typography.bodyMedium,
          )
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
          ) {
            items(
              items = videos,
              key = { it.displayName },
            ) { video ->
              val checked = video.displayName in markedNames
              ListItem(
                headlineContent = {
                  Text(text = OperaTitleUtils.parse(video.displayName))
                },
                supportingContent = {
                  Text(text = video.displayName)
                },
                trailingContent = {
                  Checkbox(
                    checked = checked,
                    onCheckedChange = { next ->
                      scope.launch {
                        if (next) {
                          repository.mark(listOf(video.displayName))
                        } else {
                          repository.unmark(listOf(video.displayName))
                        }
                      }
                    },
                  )
                },
              )
            }
          }
        }
      }
    }
  }
}
