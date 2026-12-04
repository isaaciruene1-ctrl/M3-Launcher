package com.example.system.widgets

import android.appwidget.AppWidgetHostView
import android.content.Context
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ViewConfiguration

class LauncherWidgetHostView(context: Context) : AppWidgetHostView(context) {

  private var onLongPressListener: (() -> Unit)? = null
  private var longPressTriggered = false
  private var downX = 0f
  private var downY = 0f
  private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

  private val gestureDetector =
    GestureDetector(
      context,
      object : GestureDetector.SimpleOnGestureListener() {
        override fun onLongPress(e: MotionEvent) {
          longPressTriggered = true
          performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
          onLongPressListener?.invoke()
        }
      },
    )

  fun setOnWidgetLongPressListener(listener: (() -> Unit)?) {
    onLongPressListener = listener
  }

  override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
    when (ev.actionMasked) {
      MotionEvent.ACTION_DOWN -> {
        longPressTriggered = false
        downX = ev.x
        downY = ev.y
        parent?.requestDisallowInterceptTouchEvent(true)
      }
      MotionEvent.ACTION_MOVE -> {
        val dx = ev.x - downX
        val dy = ev.y - downY
        if (dx * dx + dy * dy > touchSlop * touchSlop) {
          // Cancel long press if user is scrolling inside the widget
          gestureDetector.onTouchEvent(
            MotionEvent.obtain(ev).apply { action = MotionEvent.ACTION_CANCEL }
          )
        }
      }
      MotionEvent.ACTION_UP,
      MotionEvent.ACTION_CANCEL -> {
        parent?.requestDisallowInterceptTouchEvent(false)
      }
    }

    gestureDetector.onTouchEvent(ev)
    if (longPressTriggered) {
      return true
    }
    return super.onInterceptTouchEvent(ev)
  }

  override fun onTouchEvent(event: MotionEvent): Boolean {
    if (longPressTriggered) {
      if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) {
        longPressTriggered = false
        parent?.requestDisallowInterceptTouchEvent(false)
      }
      return true
    }
    return super.onTouchEvent(event)
  }

  override fun getDescendantFocusability(): Int = FOCUS_BLOCK_DESCENDANTS
}
