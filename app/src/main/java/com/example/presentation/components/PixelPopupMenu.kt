package com.example.presentation.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppShortcutAction
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Computes a Pixel-style popup anchor offset directly adjacent to [anchorRoot], clamped safely
 * within [rootSize] so the menu never clips off screen edges.
 */
fun computeClampedPopupOffset(
  anchorRoot: Offset,
  rootSize: IntSize,
  popupWidthPx: Int,
  popupHeightPx: Int,
  edgeMarginPx: Int,
): IntOffset {
  val safeW = rootSize.width.coerceAtLeast(popupWidthPx + edgeMarginPx * 2)
  val safeH = rootSize.height.coerceAtLeast(popupHeightPx + edgeMarginPx * 2)

  val preferredX = (anchorRoot.x - popupWidthPx * 0.45f).roundToInt()
  val clampedX = preferredX.coerceIn(edgeMarginPx, (safeW - popupWidthPx - edgeMarginPx).coerceAtLeast(edgeMarginPx))

  val spaceAbove = anchorRoot.y - edgeMarginPx
  val preferredY =
    if (spaceAbove >= popupHeightPx * 0.85f) {
      (anchorRoot.y - popupHeightPx - 12f).roundToInt()
    } else {
      (anchorRoot.y + 16f).roundToInt()
    }
  val clampedY = preferredY.coerceIn(edgeMarginPx, (safeH - popupHeightPx - edgeMarginPx).coerceAtLeast(edgeMarginPx))
  return IntOffset(clampedX, clampedY)
}

@Composable
fun PixelEmptySpacePopupMenu(
  onWallpaperStyle: () -> Unit,
  onWidgets: () -> Unit,
  onHomeSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var entered by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) { entered = true }

  val scale by
    animateFloatAsState(
      targetValue = if (entered) 1f else 0.88f,
      animationSpec =
        spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
      label = "emptyPopupScale",
    )
  val alpha by
    animateFloatAsState(
      targetValue = if (entered) 1f else 0f,
      animationSpec = spring(stiffness = Spring.StiffnessMedium),
      label = "emptyPopupAlpha",
    )

  Surface(
    shape = RoundedCornerShape(26.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    tonalElevation = 8.dp,
    shadowElevation = 10.dp,
    modifier =
      modifier
        .widthIn(min = 216.dp, max = 256.dp)
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
          this.alpha = alpha
          transformOrigin = TransformOrigin(0.5f, 0.2f)
        }
        .testTag("empty_space_popup"),
  ) {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
      PixelPopupMenuRow(
        icon = Icons.Rounded.Palette,
        label = "Wallpaper & style",
        accentTint = MaterialTheme.colorScheme.primary,
        onClick = onWallpaperStyle,
        testTag = "popup_wallpaper_style",
      )
      PixelPopupMenuRow(
        icon = Icons.Rounded.Widgets,
        label = "Widgets",
        accentTint = MaterialTheme.colorScheme.secondary,
        onClick = onWidgets,
        testTag = "popup_widgets",
      )
      PixelPopupMenuRow(
        icon = Icons.Rounded.Tune,
        label = "Home settings",
        accentTint = MaterialTheme.colorScheme.tertiary,
        onClick = onHomeSettings,
        testTag = "popup_home_settings",
      )
    }
  }
}

