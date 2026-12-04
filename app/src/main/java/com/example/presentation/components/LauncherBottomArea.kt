package com.example.presentation.components

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.HomeItem
import com.example.domain.model.IconShapeOption
import com.example.domain.model.SearchPillPlacement
import com.example.util.toComposeShape

@Composable
fun LauncherBottomArea(
  dockItems: List<HomeItem>,
  gridColumns: Int,
  iconSizeDp: Int,
  iconShape: IconShapeOption,
  useThemedIcons: Boolean,
  showDock: Boolean,
  searchPillPlacement: SearchPillPlacement,
  showSearchMicAction: Boolean,
  notificationDotPackages: Set<String>,
  draggingItemId: String?,
  hoveredDockCol: Int?,
  hoveredMergeTargetId: String?,
  loadIcon: suspend (String) -> Bitmap?,
  loadThemedGlyph: suspend (String) -> Bitmap?,
  onDockBoundsChanged: (Rect) -> Unit,
  onLaunchApp: (HomeItem.AppShortcutItem) -> Unit,
  onOpenFolder: (HomeItem.FolderItem) -> Unit,
  onItemLongPressPopup: (HomeItem, Offset) -> Unit,
  onDragStartItem: (HomeItem, Offset) -> Unit,
  onDragMove: (Offset) -> Unit,
  onDragEnd: () -> Unit,
  onDragCancel: () -> Unit,
  onSearchClick: () -> Unit,
  onMicClick: () -> Unit,
  onLensClick: () -> Unit,
  onOpenDrawerClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val dropShape = iconShape.toComposeShape()
  val drawerCd = stringResource(R.string.cd_app_drawer)
  Column(
    modifier = modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 4.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    if (showDock) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .onGloballyPositioned { coords -> onDockBoundsChanged(coords.boundsInRoot()) }
            .padding(vertical = 4.dp)
            .testTag("home_dock_row"),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        for (col in 0 until gridColumns) {
          val dockItem = dockItems.firstOrNull { it.col == col }
          val isHovered = draggingItemId != null && hoveredDockCol == col
          val isBeingDragged = dockItem != null && dockItem.id == draggingItemId
          val isMergeTarget = dockItem != null && dockItem.id == hoveredMergeTargetId

          Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.Center,
          ) {
            if (isHovered) {
              Box(
                modifier =
                  Modifier.size(iconSizeDp.dp + 6.dp)
                    .clip(dropShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.34f))
                    .border(
                      1.75.dp,
                      MaterialTheme.colorScheme.primary.copy(alpha = 0.78f),
                      dropShape,
                    )
              )
            }

            when (dockItem) {
              is HomeItem.AppShortcutItem ->
                DraggableHomeIconTile(
                  label = dockItem.label,
                  componentKey = dockItem.componentKey,
                  iconSize = iconSizeDp.dp,
                  iconShape = iconShape,
                  showLabel = false,
                  useThemedIcons = useThemedIcons,
                  isMergeTarget = isMergeTarget,
                  hasNotificationDot = dockItem.packageName in notificationDotPackages,
                  isPinnedShortcut = dockItem.shortcutId != null,
                  loadIcon = loadIcon,
                  loadThemedGlyph = loadThemedGlyph,
                  onTap = { onLaunchApp(dockItem) },
                  onLongPressPopup = { offset -> onItemLongPressPopup(dockItem, offset) },
                  onDragStart = { offset -> onDragStartItem(dockItem, offset) },
                  onDragMove = onDragMove,
                  onDragEnd = onDragEnd,
                  onDragCancel = onDragCancel,
                  modifier = Modifier.alpha(if (isBeingDragged) 0.20f else 1f),
                  testTag = "dock_app_${dockItem.componentKey}",
                )
              is HomeItem.FolderItem ->
                DraggableFolderTile(
                  folder = dockItem,
                  iconSize = iconSizeDp.dp,
                  iconShape = iconShape,
                  showLabel = false,
                  useThemedIcons = useThemedIcons,
                  isMergeTarget = isMergeTarget,
                  hasNotificationDot = dockItem.items.any { it.packageName in notificationDotPackages },
                  loadIcon = loadIcon,
                  loadThemedGlyph = loadThemedGlyph,
                  onTap = { onOpenFolder(dockItem) },
                  onLongPressPopup = { offset -> onItemLongPressPopup(dockItem, offset) },
                  onDragStart = { offset -> onDragStartItem(dockItem, offset) },
                  onDragMove = onDragMove,
                  onDragEnd = onDragEnd,
                  onDragCancel = onDragCancel,
                  modifier = Modifier.alpha(if (isBeingDragged) 0.20f else 1f),
                )
              else -> Spacer(modifier = Modifier.height((iconSizeDp + 4).dp))
            }
          }
        }
      }
    }

    if (searchPillPlacement == SearchPillPlacement.BOTTOM) {
      SearchPill(
        showMicAction = showSearchMicAction,
        onSearchClick = onSearchClick,
        onMicClick = onMicClick,
        onLensClick = onLensClick,
        modifier = Modifier.padding(top = if (showDock) 10.dp else 4.dp, bottom = 6.dp),
      )
    }

    // Invisible tap/a11y drawer trigger area cleanly positioned above system navigation bar
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(10.dp)
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onOpenDrawerClick,
          )
          .semantics { contentDescription = drawerCd }
          .testTag("open_drawer_handle")
    )
  }
}
