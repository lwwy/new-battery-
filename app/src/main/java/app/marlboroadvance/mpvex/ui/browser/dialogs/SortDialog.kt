package app.marlboroadvance.mpvex.ui.browser.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SortDialog(
  isOpen: Boolean,
  onDismiss: () -> Unit,
  title: String,
  sortType: String,
  onSortTypeChange: (String) -> Unit,
  sortOrderAsc: Boolean,
  onSortOrderChange: (Boolean) -> Unit,
  types: List<String>,
  icons: List<ImageVector>,
  getLabelForType: (String, Boolean) -> Pair<String, String>,
  modifier: Modifier = Modifier,
  visibilityToggles: List<VisibilityToggle> = emptyList(),
  viewModeSelector: ViewModeSelector? = null,
  showSortOptions: Boolean = true,
  showSortOrder: Boolean = true,
) {
  if (!isOpen) return

  val (ascLabel, descLabel) = getLabelForType(sortType, sortOrderAsc)

  BasicAlertDialog(
    onDismissRequest = onDismiss,
    modifier = modifier,
  ) {
    Surface(
      color = MaterialTheme.colorScheme.surfaceContainerHigh,
      tonalElevation = 6.dp,
      shape = MaterialTheme.shapes.extraLarge,
    ) {
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(32.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "关闭",
              modifier = Modifier.size(20.dp),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Column(
          modifier =
            Modifier
              .fillMaxWidth()
              .heightIn(max = 460.dp)
              .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (showSortOptions) {
            SortTypeSelector(
              sortType = sortType,
              onSortTypeChange = onSortTypeChange,
              types = types,
              icons = icons,
              modifier = Modifier.fillMaxWidth(),
            )

            if (showSortOrder) {
              CompactInlineChoices(
                label = "顺序",
                options =
                  listOf(
                    Icons.Filled.KeyboardArrowUp to ascLabel,
                    Icons.Filled.KeyboardArrowDown to descLabel,
                  ),
                selectedIndex = if (sortOrderAsc) 0 else 1,
                onSelect = { onSortOrderChange(it == 0) },
              )
            }
          }

          if (viewModeSelector != null) {
            CompactInlineChoices(
              label = viewModeSelector.label,
              options =
                listOf(
                  viewModeSelector.firstOptionIcon to viewModeSelector.firstOptionLabel,
                  viewModeSelector.secondOptionIcon to viewModeSelector.secondOptionLabel,
                ),
              selectedIndex = if (viewModeSelector.isFirstOptionSelected) 0 else 1,
              onSelect = { viewModeSelector.onViewModeChange(it == 0) },
              dense = true,
            )
          }

          if (visibilityToggles.isNotEmpty()) {
            VisibilityTogglesSection(
              toggles = visibilityToggles,
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }
      }
    }
  }
}

data class VisibilityToggle(
  val label: String,
  val checked: Boolean,
  val onCheckedChange: (Boolean) -> Unit,
)

data class ViewModeSelector(
  val label: String,
  val firstOptionLabel: String,
  val secondOptionLabel: String,
  val firstOptionIcon: ImageVector,
  val secondOptionIcon: ImageVector,
  val isFirstOptionSelected: Boolean,
  val onViewModeChange: (Boolean) -> Unit,
)

@Composable
private fun CompactChoiceChip(
  icon: ImageVector?,
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  dense: Boolean = false,
) {
  val selectedContentColor =
    if (selected) MaterialTheme.colorScheme.onPrimaryContainer
    else MaterialTheme.colorScheme.onSurface
  val iconSize = if (dense) 16.dp else 18.dp
  val iconTint =
    if (selected) MaterialTheme.colorScheme.onPrimaryContainer
    else MaterialTheme.colorScheme.onSurfaceVariant

  Row(
    modifier =
      modifier
        .height(36.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(
          color =
            if (selected) {
              MaterialTheme.colorScheme.primaryContainer
            } else {
              MaterialTheme.colorScheme.surfaceContainerHighest
            },
        )
        .clickable(
          onClick = onClick,
          interactionSource = remember { MutableInteractionSource() },
          indication = ripple(bounded = true),
        )
        .padding(horizontal = if (dense) 8.dp else 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(if (dense) 4.dp else 6.dp),
  ) {
    if (icon != null) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = iconTint,
        modifier = Modifier.size(iconSize),
      )
    }
    Text(
      text = label,
      style =
        if (dense) MaterialTheme.typography.labelMedium
        else MaterialTheme.typography.labelLarge,
      fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
      color = selectedContentColor,
      maxLines = 1,
    )
  }
}

@Composable
private fun CompactInlineChoices(
  label: String,
  options: List<Pair<ImageVector, String>>,
  selectedIndex: Int,
  onSelect: (Int) -> Unit,
  modifier: Modifier = Modifier,
  dense: Boolean = false,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.Medium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      options.forEachIndexed { index, (icon, text) ->
        CompactChoiceChip(
          icon = icon,
          label = text,
          selected = index == selectedIndex,
          onClick = { onSelect(index) },
          dense = dense,
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SortTypeSelector(
  sortType: String,
  onSortTypeChange: (String) -> Unit,
  types: List<String>,
  icons: List<ImageVector>,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Text(
      text = "排序方式",
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.Medium,
      color = MaterialTheme.colorScheme.onSurface,
    )

    FlowRow(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      types.forEachIndexed { index, type ->
        CompactChoiceChip(
          icon = icons[index],
          label = type,
          selected = sortType == type,
          onClick = { onSortTypeChange(type) },
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VisibilityTogglesSection(
  toggles: List<VisibilityToggle>,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Text(
      text = "显示字段",
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.Medium,
      color = MaterialTheme.colorScheme.onSurface,
    )

    FlowRow(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
      toggles.forEach { toggle ->
        FilterChip(
          selected = toggle.checked,
          onClick = { toggle.onCheckedChange(!toggle.checked) },
          label = {
            Text(
              text = toggle.label,
              style = MaterialTheme.typography.labelMedium,
              maxLines = 1,
            )
          },
          leadingIcon =
            if (toggle.checked) {
              {
                Icon(
                  imageVector = Icons.Filled.Check,
                  contentDescription = "已选择",
                  modifier = Modifier.size(FilterChipDefaults.IconSize),
                )
              }
            } else {
              null
            },
        )
      }
    }
  }
}