@Composable
fun PixelAppPopupMenu(
  appLabel: String,
  shortcuts: List<AppShortcutAction>,
  widgetCount: Int,
  isSystemApp: Boolean,
  onLaunchShortcut: (AppShortcutAction) -> Unit,
  onOpenWidgets: () -> Unit,
  onAppInfo: () -> Unit,
  onPinToHome: (() -> Unit)? = null,
  onPinToDock: (() -> Unit)? = null,
  onRemoveFromHome: (() -> Unit)? = null,
  onUninstall: (() -> Unit)? = null,
  popupWindowOffset: Offset = Offset.Zero,
  onDragShortcutStart: ((AppShortcutAction, Offset) -> Unit)? = null,
  onDragShortcutMove: ((Offset) -> Unit)? = null,
  onDragShortcutEnd: (() -> Unit)? = null,
  onDragShortcutCancel: (() -> Unit)? = null,
  showBottomCaret: Boolean = true,
  modifier: Modifier = Modifier,
) {
  var entered by remember(appLabel) { mutableStateOf(false) }
  LaunchedEffect(appLabel) { entered = true }

  val scale by
    animateFloatAsState(
      targetValue = if (entered) 1f else 0.86f,
      animationSpec =
        spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
      label = "appPopupScale",
    )
  val alpha by
    animateFloatAsState(
      targetValue = if (entered) 1f else 0f,
      animationSpec = spring(stiffness = Spring.StiffnessMedium),
      label = "appPopupAlpha",
    )

  val cardColor = MaterialTheme.colorScheme.surfaceContainerHigh
  val visibleShortcuts = shortcuts.take(4)

  Column(
    modifier =
      modifier
        .widthIn(min = 224.dp, max = 268.dp)
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
          this.alpha = alpha
          transformOrigin = TransformOrigin(0.5f, 0.85f)
        }
        .testTag("icon_anchored_popup"),
  ) {
    // Primary Actions Group Card (App info, Widgets if > 0, Pin/Remove, Uninstall if non-system)
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = cardColor,
      tonalElevation = 8.dp,
      shadowElevation = 10.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(vertical = 6.dp)) {
        PixelPopupMenuRow(
          icon = Icons.Rounded.Info,
          label = "App info",
          onClick = onAppInfo,
          testTag = "popup_app_info",
        )

        if (widgetCount > 0) {
          PixelPopupMenuRow(
            icon = Icons.Rounded.Widgets,
            label = "Widgets",
            accentTint = MaterialTheme.colorScheme.secondary,
            onClick = onOpenWidgets,
            testTag = "popup_app_widgets",
          )
        }

        if (onPinToHome != null) {
          PixelPopupMenuRow(
            icon = Icons.Rounded.AddToHomeScreen,
            label = "Pin to home",
            onClick = onPinToHome,
            testTag = "popup_pin_home",
          )
        }

        if (onPinToDock != null) {
          PixelPopupMenuRow(
            icon = Icons.Rounded.Dock,
            label = "Pin to dock",
            onClick = onPinToDock,
            testTag = "popup_pin_dock",
          )
        }

        if (onRemoveFromHome != null) {
          PixelPopupMenuRow(
            icon = Icons.Rounded.RemoveCircleOutline,
            label = "Remove",
            onClick = onRemoveFromHome,
            testTag = "popup_remove",
          )
        }

        if (!isSystemApp && onUninstall != null) {
          PixelPopupMenuRow(
            icon = Icons.Rounded.DeleteOutline,
            label = "Uninstall",
            labelColor = MaterialTheme.colorScheme.error,
            iconTint = MaterialTheme.colorScheme.error,
            onClick = onUninstall,
            testTag = "popup_uninstall",
          )
        }
      }
    }

    // Secondary Shortcuts Group Card — strictly omitted if app publishes no shortcuts
    if (visibleShortcuts.isNotEmpty()) {
      Spacer(Modifier.height(6.dp))
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = cardColor,
        tonalElevation = 8.dp,
        shadowElevation = 10.dp,
        modifier = Modifier.fillMaxWidth().testTag("popup_shortcuts_card"),
      ) {
        Column(modifier = Modifier.padding(vertical = 6.dp)) {
          visibleShortcuts.forEach { shortcut ->
            PixelShortcutPopupRow(
              shortcut = shortcut,
              popupWindowOffset = popupWindowOffset,
              onTap = { onLaunchShortcut(shortcut) },
              onDragStart = onDragShortcutStart,
              onDragMove = onDragShortcutMove,
              onDragEnd = onDragShortcutEnd,
              onDragCancel = onDragShortcutCancel,
            )
          }
        }
      }
    }

    if (showBottomCaret) {
      Box(
        modifier = Modifier.fillMaxWidth().padding(start = 28.dp),
        contentAlignment = Alignment.TopStart,
      ) {
        Canvas(modifier = Modifier.size(width = 16.dp, height = 8.dp)) {
          val path =
            Path().apply {
              moveTo(0f, 0f)
              lineTo(size.width, 0f)
              lineTo(size.width * 0.5f, size.height)
              close()
            }
          drawPath(path = path, color = cardColor)
        }
      }
    }
  }
}

