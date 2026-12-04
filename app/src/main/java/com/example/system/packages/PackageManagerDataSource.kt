package com.example.system.packages

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.LruCache
import com.example.domain.model.AppCategory
import com.example.domain.model.AppInfo
import com.example.system.launcher.ShortcutManager
import com.example.util.extractThemedGlyphBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PackageManagerDataSource(
  private val context: Context,
  private val shortcutManager: ShortcutManager,
) {

  private val iconCache =
    object : LruCache<String, Bitmap>(160) {
      override fun sizeOf(key: String, value: Bitmap): Int = 1
    }

  private val themedGlyphCache =
    object : LruCache<String, Bitmap>(160) {
      override fun sizeOf(key: String, value: Bitmap): Int = 1
    }

  private val noMonochromeKeys = java.util.Collections.synchronizedSet(HashSet<String>())

  suspend fun queryInstalledApps(): List<AppInfo> =
    withContext(Dispatchers.IO) {
      val pm = context.packageManager
      val intent =
        Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }

      val resolvedList: List<ResolveInfo> =
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
              @Suppress("DEPRECATION") pm.queryIntentActivities(intent, 0)
            }
          }
          .getOrDefault(emptyList())

      val seenKeys = HashSet<String>()
      val apps = ArrayList<AppInfo>(resolvedList.size)
      for (resolveInfo in resolvedList) {
        val activityInfo = resolveInfo.activityInfo ?: continue
        val packageName = activityInfo.packageName ?: continue
        val activityName = activityInfo.name ?: continue
        if (packageName == context.packageName) continue
        val key = "$packageName/$activityName"
        if (!seenKeys.add(key)) continue

        val label =
          runCatching { resolveInfo.loadLabel(pm)?.toString() }
            .getOrNull()
            ?.trim()
            ?.takeIf { it.isNotEmpty() } ?: packageName

        val appInfo = activityInfo.applicationInfo
        val isSystem =
          appInfo != null &&
            ((appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
              (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0)
        val category = mapCategory(appInfo)
        val shortcuts = shortcutManager.queryShortcutsForPackage(packageName)

        apps.add(
          AppInfo(
            packageName = packageName,
            activityName = activityName,
            label = label,
            category = category,
            isSystemApp = isSystem,
            shortcuts = shortcuts,
          )
        )
      }

      apps.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
    }

  suspend fun loadIcon(componentKey: String): Bitmap? =
    withContext(Dispatchers.IO) {
      iconCache.get(componentKey)?.let { cached ->
        if (!cached.isRecycled) return@withContext cached
      }
      val drawable = resolveComponentDrawable(componentKey) ?: return@withContext null
      val bitmap = drawableToBoundedBitmap(drawable, maxPx = 192)
      if (bitmap != null) {
        iconCache.put(componentKey, bitmap)
      }
      bitmap
    }

  suspend fun loadThemedGlyph(componentKey: String): Bitmap? =
    withContext(Dispatchers.IO) {
      if (noMonochromeKeys.contains(componentKey)) return@withContext null
      themedGlyphCache.get(componentKey)?.let { cached ->
        if (!cached.isRecycled) return@withContext cached
      }
      val drawable = resolveComponentDrawable(componentKey) ?: return@withContext null
      val glyph = extractThemedGlyphBitmap(drawable, sizePx = 128)
      if (glyph != null) {
        themedGlyphCache.put(componentKey, glyph)
      } else {
        noMonochromeKeys.add(componentKey)
      }
      glyph
    }

  private fun resolveComponentDrawable(componentKey: String): Drawable? {
    val parts = componentKey.split("/", limit = 2)
    if (parts.size != 2) return null
    val component = ComponentName(parts[0], parts[1])
    return runCatching { context.packageManager.getActivityIcon(component) }
      .recoverCatching { context.packageManager.getApplicationIcon(parts[0]) }
      .getOrNull()
  }

  fun clearIconCacheForPackage(packageName: String) {
    iconCache.snapshot().keys.filter { it.startsWith("$packageName/") }.forEach { iconCache.remove(it) }
    themedGlyphCache.snapshot().keys
      .filter { it.startsWith("$packageName/") }
      .forEach { themedGlyphCache.remove(it) }
    synchronized(noMonochromeKeys) {
      noMonochromeKeys.removeAll { it.startsWith("$packageName/") }
    }
  }

  fun launchApp(componentKey: String): Result<Unit> {
    val parts = componentKey.split("/", limit = 2)
    if (parts.size != 2) {
      return Result.failure(IllegalArgumentException("Invalid component: $componentKey"))
    }
    val component = ComponentName(parts[0], parts[1])
    val launchIntent =
      Intent(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
        setComponent(component)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
      }
    return runCatching { context.startActivity(launchIntent) }
      .recoverCatching {
        val fallback =
          context.packageManager.getLaunchIntentForPackage(parts[0])
            ?: throw IllegalStateException("App is no longer installed")
        fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(fallback)
      }
  }

  fun openAppInfo(packageName: String): Result<Unit> =
    runCatching {
      val intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
          data = Uri.fromParts("package", packageName, null)
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      context.startActivity(intent)
    }

  fun requestUninstall(packageName: String): Result<Unit> =
    runCatching {
      val intent =
        Intent(Intent.ACTION_DELETE).apply {
          data = Uri.fromParts("package", packageName, null)
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      context.startActivity(intent)
    }

  private fun mapCategory(appInfo: ApplicationInfo?): AppCategory {
    if (appInfo == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
      return AppCategory.OTHER
    }
    return when (appInfo.category) {
      ApplicationInfo.CATEGORY_SOCIAL -> AppCategory.COMMUNICATION
      ApplicationInfo.CATEGORY_AUDIO,
      ApplicationInfo.CATEGORY_VIDEO,
      ApplicationInfo.CATEGORY_IMAGE -> AppCategory.MEDIA
      ApplicationInfo.CATEGORY_PRODUCTIVITY -> AppCategory.PRODUCTIVITY
      ApplicationInfo.CATEGORY_GAME -> AppCategory.GAMES
      ApplicationInfo.CATEGORY_NEWS,
      ApplicationInfo.CATEGORY_MAPS -> AppCategory.TOOLS
      else -> AppCategory.OTHER
    }
  }

  private fun drawableToBoundedBitmap(drawable: Drawable, maxPx: Int): Bitmap? {
    if (drawable is BitmapDrawable && drawable.bitmap != null) {
      val src = drawable.bitmap
      if (src.width <= maxPx && src.height <= maxPx) return src
      return Bitmap.createScaledBitmap(src, maxPx, maxPx, true)
    }
    val width = drawable.intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(maxPx) ?: maxPx
    val height = drawable.intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(maxPx) ?: maxPx
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bitmap
  }
}
