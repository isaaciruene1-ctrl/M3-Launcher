package com.example.presentation.components

import android.graphics.Bitmap
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.HomeItem
import com.example.domain.model.IconShapeOption
import com.example.util.toComposeShape

@Composable
fun HomeAppGrid(
  items: List<HomeItem>,
  pageIndex: Int,
  gridColumns: Int,
  gridRows: Int,
  iconSizeDp: Int,
  iconShape: IconShapeOption,
  showLabels: Boolean,
  useThemedIcons: Boolean,
  notificationDotPackages: Set<String>,
  draggingItem: HomeItem?,
  isDraggingShortcut: Boolean,
  hoveredGridCell: Pair<Int, Int>?,
  hoveredMergeTargetId: String?,
  loadIcon: suspend (String) -> Bitmap?,
  loadThemedGlyph: suspend (String) -> Bitmap?,
  onGridBoundsChanged: (Rect) -> Unit,
  onLaunchApp: (HomeItem.AppShortcutItem) -> Unit,
  onOpenFolder: (HomeItem.FolderItem) -> Unit,
  onItemLongPressPopup: (HomeItem, Offset) -> Unit,
  onDragStartItem: (HomeItem, Offset) -> Unit,
  onDragMove: (Offset) -> Unit,
  onDragEnd: () -> Unit,
  onDragCancel: () -> Unit,
  renderWidget: @Composable (HomeItem.WidgetHomeItem, Modifier) -> Unit,
  modifier: Modifier = Modifier,
) {
  val draggingItemId = draggingItem?.id
  BoxWithConstraints(
    modifier = modifier.fillMaxSize().testTag("home_grid_page_$pageIndex"),
    contentAlignment = Alignment.TopCenter,
  ) {
    val safeCols = gridColumns.coerceAtLeast(1)
    val safeRows = gridRows.coerceAtLeast(1)
    val cellWidth = maxWidth / safeCols
    val maxRowHeight = maxHeight / safeRows
    val naturalRowHeight = iconSizeDp.dp + (if (showLabels) 46.dp else 24.dp)
    val cellHeight = minOf(maxRowHeight, naturalRowHeight)
    val gridContentHeight = cellHeight * safeRows
    val effectiveIconSize =
      iconSizeDp.dp.coerceAtMost(
        (minOf(cellWidth, cellHeight) - if (showLabels) 26.dp else 12.dp).coerceAtLeast(40.dp)
      )

    Box(
      modifier =
        Modifier.size(width = maxWidth, height = gridContentHeight)
          .onGloballyPositioned { coords -> onGridBoundsChanged(coords.boundsInRoot()) }
    ) {
      // Accurate, spring-interpolated drop target footprint matching exact icon or widget span size
      if ((draggingItem != null || isDraggingShortcut) && hoveredGridCell != null) {
        val spanCols = (draggingItem?.colSpan ?: 1).coerceIn(1, safeCols)
        val spanRows = (draggingItem?.rowSpan ?: 1).coerceIn(1, safeRows)
        val (rawRow, rawCol) = hoveredGridCell
        val clampedRow = rawRow.coerceIn(0, (safeRows - spanRows).coerceAtLeast(0))
        val clampedCol = rawCol.coerceIn(0, (safeCols - spanCols).coerceAtLeast(0))

        val animX by
          animateDpAsState(
            targetValue = cellWidth * clampedCol,
            animationSpec =
              spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
            label = "dropHighlightX",
          )
        val animY by
          animateDpAsState(
            targetValue = cellHeight * clampedRow,
            animationSpec =
              spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
            label = "dropHighlightY",
          )

        if (spanCols == 1 && spanRows == 1) {
          val shape = iconShape.toComposeShape()
          Box(
            modifier =
              Modifier.offset(x = animX, y = animY)
                .size(width = cellWidth, height = cellHeight),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
            ) {
              Box(
                modifier =
                  Modifier.size(effectiveIconSize + 6.dp)
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.34f))
                    .border(
                      width = 1.75.dp,
                      color = MaterialTheme.colorScheme.primary.copy(alpha = 0.78f),
                      shape = shape,
                    )
              )
              if (showLabels) {
                Spacer(modifier = Modifier.height(5.dp))
                Spacer(modifier = Modifier.height(15.dp))
              }
            }
          }
        } else {
          val widgetShape = RoundedCornerShape(22.dp)
          Box(
            modifier =
              Modifier.offset(x = animX, y = animY)
                .size(width = cellWidth * spanCols, height = cellHeight * spanRows)
                .padding(5.dp)
                .clip(widgetShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.24f))
                .border(
                  width = 2.dp,
                  color = MaterialTheme.colorScheme.primary.copy(alpha = 0.78f),
                  shape = widgetShape,
                )
          )
        }
      }

      items.forEach { item ->
        val itemWidth = cellWidth * item.colSpan
        val itemHeight = cellHeight * item.rowSpan
        val isBeingDragged = item.id == draggingItemId
        val isMergeTarget = item.id == hoveredMergeTargetId

        val cellModifier =
          Modifier.offset(x = cellWidth * item.col, y = cellHeight * item.row)
            .size(width = itemWidth, height = itemHeight)
            .alpha(if (isBeingDragged) 0.20f else 1f)

        Box(modifier = cellModifier, contentAlignment = Alignment.Center) {
          when (item) {
            is HomeItem.AppShortcutItem -> {
              DraggableHomeIconTile(
                label = item.label,
                componentKey = item.componentKey,
                iconSize = effectiveIconSize,
                iconShape = iconShape,
                showLabel = showLabels,
                useThemedIcons = useThemedIcons,
                isMergeTarget = isMergeTarget,
                hasNotificationDot = item.packageName in notificationDotPackages,
                isPinnedShortcut = item.shortcutId != null,
                loadIcon = loadIcon,
                loadThemedGlyph = loadThemedGlyph,
                onTap = { onLaunchApp(item) },
                onLongPressPopup = { offset -> onItemLongPressPopup(item, offset) },
                onDragStart = { offset -> onDragStartItem(item, offset) },
                onDragMove = onDragMove,
                onDragEnd = onDragEnd,
                onDragCancel = onDragCancel,
                labelColor = Color.White,
                testTag = "home_app_${item.componentKey}",
              )
            }
            is HomeItem.FolderItem -> {
              val folderHasDot = item.items.any { it.packageName in notificationDotPackages }
              DraggableFolderTile(
                folder = item,
                iconSize = effectiveIconSize,
                iconShape = iconShape,
                showLabel = showLabels,
                useThemedIcons = useThemedIcons,
                isMergeTarget = isMergeTarget,
                hasNotificationDot = folderHasDot,
                loadIcon = loadIcon,
                loadThemedGlyph = loadThemedGlyph,
                onTap = { onOpenFolder(item) },
                onLongPressPopup = { offset -> onItemLongPressPopup(item, offset) },
                onDragStart = { offset -> onDragStartItem(item, offset) },
                onDragMove = onDragMove,
                onDragEnd = onDragEnd,
                onDragCancel = onDragCancel,
                labelColor = Color.White,
              )
            }
            is HomeItem.WidgetHomeItem -> {
              renderWidget(item, Modifier.fillMaxSize().padding(5.dp))
            }
          }
        }
      }
    }
  }
}