@Composable
private fun PixelShortcutPopupRow(
  shortcut: AppShortcutAction,
  popupWindowOffset: Offset,
  onTap: () -> Unit,
  onDragStart: ((AppShortcutAction, Offset) -> Unit)?,
  onDragMove: ((Offset) -> Unit)?,
  onDragEnd: (() -> Unit)?,
  onDragCancel: (() -> Unit)?,
) {
  val haptic = LocalHapticFeedback.current
  val rowBounds = remember { mutableStateOf(Rect.Zero) }
  val canDrag = onDragStart != null && onDragMove != null && onDragEnd != null

  Row(
    modifier =
      Modifier.fillMaxWidth()
        .onGloballyPositioned { coords -> rowBounds.value = coords.boundsInRoot() }
        .then(
          if (canDrag) {
            Modifier.pointerInput(shortcut.id, popupWindowOffset) {
              val dragSlop = 10.dp.toPx()
              awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val longPress = awaitLongPressOrCancellation(down.id)
                if (longPress == null) {
                  val cur = currentEvent.changes.firstOrNull { it.id == down.id }
                  val moved =
                    cur?.let { hypot(it.position.x - down.position.x, it.position.y - down.position.y) }
                      ?: 0f
                  if (moved < viewConfiguration.touchSlop) {
                    onTap()
                  }
                  return@awaitEachGesture
                }
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                var dragging = false
                var movedDist = 0f
                val finished =
                  drag(longPress.id) { change ->
                    val delta = change.positionChange()
                    movedDist += hypot(delta.x, delta.y)
                    val rootPos =
                      popupWindowOffset + rowBounds.value.topLeft + change.position
                    if (!dragging && movedDist > dragSlop) {
                      dragging = true
                      onDragStart?.invoke(shortcut, rootPos)
                    }
                    if (dragging) {
                      change.consume()
                      onDragMove?.invoke(rootPos)
                    }
                  }
                if (dragging) {
                  if (finished) onDragEnd?.invoke() else onDragCancel?.invoke()
                }
              }
            }
          } else {
            Modifier.clickable(onClick = onTap)
          }
        )
        .padding(horizontal = 14.dp, vertical = 10.dp)
        .testTag("popup_shortcut_${shortcut.id}"),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier =
        Modifier.size(30.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.primaryContainer),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Rounded.Bolt,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.size(17.dp),
      )
    }
    Spacer(Modifier.width(12.dp))
    Text(
      text = shortcut.shortLabel,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.Medium,
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun PixelPopupMenuRow(
  icon: ImageVector,
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  accentTint: Color? = null,
  iconTint: Color = accentTint ?: MaterialTheme.colorScheme.onSurfaceVariant,
  labelColor: Color = MaterialTheme.colorScheme.onSurface,
  testTag: String? = null,
) {
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .clickable(onClick = onClick)
        .padding(horizontal = 14.dp, vertical = 10.dp)
        .let { if (testTag != null) it.testTag(testTag) else it },
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Start,
  ) {
    Box(
      modifier =
        Modifier.size(28.dp)
          .clip(CircleShape)
          .background(
            (accentTint ?: iconTint).copy(alpha = 0.14f)
          ),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = iconTint,
        modifier = Modifier.size(17.dp),
      )
    }
    Spacer(Modifier.width(12.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.Medium,
      color = labelColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
