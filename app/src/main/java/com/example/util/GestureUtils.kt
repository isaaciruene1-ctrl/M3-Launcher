package com.example.util

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.unit.dp
import kotlin.math.abs

fun Modifier.homeVerticalGestures(
  onSwipeUp: () -> Unit,
  onSwipeDown: () -> Unit,
): Modifier = pointerInput(onSwipeUp, onSwipeDown) {
  val thresholdPx = 56.dp.toPx()
  var accumulatedDrag = 0f
  var triggered = false
  detectVerticalDragGestures(
    onDragStart = {
      accumulatedDrag = 0f
      triggered = false
    },
    onVerticalDrag = { _, dragAmount ->
      accumulatedDrag += dragAmount
      if (!triggered && accumulatedDrag < -thresholdPx) {
        triggered = true
        onSwipeUp()
      } else if (!triggered && accumulatedDrag > thresholdPx) {
        triggered = true
        onSwipeDown()
      }
    },
  )
}

/**
 * Supports natural Android gesture back from either the left or right screen edge as well as
 * fluid horizontal swipe-to-dismiss.
 */
fun Modifier.swipeBackFromSides(
  edgeOnly: Boolean = false,
  onBack: () -> Unit,
): Modifier = pointerInput(edgeOnly, onBack) {
  val edgeWidthPx = 44.dp.toPx()
  val triggerDistancePx = 76.dp.toPx()
  awaitEachGesture {
    val down = awaitFirstDown(requireUnconsumed = false)
    val startX = down.position.x
    val fromLeftEdge = startX <= edgeWidthPx
    val fromRightEdge = startX >= size.width - edgeWidthPx
    if (edgeOnly && !fromLeftEdge && !fromRightEdge) return@awaitEachGesture

    var totalDx = 0f
    var totalDy = 0f
    var triggered = false
    while (!triggered) {
      val event = awaitPointerEvent()
      val change = event.changes.firstOrNull { it.id == down.id } ?: break
      if (!change.pressed) break
      val delta = change.positionChange()
      totalDx += delta.x
      totalDy += delta.y

      val horizontalDominant = abs(totalDx) > abs(totalDy) * 1.15f
      if (!horizontalDominant) continue

      val validDirection =
        when {
          fromLeftEdge -> totalDx > triggerDistancePx
          fromRightEdge -> totalDx < -triggerDistancePx
          else -> totalDx > triggerDistancePx || totalDx < -triggerDistancePx
        }
      if (validDirection) {
        triggered = true
        change.consume()
        onBack()
      }
    }
  }
}

fun Modifier.swipeRightToDismiss(
  onDismiss: () -> Unit,
): Modifier = pointerInput(onDismiss) {
  val thresholdPx = 76.dp.toPx()
  var totalX = 0f
  var triggered = false
  detectHorizontalDragGestures(
    onDragStart = {
      totalX = 0f
      triggered = false
    },
    onHorizontalDrag = { _, dragAmount ->
      totalX += dragAmount
      if (!triggered && abs(totalX) > thresholdPx) {
        triggered = true
        onDismiss()
      }
    },
  )
}

fun Modifier.swipeUpToGoHome(
  onGoHome: () -> Unit,
): Modifier = pointerInput(onGoHome) {
  val thresholdPx = 42.dp.toPx()
  var totalDy = 0f
  var triggered = false
  detectVerticalDragGestures(
    onDragStart = {
      totalDy = 0f
      triggered = false
    },
    onVerticalDrag = { _, dragAmount ->
      totalDy += dragAmount
      if (!triggered && totalDy < -thresholdPx) {
        triggered = true
        onGoHome()
      }
    },
  )
}
