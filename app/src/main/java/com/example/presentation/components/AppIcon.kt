package com.example.presentation.components

import android.graphics.Bitmap
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.IconShapeOption
import com.example.util.createThemedGlyphTintFilter
import com.example.util.monogramForLabel
import com.example.util.toComposeShape
import kotlin.math.hypot

@Composable
fun rememberLoadedAppIcon(
  componentKey: String,
  loadIcon: suspend (String) -> Bitmap?,
): Bitmap? {
  val iconState by
    produceState<Bitmap?>(initialValue = null, key1 = componentKey) {
      value = loadIcon(componentKey)
    }
  return iconState
}

@Composable
fun rememberThemedGlyphBitmap(
  componentKey: String,
  enabled: Boolean,
  loadThemedGlyph: (suspend (String) -> Bitmap?)? = null,
): Bitmap? {
  val glyphState by
    produceState<Bitmap?>(initialValue = null, key1 = componentKey, key2 = enabled) {
      value = if (enabled) loadThemedGlyph?.invoke(componentKey) else null
    }
  return glyphState
}

@Composable
fun themedIconColors(): Pair<Color, Color> {
  val scheme = MaterialTheme.colorScheme
  // Light: soft pastel primaryContainer + deep onPrimaryContainer glyph.
  // Dark: muted deep tonal primaryContainer + soft pastel onPrimaryContainer glyph (Ref Image 3).
  return scheme.primaryContainer to scheme.onPrimaryContainer
}

@Composable
fun AppIconVisual(
  label: String,
  componentKey: String,
  iconSize: Dp,
  iconShape: IconShapeOption,
  showLabel: Boolean,
  loadIcon: suspend (String) -> Bitmap?,
  loadThemedGlyph: (suspend (String) -> Bitmap?)? = null,
  useThemedIcons: Boolean = false,
  isMergeTarget: Boolean = false,
  hasNotificationDot: Boolean = false,
  isPinnedShortcut: Boolean = false,
  labelColor: Color = MaterialTheme.colorScheme.onSurface,
  modifier: Modifier = Modifier,
) {
  val themedGlyph =
    rememberThemedGlyphBitmap(
      componentKey = componentKey,
      enabled = useThemedIcons,
      loadThemedGlyph = loadThemedGlyph,
    )
  // Keep original full-color bitmap whenever themed icons are off OR app has no native monochrome layer
  val needsFullColorBitmap = !useThemedIcons || themedGlyph == null
  val bitmap =
    if (needsFullColorBitmap) {
      rememberLoadedAppIcon(componentKey = componentKey, loadIcon = loadIcon)
    } else {
      null
    }

  val shape = iconShape.toComposeShape()
  val (themedCircleBg, themedGlyphTint) = themedIconColors()
  val useNativeMonochrome = useThemedIcons && themedGlyph != null

  val containerBg =
    if (useNativeMonochrome) themedCircleBg
    else MaterialTheme.colorScheme.surfaceContainerHigh

  val mergeScale by
    animateFloatAsState(
      targetValue = if (isMergeTarget) 1.14f else 1f,
      animationSpec =
        spring(
          dampingRatio = Spring.DampingRatioLowBouncy,
          stiffness = Spring.StiffnessMedium,
        ),
      label = "iconMergeScale",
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
      Box(
        modifier =
          Modifier.fillMaxSize()
            .then(
              if (isMergeTarget) {
                Modifier.border(
                  width = 2.5.dp,
                  color = MaterialTheme.colorScheme.primary,
                  shape = shape,
                )
              } else {
                Modifier
              }
            )
            .clip(shape)
            .background(containerBg),
        contentAlignment = Alignment.Center,
      ) {
        when {
          useNativeMonochrome -> {
            Image(
              bitmap = themedGlyph!!.asImageBitmap(),
              contentDescription = null,
              contentScale = ContentScale.Fit,
              colorFilter = createThemedGlyphTintFilter(themedGlyphTint),
              modifier = Modifier.fillMaxSize().padding(iconSize * 0.21f),
            )
          }
          bitmap != null -> {
            Image(
              bitmap = bitmap.asImageBitmap(),
              contentDescription = null,
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
          }
          else -> {
            Text(
              text = monogramForLabel(label),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      if (isPinnedShortcut) {
        Box(
          modifier =
            Modifier.align(Alignment.BottomEnd)
              .size(18.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primaryContainer)
              .border(1.25.dp, MaterialTheme.colorScheme.surface, CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Bolt,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(11.dp),
          )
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
              .testTag("notification_dot_$componentKey")
        )
      }
    }

    if (showLabel) {
      Spacer(modifier = Modifier.height(5.dp))
      Text(
        text = label,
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
fun AppIconTile(
  label: String,
  componentKey: String,
  iconSize: Dp,
  iconShape: IconShapeOption,
  showLabel: Boolean,
  loadIcon: suspend (String) -> Bitmap?,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
  modifier: Modifier = Modifier,
  loadThemedGlyph: (suspend (String) -> Bitmap?)? = null,
  onLongClickWithAnchor: ((Offset) -> Unit)? = null,
  useThemedIcons: Boolean = false,
  hasNotificationDot: Boolean = false,
  labelColor: Color = MaterialTheme.colorScheme.onSurface,
  testTag: String = "app_icon_$componentKey",
) {
  val boundsState = remember { mutableStateOf(Rect.Zero) }
  AppIconVisual(
    label = label,
    componentKey = componentKey,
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
        .onGloballyPositioned { coords -> boundsState.value = coords.boundsInRoot() }
        .clip(MaterialTheme.shapes.small)
        .combinedClickable(
          onClick = onClick,
          onLongClick = {
            if (onLongClickWithAnchor != null && boundsState.value != Rect.Zero) {
              val b = boundsState.value
              onLongClickWithAnchor(Offset(b.center.x, b.top + b.height * 0.25f))
            } else {
              onLongClick()
            }
          },
        )
        .testTag(testTag)
        .semantics { contentDescription = label },
  )
}

/**
 * Interactive home/dock icon tile supporting Pixel gesture behavior:
 * - Short tap launches [onTap]
 * - Long-press pops up an anchored menu at [onLongPressPopup]
 * - Moving the finger after long-press immediately enters drag mode ([onDragStart] / [onDragMove] / [onDragEnd])
 */
@Composable
fun DraggableHomeIconTile(
  label: String,
  componentKey: String,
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
  isPinnedShortcut: Boolean = false,
  labelColor: Color = Color.White,
  testTag: String = "app_icon_$componentKey",
) {
  val haptic = LocalHapticFeedback.current
  val boundsState = remember { mutableStateOf(Rect.Zero) }

  AppIconVisual(
    label = label,
    componentKey = componentKey,
    iconSize = iconSize,
    iconShape = iconShape,
    showLabel = showLabel,
    loadIcon = loadIcon,
    loadThemedGlyph = loadThemedGlyph,
    useThemedIcons = useThemedIcons,
    isMergeTarget = isMergeTarget,
    hasNotificationDot = hasNotificationDot,
    isPinnedShortcut = isPinnedShortcut,
    labelColor = labelColor,
    modifier =
      modifier
        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
        .onGloballyPositioned { coords -> boundsState.value = coords.boundsInRoot() }
        .pointerInput(componentKey, onTap, onLongPressPopup, onDragStart, onDragMove, onDragEnd) {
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
            val anchorCenter = Offset(rect.center.x, rect.top + rect.height * 0.28f)
            onLongPressPopup(anchorCenter)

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
        .testTag(testTag)
        .semantics { contentDescription = label },
  )
}
