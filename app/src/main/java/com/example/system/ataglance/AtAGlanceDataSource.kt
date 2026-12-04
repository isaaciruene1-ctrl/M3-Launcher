package com.example.system.ataglance

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.provider.AlarmClock
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class AtAGlanceEventType {
  NONE,
  CALENDAR,
  ALARM,
  BATTERY,
}

data class AtAGlanceInfo(
  val dateText: String = "",
  val subtitleText: String? = null,
  val eventType: AtAGlanceEventType = AtAGlanceEventType.NONE,
  val hasCalendarPermission: Boolean = false,
)

class AtAGlanceDataSource(private val context: Context) {

  fun hasCalendarPermission(): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
      PackageManager.PERMISSION_GRANTED

  suspend fun loadSnapshot(): AtAGlanceInfo =
    withContext(Dispatchers.IO) {
      val nowMs = System.currentTimeMillis()
      val dateText = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(nowMs))
      val calPerm = hasCalendarPermission()

      if (calPerm) {
        queryNextCalendarEvent(nowMs)?.let { eventLabel ->
          return@withContext AtAGlanceInfo(
            dateText = dateText,
            subtitleText = eventLabel,
            eventType = AtAGlanceEventType.CALENDAR,
            hasCalendarPermission = true,
          )
        }
      }

      readNextAlarmSummary(nowMs)?.let { alarmLabel ->
        return@withContext AtAGlanceInfo(
          dateText = dateText,
          subtitleText = alarmLabel,
          eventType = AtAGlanceEventType.ALARM,
          hasCalendarPermission = calPerm,
        )
      }

      readBatterySummary()?.let { batteryLabel ->
        return@withContext AtAGlanceInfo(
          dateText = dateText,
          subtitleText = batteryLabel,
          eventType = AtAGlanceEventType.BATTERY,
          hasCalendarPermission = calPerm,
        )
      }

      AtAGlanceInfo(
        dateText = dateText,
        subtitleText = null,
        eventType = AtAGlanceEventType.NONE,
        hasCalendarPermission = calPerm,
      )
    }

  private fun queryNextCalendarEvent(nowMs: Long): String? =
    runCatching {
        val windowStart = nowMs - 10 * 60_000L
        val windowEnd = nowMs + 12 * 3_600_000L
        val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        android.content.ContentUris.appendId(builder, windowStart)
        android.content.ContentUris.appendId(builder, windowEnd)

        val projection =
          arrayOf(
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.ALL_DAY,
          )
        context.contentResolver
          .query(
            builder.build(),
            projection,
            "${CalendarContract.Instances.ALL_DAY} = 0",
            null,
            "${CalendarContract.Instances.BEGIN} ASC",
          )
          ?.use { cursor ->
            if (cursor.moveToFirst()) {
              val title = cursor.getString(0)?.trim().orEmpty()
              val beginMs = cursor.getLong(1)
              if (title.isNotEmpty()) {
                val timeStr = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(beginMs))
                "$title • $timeStr"
              } else {
                null
              }
            } else {
              null
            }
          }
      }
      .getOrNull()

  private fun readNextAlarmSummary(nowMs: Long): String? =
    runCatching {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return null
        val next = alarmManager.nextAlarmClock ?: return null
        val triggerMs = next.triggerTime
        if (triggerMs <= nowMs || triggerMs > nowMs + 24 * 3_600_000L) return null
        val timeStr = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(triggerMs))
        "Alarm • $timeStr"
      }
      .getOrNull()

  private fun readBatterySummary(): String? =
    runCatching {
        val statusIntent =
          context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return null
        val level = statusIntent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = statusIntent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val pct =
          if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100)
          else return null
        val status = statusIntent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val isCharging =
          status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        when {
          isCharging -> if (pct >= 100) "Charged • 100%" else "Charging • $pct%"
          pct <= 15 -> "$pct% • Low battery"
          else -> null
        }
      }
      .getOrNull()

  fun createActionIntent(eventType: AtAGlanceEventType): Intent =
    when (eventType) {
      AtAGlanceEventType.ALARM -> Intent(AlarmClock.ACTION_SHOW_ALARMS)
      AtAGlanceEventType.BATTERY -> Intent(Intent.ACTION_POWER_USAGE_SUMMARY)
      AtAGlanceEventType.CALENDAR,
      AtAGlanceEventType.NONE -> {
        val uri =
          CalendarContract.CONTENT_URI.buildUpon()
            .appendPath("time")
            .appendPath(System.currentTimeMillis().toString())
            .build()
        Intent(Intent.ACTION_VIEW, uri)
      }
    }
}
