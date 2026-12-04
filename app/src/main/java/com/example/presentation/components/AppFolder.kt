package com.example.presentation.components

import android.graphics.Bitmap
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.model.HomeItem
import com.example.domain.model.IconShapeOption
import com.example.util.createThemedGlyphTintFilter
import com.example.util.monogramForLabel
import com.example.util.toComposeShape
import kotlin.math.ceil
import kotlin.math.hypot

@Composable
fun FolderTileVisual(
  folder: HomeItem.FolderItem,
  iconSize: Dp,
  iconShape: IconShapeOption,
  showLabel: Boolean,
  loadIcon: suspend (String) -> Bitmap?,
  modifier: Modifier = Modifier,
  loadThemedGlyph: (suspend (String) -> Bitmap?)? = null,
  useThemedIcons: Boolean = false,
  isMergeTarget: Boolean = false,
  hasNotificationDot: Boolean = false,
  labelColor: Color = MaterialTheme.colorScheme.onSurface,
) {
  val shape = iconShape.toComposeShape()
  val previewItems = folder.items.take(4)
  val (themedCircleBg, themedGlyphTint) = themedIconColors()

  val mergeScale by
    animateFloatAsState(
      targetValue = if (isMergeTarget) 1.14f else 1f,
      animationSpec =
        spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
      label = "folderMergeScale",
    )

  val labelStyle =
    MaterialTheme.typography.labelSmall.copy(
      fontSize = 12.sp,
      lineHeight = 15.sp,
      fontWeight = FontWeight.Normal,
      shadow =
        if (labelColor == Color.White) {
          Shadow(color = Color.Black.copy(alpha = 0.62f), offset = Offset(0f, 1.5f), blurRadius = 4f)
        } else {
          null
        },
    )

  Column(
    modifier = modifier.padding(horizontal = 2.dp, vertical = 2.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Box(
      modifier =
        Modifier.size(iconSize)
          .graphicsLayer {
            scaleX = mergeScale
            scaleY = mergeScale
          },
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        modifier = Modifier.fillMaxSize(),
        shape = shape,
        color =
          if (useThemedIcons) themedCircleBg.copy(alpha = 0.85f)
          else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.88f),
        border =
          if (isMergeTarget) {
            androidx.compose.foundation.BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary)
          } else null,
        tonalElevation = 4.dp,
      ) {
        Column(
          modifier = Modifier.fillMaxSize().padding(7.dp),
          verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
          for (rowIdx in 0..1) {
            Row(
              modifier = Modifier.weight(1f).fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              for (colIdx in 0..1) {
                val item = previewItems.getOrNull(rowIdx * 2 + colIdx)
                if (item != null) {
                  val glyph =
                    rememberThemedGlyphBitmap(
                      componentKey = item.componentKey,
                      enabled = useThemedIcons,
                      loadThemedGlyph = loadThemedGlyph,
                    )
                  val useNativeMonochrome = useThemedIcons && glyph != null
                  val bmp =
                    if (!useNativeMonochrome) {
                      rememberLoadedAppIcon(componentKey = item.componentKey, loadIcon = loadIcon)
                    } else {
                      null
                    }
                  Box(
                    modifier =
                      Modifier.weight(1f)
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(
                          if (useNativeMonochrome) themedCircleBg
                          else MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                    contentAlignment = Alignment.Center,
                  ) {
                    when {
                      useNativeMonochrome -> {
                        Image(
                          bitmap = glyph!!.asImageBitmap(),
                          contentDescription = null,
                          contentScale = ContentScale.Fit,
                          colorFilter = createThemedGlyphTintFilter(themedGlyphTint),
                          modifier = Modifier.fillMaxSize().padding(3.dp),
                        )
                      }
                      bmp != null -> {
                        Image(
                          bitmap = bmp.asImageBitmap(),
                          contentDescription = null,
                          contentScale = ContentScale.Crop,
                          modifier = Modifier.fillMaxSize(),
                        )
                      }
                      else -> {
                        Text(
                          text = monogramForLabel(item.label),
                          style = MaterialTheme.typography.labelSmall,
                          fontSize = 9.sp,
                          color = MaterialTheme.colorScheme.primary,
                        )
                      }
                    }
                  }
                } else {
                  Box(modifier = Modifier.weight(1f).fillMaxSize())
                }
              }
            }
          }
        }
      }

      if (hasNotificationDot) {
        Box(
          modifier =
            Modifier.align(Alignment.TopEnd)
              .size(10.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primary)
              .border(1.5.dp, MaterialTheme.colorScheme.surface.copy(alpha = 0.85f), CircleShape)
              .testTag("folder_notification_dot_${folder.id}")
        )
      }
    }

    if (showLabel) {
      Spacer(modifier = Modifier.height(5.dp))
      Text(
        text = folder.title,
        style = labelStyle,
        color = labelColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
      )
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderTile(
  folder: HomeItem.FolderItem,
  iconSize: Dp,
  iconShape: IconShapeOption,
  showLabel: Boolean,
  loadIcon: suspend (String) -> Bitmap?,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
  modifier: Modifier = Modifier,
  loadThemedGlyph: (suspend (String) -> Bitmap?)? = null,
  useThemedIcons: Boolean = false,
  hasNotificationDot: Boolean = false,
  labelColor: Color = MaterialTheme.colorScheme.onSurface,
) {
  FolderTileVisual(
    folder = folder,
    iconSize = iconSize,
    iconShape = iconShape,
    showLabel = showLabel,
    loadIcon = loadIcon,
    loadThemedGlyph = loadThemedGlyph,
    useThemedIcons = useThemedIcons,
    hasNotificationDot = hasNotificationDot,
    labelColor = labelColor,
    modifier =
      modifier
        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
        .clip(MaterialTheme.shapes.small)
        .combinedClickable(onClick = onClick, onLongClick = onLongClick)
        .testTag("folder_tile_${folder.id}"),
  )
}

@Composable
fun DraggableFolderTile(
  folder: HomeItem.FolderItem,
  iconSize: Dp,
  iconShape: IconShapeOption,
  showLabel: Boolean,
  loadIcon: suspend (String) -> Bitmap?,
  onTap: () -> Unit,
  onLongPressPopup: (anchorRootOffset: Offset) -> Unit,
  onDragStart: (rootPosition: Offset) -> Unit,
  onDragMove: (rootPosition: Offset) -> Unit,
  onDragEnd: () -> Unit,
  onDragCancel: () -> Unit,
  modifier: Modifier = Modifier,
  loadThemedGlyph: (suspend (String) -> Bitmap?)? = null,
  useThemedIcons: Boolean = false,
  isMergeTarget: Boolean = false,
  hasNotificationDot: Boolean = false,
  labelColor: Color = Color.White,
) {
  val haptic = LocalHapticFeedback.current
  val boundsState = remember { mutableStateOf(Rect.Zero) }

  FolderTileVisual(
    folder = folder,
    iconSize = iconSize,
    iconShape = iconShape,
    showLabel = showLabel,
    loadIcon = loadIcon,
    loadThemedGlyph = loadThemedGlyph,
    useThemedIcons = useThemedIcons,
    isMergeTarget = isMergeTarget,
    hasNotificationDot = hasNotificationDot,
    labelColor = labelColor,
    modifier =
      modifier
        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
        .onGloballyPositioned { coords -> boundsState.value = coords.boundsInRoot() }
        .pointerInput(folder.id, onTap, onLongPressPopup, onDragStart, onDragMove, onDragEnd) {
          val dragSlop = 10.dp.toPx()
          awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val longPress = awaitLongPressOrCancellation(down.id)
            if (longPress == null) {
              val current = currentEvent.changes.firstOrNull { it.id == down.id }
              val moved =
                current?.let { hypot(it.position.x - down.position.x, it.position.y - down.position.y) }
                  ?: 0f
              if (moved < viewConfiguration.touchSlop) {
                onTap()
              }
              return@awaitEachGesture
            }
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            val rect = boundsState.value
            onLongPressPopup(Offset(rect.center.x, rect.top + rect.height * 0.28f))

            var dragging = false
            var movedDistance = 0f
            val finishedCleanly =
              drag(longPress.id) { change ->
                val delta = change.positionChange()
                movedDistance += hypot(delta.x, delta.y)
                val rootPos = rect.topLeft + change.position
                if (!dragging && movedDistance > dragSlop) {
                  dragging = true
                  onDragStart(rootPos)
                }
                if (dragging) {
                  change.consume()
                  onDragMove(rootPos)
                }
              }
            if (dragging) {
              if (finishedCleanly) onDragEnd() else onDragCancel()
            }
          }
        }
        .testTag("folder_tile_${folder.id}"),
  )
}

@Composable
fun FolderContentsDialog(
  folder: HomeItem.FolderItem,
  iconShape: IconShapeOption,
  useThemedIcons: Boolean,
  loadIcon: suspend (String) -> Bitmap?,
  loadThemedGlyph: (suspend (String) -> Bitmap?)? = null,
  activeNotificationPackages: Set<String> = emptySet(),
  onDismiss: () -> Unit,
  onLaunchApp: (HomeItem.AppShortcutItem) -> Unit,
  onRenameFolder: (String) -> Unit,
  onRemoveAppFromFolder: (HomeItem.AppShortcutItem) -> Unit,
) {
  var editingTitle by remember(folder.id) { mutableStateOf(false) }
  var titleDraft by remember(folder.id, folder.title) { mutableStateOf(folder.title) }
  var appeared by remember(folder.id) { mutableStateOf(false) }
  val titleFocusRequester = remember { FocusRequester() }
  LaunchedEffect(folder.id) { appeared = true }
  LaunchedEffect(editingTitle) {
    if (editingTitle) {
      runCatching { titleFocusRequester.requestFocus() }
    }
  }

  val scale by
    animateFloatAsState(
      targetValue = if (appeared) 1f else 0.88f,
      animationSpec =
        spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
      label = "folderCardScale",
    )

  val itemsPerPage = 12 // 4 columns × 3 rows per page (matches Reference Image 1)
  val pageCount = ceil(folder.items.size.coerceAtLeast(1) / itemsPerPage.toFloat()).toInt().coerceAtLeast(1)
  val pagerState = rememberPagerState(pageCount = { pageCount })
  val visibleRows =
    when {
      folder.items.size <= 4 -> 1
      folder.items.size <= 8 -> 2
      else -> 3
    }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = RoundedCornerShape(32.dp),
      color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
      tonalElevation = 8.dp,
      shadowElevation = 14.dp,
      modifier =
        Modifier.fillMaxWidth(0.88f)
          .widthIn(max = 380.dp)
          .graphicsLayer {
            scaleX = scale
            scaleY = scale
          }
          .testTag("folder_popup_${folder.id}"),
    ) {
      Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 20.dp)) {
        HorizontalPager(
          state = pagerState,
          modifier = Modifier.fillMaxWidth(),
        ) { pageIdx ->
          val start = pageIdx * itemsPerPage
          val pageItems = folder.items.drop(start).take(itemsPerPage)
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            for (r in 0 until visibleRows) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                for (c in 0 until 4) {
                  val appItem = pageItems.getOrNull(r * 4 + c)
                  if (appItem != null) {
                    AppIconTile(
                      label = appItem.label,
                      componentKey = appItem.componentKey,
                      iconSize = 50.dp,
                      iconShape = iconShape,
                      showLabel = true,
                      useThemedIcons = useThemedIcons,
                      hasNotificationDot = appItem.packageName in activeNotificationPackages,
                      loadIcon = loadIcon,
                      loadThemedGlyph = loadThemedGlyph,
                      onClick = {
                        onDismiss()
                        onLaunchApp(appItem)
                      },
                      onLongClick = { onRemoveAppFromFolder(appItem) },
                      modifier = Modifier.weight(1f),
                      testTag = "folder_child_${appItem.componentKey}",
                    )
                  } else {
                    Spacer(modifier = Modifier.weight(1f))
                  }
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Bottom footer: inline editable folder name ("Edit Name" / title) on left, page dots on right
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          if (editingTitle) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              BasicTextField(
                value = titleDraft,
                onValueChange = { titleDraft = it },
                singleLine = true,
                textStyle =
                  MaterialTheme.typography.titleMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Normal,
                  ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions =
                  KeyboardActions(
                    onDone = {
                      onRenameFolder(titleDraft)
                      editingTitle = false
                    }
                  ),
                modifier =
                  Modifier.weight(1f)
                    .focusRequester(titleFocusRequester)
                    .testTag("folder_rename_input"),
                decorationBox = { innerTextField ->
                  Box(
                    modifier =
                      Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                  ) {
                    if (titleDraft.isEmpty()) {
                      Text(
                        text = "Edit Name",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    innerTextField()
                  }
                },
              )
              IconButton(
                onClick = {
                  onRenameFolder(titleDraft)
                  editingTitle = false
                },
                modifier = Modifier.size(36.dp).testTag("folder_rename_confirm"),
              ) {
                Icon(Icons.Rounded.Check, contentDescription = "Save folder name")
              }
            }
          } else {
            val isDefaultPlaceholderTitle =
              folder.title.isBlank() || folder.title == "Folder"
            Text(
              text = if (isDefaultPlaceholderTitle) "Edit Name" else folder.title,
              style = MaterialTheme.typography.titleMedium,
              color =
                if (isDefaultPlaceholderTitle) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier =
                Modifier.weight(1f)
                  .clip(RoundedCornerShape(12.dp))
                  .clickable { editingTitle = true }
                  .padding(vertical = 6.dp)
                  .testTag("folder_rename_button"),
            )
          }

          if (pageCount > 1) {
            Row(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(start = 12.dp),
            ) {
              repeat(pageCount) { idx ->
                val active = idx == pagerState.currentPage
                Box(
                  modifier =
                    Modifier.size(width = if (active) 14.dp else 6.dp, height = 6.dp)
                      .clip(CircleShape)
                      .background(
                        if (active) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                      )
                )
              }
            }
          }
        }
      }
    }
  }
}
