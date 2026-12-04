package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.appUsageDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "m3_launcher_app_usage")

data class AppUsageStat(
  val launchCount: Int,
  val lastLaunchedMs: Long,
) {
  fun score(nowMs: Long): Double {
    val ageHours = ((nowMs - lastLaunchedMs).coerceAtLeast(0L) / 3_600_000.0)
    val recencyBoost = 4.0 / (1.0 + ageHours * 0.25)
    return launchCount.toDouble() + recencyBoost
  }
}

class AppUsageStore(private val context: Context) {

  private val usageKey = stringPreferencesKey("usage_stats_json")

  val usageFlow: Flow<Map<String, AppUsageStat>> =
    context.appUsageDataStore.data
      .catch { exception ->
        if (exception is IOException) emit(emptyPreferences()) else throw exception
      }
      .map { prefs -> decodeUsage(prefs[usageKey]) }

  suspend fun recordLaunch(componentKey: String) {
    val now = System.currentTimeMillis()
    context.appUsageDataStore.edit { prefs ->
      val current = decodeUsage(prefs[usageKey]).toMutableMap()
      val prev = current[componentKey]
      current[componentKey] =
        AppUsageStat(
          launchCount = (prev?.launchCount ?: 0) + 1,
          lastLaunchedMs = now,
        )
      prefs[usageKey] = encodeUsage(current)
    }
  }

  private fun decodeUsage(raw: String?): Map<String, AppUsageStat> {
    if (raw.isNullOrBlank()) return emptyMap()
    return runCatching {
        val obj = JSONObject(raw)
        val result = HashMap<String, AppUsageStat>(obj.length())
        val keys = obj.keys()
        while (keys.hasNext()) {
          val k = keys.next()
          val entry = obj.optJSONObject(k) ?: continue
          result[k] =
            AppUsageStat(
              launchCount = entry.optInt("count", 1),
              lastLaunchedMs = entry.optLong("lastMs", 0L),
            )
        }
        result
      }
      .getOrDefault(emptyMap())
  }

  private fun encodeUsage(map: Map<String, AppUsageStat>): String {
    val root = JSONObject()
    map.entries
      .sortedByDescending { it.value.lastLaunchedMs }
      .take(120)
      .forEach { (k, v) ->
        root.put(
          k,
          JSONObject().apply {
            put("count", v.launchCount)
            put("lastMs", v.lastLaunchedMs)
          },
        )
      }
    return root.toString()
  }
}
