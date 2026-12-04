package com.example.presentation.widgets

import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.domain.model.HomeItem
import com.example.system.widgets.LauncherWidgetHost
import com.example.system.widgets.LauncherWidgetHostView

@Composable
fun HostedWidgetCard(
  widgetItem: HomeItem.WidgetHomeItem,
  widgetHost: LauncherWidgetHost,
  gridColumns: Int,
  gridRows: Int,
  isInlineResizing: Boolean,
  onLongPressWidget: (HomeItem.WidgetHomeItem) -> Unit,
  onResizeSpan: (colSpan: Int, rowSpan: Int) -> Unit,
  onDoneResizing: () -> Unit,
  onDragWidgetStart: (HomeItem.WidgetHomeItem, Offset) -> Unit,
  onDragMove: (Offset) -> Unit,
  onDragEnd: () -> Unit,
  onDragCancel: () -> Unit,
  onRemoveWidget: (HomeItem.WidgetHomeItem) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val moveHandleBounds = remember { mutableStateOf(Rect.Zero) }
  val hostView: AppWidgetHostView? =
    remember(widgetItem.appWidgetId, widgetItem.providerComponent) {
      widgetHost.createHostView(context, widgetItem.appWidgetId)
    }

  DisposableEffect(hostView, widgetItem) {
    (hostView as? LauncherWidgetHostView)?.setOnWidgetLongPressListener {
      onLongPressWidget(widgetItem)
    }
    onDispose {
      (hostView as? LauncherWidgetHostView)?.setOnWidgetLongPressListener(null)
    }
  }

  BoxWithConstraints(
    modifier =
      modifier
        .clip(RoundedCornerShape(22.dp))
        .then(
          if (isInlineResizing) {
            Modifier.border(
              width = 2.dp,
              color = MaterialTheme.colorScheme.primary,
              shape = RoundedCornerShape(22.dp),
            )
          } else {
            Modifier
          }
        )
        .testTag("hosted_widget_${widgetItem.appWidgetId}")
  ) {
    val widthDp = maxWidth.value.toInt().coerceAtLeast(40)
    val heightDp = maxHeight.value.toInt().coerceAtLeast(40)

    if (hostView != null) {
      AndroidView(
        factory = {
          (hostView.parent as? ViewGroup)?.removeView(hostView)
          hostView
        },
        update = { view ->
          runCatching {
            val options =
              Bundle().apply {
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, widthDp)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, widthDp)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, heightDp)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, heightDp)
              }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
              view.updateAppWidgetSize(
                options,
                listOf(SizeF(widthDp.toFloat(), heightDp.toFloat())),
              )
            } else {
              @Suppress("DEPRECATION")
              view.updateAppWidgetSize(options, widthDp, heightDp, widthDp, heightDp)
            }
          }
        },
        onRelease = { view -> (view.parent as? ViewGroup)?.removeView(view) },
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.92f),
        shape = RoundedCornerShape(22.dp),
      ) {
        Column(
          modifier = Modifier.fillMaxSize().padding(12.dp),
          verticalArrangement = Arrangement.Center,
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Icon(
            imageVector = Icons.Rounded.Widgets,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onErrorContainer,
          )
          Text(
            text = "Widget unavailable: ${widgetItem.label}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onErrorContainer,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          TextButton(onClick = { onRemoveWidget(widgetItem) }) { Text("Remove") }
        }
      }
    }

    // Only shown on confirmed tap-and-hold of the widget (never single tap)
    if (isInlineResizing) {
      Row(
        modifier =
          Modifier.align(Alignment.TopEnd)
            .padding(6.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.95f))
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.secondaryContainer,
          modifier =
            Modifier.size(32.dp)
              .onGloballyPositioned { moveHandleBounds.value = it.boundsInRoot() }
              .pointerInput(widgetItem.id) {
                var started = false
                detectDragGestures(
                  onDragStart = { offset ->
                    started = true
                    onDragWidgetStart(widgetItem, moveHandleBounds.value.topLeft + offset)
                  },
                  onDrag = { change, _ ->
                    change.consume()
                    if (started) {
                      onDragMove(moveHandleBounds.value.topLeft + change.position)
                    }
                  },
                  onDragEnd = {
                    if (started) onDragEnd()
                    started = false
                  },
                  onDragCancel = {
                    if (started) onDragCancel()
                    started = false
                  },
                )
              }
              .testTag("widget_move_${widgetItem.appWidgetId}"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              Icons.Rounded.OpenWith,
              contentDescription = "Drag to move widget",
              tint = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.size(16.dp),
            )
          }
        }
        FilledTonalIconButton(
          onClick = { onRemoveWidget(widgetItem) },
          modifier = Modifier.size(32.dp).testTag("widget_remove_${widgetItem.appWidgetId}"),
        ) {
          Icon(
            Icons.Rounded.Close,
            contentDescription = "Remove widget",
            modifier = Modifier.size(16.dp),
          )
        }
        FilledTonalIconButton(
          onClick = onDoneResizing,
          modifier = Modifier.size(32.dp).testTag("widget_resize_done_${widgetItem.appWidgetId}"),
        ) {
          Icon(
            Icons.Rounded.Check,
            contentDescription = "Done resizing",
            modifier = Modifier.size(16.dp),
          )
        }
      }

      Surface(
        modifier =
          Modifier.align(Alignment.CenterEnd)
            .padding(end = 4.dp)
            .testTag("widget_resize_width_${widgetItem.appWidgetId}"),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f),
        tonalElevation = 4.dp,
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.padding(2.dp),
        ) {
          Box(
            modifier =
              Modifier.size(28.dp)
                .clip(CircleShape)
                .clickable(enabled = widgetItem.colSpan < gridColumns) {
                  onResizeSpan(
                    (widgetItem.colSpan + 1).coerceAtMost(gridColumns),
                    widgetItem.rowSpan,
                  )
                },
            contentAlignment = Alignment.Center,
          ) {
            Icon(Icons.Rounded.Add, contentDescription = "Widen widget", modifier = Modifier.size(16.dp))
          }
          Text(
            text = "${widgetItem.colSpan}W",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
          Box(
            modifier =
              Modifier.size(28.dp)
                .clip(CircleShape)
                .clickable(enabled = widgetItem.colSpan > 1) {
                  onResizeSpan((widgetItem.colSpan - 1).coerceAtLeast(1), widgetItem.rowSpan)
                },
            contentAlignment = Alignment.Center,
          ) {
            Icon(Icons.Rounded.Remove, contentDescription = "Narrow widget", modifier = Modifier.size(16.dp))
          }
        }
      }

      Surface(
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .padding(bottom = 4.dp)
            .testTag("widget_resize_height_${widgetItem.appWidgetId}"),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f),
        tonalElevation = 4.dp,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        ) {
          Box(
            modifier =
              Modifier.size(28.dp)
                .clip(CircleShape)
                .clickable(enabled = widgetItem.rowSpan > 1) {
                  onResizeSpan(widgetItem.colSpan, (widgetItem.rowSpan - 1).coerceAtLeast(1))
                },
            contentAlignment = Alignment.Center,
          ) {
            Icon(Icons.Rounded.Remove, contentDescription = "Shorter widget", modifier = Modifier.size(16.dp))
          }
          Text(
            text = "${widgetItem.rowSpan}H",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 4.dp),
          )
          Box(
            modifier =
              Modifier.size(28.dp)
                .clip(CircleShape)
                .clickable(enabled = widgetItem.rowSpan < gridRows) {
                  onResizeSpan(
                    widgetItem.colSpan,
                    (widgetItem.rowSpan + 1).coerceAtMost(gridRows),
                  )
                },
            contentAlignment = Alignment.Center,
          ) {
            Icon(Icons.Rounded.Add, contentDescription = "Taller widget", modifier = Modifier.size(16.dp))
          }
        }
      }
    }
  }
}
