package com.example.system.wallpaper

import android.app.WallpaperManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import android.util.LruCache
import com.example.R
import com.example.domain.model.AccentPreset
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class CuratedWallpaper(
  val id: String,
  val title: String,
  val suggestedAccent: AccentPreset,
  val unsplashUrl: String,
  val backupDrawableRes: Int?,
  val topColor: Int,
  val midColor: Int,
  val bottomColor: Int,
  val glowColor: Int,
  val extractedPalette: List<Long>,
)

data class ImportedWallpaperResult(
  val filePath: String,
  val palette: List<Long>,
)

class WallpaperManagerHelper(private val context: Context) {

  private val appContext = context.applicationContext
  private val wallpaperCacheDir = File(appContext.filesDir, "wallpapers").apply { mkdirs() }

  private val thumbMemoryCache =
    object : LruCache<String, Bitmap>(16) {
      override fun sizeOf(key: String, value: Bitmap): Int = 1
    }

  val curatedWallpapers: List<CuratedWallpaper> =
    listOf(
      CuratedWallpaper(
        id = "sage_agave",
        title = "Emerald Agave",
        suggestedAccent = AccentPreset.SAGE,
        unsplashUrl =
          "https://images.unsplash.com/photo-1509423350716-97f9360b4e09?auto=format&fit=crop&w=1080&q=85",
        backupDrawableRes = R.drawable.img_wallpaper_agave,
        topColor = 0xFF173327.toInt(),
        midColor = 0xFF2B5944.toInt(),
        bottomColor = 0xFF0E1F18.toInt(),
        glowColor = 0xFF83C9A3.toInt(),
        extractedPalette = listOf(0xFF3B6951, 0xFF2B5944, 0xFF53856C, 0xFF3D6373),
      ),
      CuratedWallpaper(
        id = "alpine_mist",
        title = "Alpine Mist",
        suggestedAccent = AccentPreset.COBALT,
        unsplashUrl =
          "https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?auto=format&fit=crop&w=1080&q=85",
        backupDrawableRes = R.drawable.img_wallpaper_alpine,
        topColor = 0xFF162A52.toInt(),
        midColor = 0xFF2D5399.toInt(),
        bottomColor = 0xFF0D1629.toInt(),
        glowColor = 0xFF93B8FF.toInt(),
        extractedPalette = listOf(0xFF345CA8, 0xFF2D5399, 0xFF4F78C8, 0xFF6750A4),
      ),
      CuratedWallpaper(
        id = "terracotta_dunes",
        title = "Sahara Dunes",
        suggestedAccent = AccentPreset.TERRACOTTA,
        unsplashUrl =
          "https://images.unsplash.com/photo-1509316975850-ff9c5deb0cd9?auto=format&fit=crop&w=1080&q=85",
        backupDrawableRes = R.drawable.img_wallpaper_terracotta,
        topColor = 0xFF3E1C14.toInt(),
        midColor = 0xFF7D3B2A.toInt(),
        bottomColor = 0xFF21100C.toInt(),
        glowColor = 0xFFFFAF94.toInt(),
        extractedPalette = listOf(0xFF8F4B36, 0xFF7D3B2A, 0xFFB0634A, 0xFF7D5700),
      ),
      CuratedWallpaper(
        id = "obsidian_feather",
        title = "Obsidian Silk",
        suggestedAccent = AccentPreset.MONOCHROME,
        unsplashUrl =
          "https://images.unsplash.com/photo-1518837695005-2083093ee35b?auto=format&fit=crop&w=1080&q=85",
        backupDrawableRes = R.drawable.img_wallpaper_obsidian,
        topColor = 0xFF1B1C1E.toInt(),
        midColor = 0xFF2E3134.toInt(),
        bottomColor = 0xFF0E0F10.toInt(),
        glowColor = 0xFF8B9096.toInt(),
        extractedPalette = listOf(0xFF6B5B53, 0xFF44474B, 0xFF8C7A70, 0xFF3B6951),
      ),
      CuratedWallpaper(
        id = "iris_twilight",
        title = "Iris Twilight",
        suggestedAccent = AccentPreset.LAVENDER,
        unsplashUrl =
          "https://images.unsplash.com/photo-1506744038136-46273834b3fb?auto=format&fit=crop&w=1080&q=85",
        backupDrawableRes = R.drawable.img_wallpaper_iris,
        topColor = 0xFF2B1D4A.toInt(),
        midColor = 0xFF563D8C.toInt(),
        bottomColor = 0xFF161026.toInt(),
        glowColor = 0xFFD2BFFF.toInt(),
        extractedPalette = listOf(0xFF6750A4, 0xFF563D8C, 0xFF8167C2, 0xFF984061),
      ),
      CuratedWallpaper(
        id = "mineral_coast",
        title = "Mineral Coast",
        suggestedAccent = AccentPreset.TEAL,
        unsplashUrl =
          "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?auto=format&fit=crop&w=1080&q=85",
        backupDrawableRes = null,
        topColor = 0xFF0A2E2E.toInt(),
        midColor = 0xFF135C5C.toInt(),
        bottomColor = 0xFF071A1A.toInt(),
        glowColor = 0xFF6CE8E6.toInt(),
        extractedPalette = listOf(0xFF006A6A, 0xFF135C5C, 0xFF2A8585, 0xFF345CA8),
      ),
      CuratedWallpaper(
        id = "forest_canopy",
        title = "Misty Pines",
        suggestedAccent = AccentPreset.SAGE,
        unsplashUrl =
          "https://images.unsplash.com/photo-1448375240586-882707db888b?auto=format&fit=crop&w=1080&q=85",
        backupDrawableRes = null,
        topColor = 0xFF14281D.toInt(),
        midColor = 0xFF254D38.toInt(),
        bottomColor = 0xFF0B1710.toInt(),
        glowColor = 0xFF7EC89E.toInt(),
        extractedPalette = listOf(0xFF2F5E45, 0xFF3B6951, 0xFF638C54, 0xFF3D6373),
      ),
      CuratedWallpaper(
        id = "amber_canyon",
        title = "Golden Horizon",
        suggestedAccent = AccentPreset.AMBER,
        unsplashUrl =
          "https://images.unsplash.com/photo-1469854523086-cc02fe5d8800?auto=format&fit=crop&w=1080&q=85",
        backupDrawableRes = null,
        topColor = 0xFF3B2808.toInt(),
        midColor = 0xFF7A5512.toInt(),
        bottomColor = 0xFF1F1504.toInt(),
        glowColor = 0xFFFFD07A.toInt(),
        extractedPalette = listOf(0xFF7D5700, 0xFF9C6F1C, 0xFF8F4B36, 0xFF3B6951),
      ),
      CuratedWallpaper(
        id = "rose_nebula",
        title = "Dusk Blossom",
        suggestedAccent = AccentPreset.ROSE,
        unsplashUrl =
          "https://images.unsplash.com/photo-1500530855697-b586d89ba3ee?auto=format&fit=crop&w=1080&q=85",
        backupDrawableRes = null,
        topColor = 0xFF3B1828.toInt(),
        midColor = 0xFF7D3453.toInt(),
        bottomColor = 0xFF1E0C14.toInt(),
        glowColor = 0xFFFFB2CF.toInt(),
        extractedPalette = listOf(0xFF984061, 0xFF7D3453, 0xFFB85A7C, 0xFF6750A4),
      ),
      CuratedWallpaper(
        id = "cobalt_fjord",
        title = "Nordic Fjord",
        suggestedAccent = AccentPreset.COBALT,
        unsplashUrl =
          "https://images.unsplash.com/photo-1470071459604-3b5ec3a7fe05?auto=format&fit=crop&w=1080&q=85",
        backupDrawableRes = null,
        topColor = 0xFF12233F.toInt(),
        midColor = 0xFF284D85.toInt(),
        bottomColor = 0xFF0A1424.toInt(),
        glowColor = 0xFF8CB4F5.toInt(),
        extractedPalette = listOf(0xFF284D85, 0xFF345CA8, 0xFF006A6A, 0xFF563D8C),
      ),
    )

  fun findCurated(id: String?): CuratedWallpaper? = curatedWallpapers.firstOrNull { it.id == id }

  fun readSystemWallpaperPalette(): List<Long> {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return emptyList()
    return runCatching {
        val wm = WallpaperManager.getInstance(appContext)
        val colors = wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM) ?: return@runCatching emptyList()
        listOfNotNull(
            colors.primaryColor.toArgb().toLong() and 0xFFFFFFFFL,
            colors.secondaryColor?.toArgb()?.toLong()?.and(0xFFFFFFFFL),
            colors.tertiaryColor?.toArgb()?.toLong()?.and(0xFFFFFFFFL),
          )
          .distinct()
      }
      .getOrDefault(emptyList())
  }

  fun extractPaletteFromBitmap(bitmap: Bitmap): List<Long> {
    val thumb = Bitmap.createScaledBitmap(bitmap, 24, 24, true)
    val hsv = FloatArray(3)
    val candidates = mutableListOf<Pair<Int, Float>>()
    for (y in 0 until thumb.height step 2) {
      for (x in 0 until thumb.width step 2) {
        val px = thumb.getPixel(x, y)
        Color.colorToHSV(px, hsv)
        val sat = hsv[1]
        val value = hsv[2]
        val score = sat * (1f - kotlin.math.abs(value - 0.55f))
        candidates.add(px to score)
      }
    }
    if (thumb !== bitmap) thumb.recycle()

    val topColors =
      candidates
        .sortedByDescending { it.second }
        .map { (it.first.toLong() and 0x00FFFFFFL) or 0xFF000000L }
        .distinct()
        .take(4)

    return topColors.ifEmpty { listOf(AccentPreset.SAGE.swatchHex) }
  }

  fun renderCuratedBitmap(preset: CuratedWallpaper, width: Int = 720, height: Int = 1440): Bitmap {
    preset.backupDrawableRes?.let { resId ->
      runCatching {
          val opts = BitmapFactory.Options().apply { inJustDecodeBounds = false }
          val decoded = BitmapFactory.decodeResource(appContext.resources, resId, opts)
          if (decoded != null) {
            return scaleDownIfNeeded(decoded, maxEdge = maxOf(width, height))
          }
        }
    }

    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val bgPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader =
          LinearGradient(
            0f,
            0f,
            width * 0.4f,
            height.toFloat(),
            intArrayOf(preset.topColor, preset.midColor, preset.bottomColor),
            floatArrayOf(0f, 0.48f, 1f),
            Shader.TileMode.CLAMP,
          )
      }
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

    val orb1 =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader =
          RadialGradient(
            width * 0.72f,
            height * 0.28f,
            width * 0.65f,
            intArrayOf(preset.glowColor and 0x66FFFFFF, preset.glowColor and 0x00FFFFFF),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP,
          )
      }
    canvas.drawCircle(width * 0.72f, height * 0.28f, width * 0.65f, orb1)

    val orb2 =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader =
          RadialGradient(
            width * 0.24f,
            height * 0.72f,
            width * 0.58f,
            intArrayOf(preset.glowColor and 0x44FFFFFF, preset.glowColor and 0x00FFFFFF),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP,
          )
      }
    canvas.drawCircle(width * 0.24f, height * 0.72f, width * 0.58f, orb2)
    return bmp
  }

  /**
   * Loads curated Unsplash photographic wallpaper from disk cache, downloading & caching locally
   * when online, and smoothly falling back to bundled photographic drawables or rendered backups.
   */
  suspend fun loadPresetWallpaperBitmap(
    preset: CuratedWallpaper,
    thumbnailOnly: Boolean = false,
  ): Bitmap =
    withContext(Dispatchers.IO) {
      val cacheKey = "${preset.id}_$thumbnailOnly"
      thumbMemoryCache.get(cacheKey)?.let { cached ->
        if (!cached.isRecycled) return@withContext cached
      }

      val maxEdge = if (thumbnailOnly) 420 else 1600
      val diskFile = File(wallpaperCacheDir, "${preset.id}.jpg")

      if (diskFile.exists() && diskFile.length() > 4096) {
        decodeFileScaled(diskFile.absolutePath, maxEdge)?.let { bmp ->
          thumbMemoryCache.put(cacheKey, bmp)
          return@withContext bmp
        }
      }

      // Attempt Unsplash fetch & disk cache
      runCatching {
          val connection =
            (URL(preset.unsplashUrl).openConnection() as HttpURLConnection).apply {
              connectTimeout = 4500
              readTimeout = 6000
              instanceFollowRedirects = true
            }
          connection.inputStream.use { input ->
            FileOutputStream(diskFile).use { output -> input.copyTo(output) }
          }
          connection.disconnect()
        }

      if (diskFile.exists() && diskFile.length() > 4096) {
        decodeFileScaled(diskFile.absolutePath, maxEdge)?.let { bmp ->
          thumbMemoryCache.put(cacheKey, bmp)
          return@withContext bmp
        }
      }

      val fallback =
        renderCuratedBitmap(
          preset = preset,
          width = if (thumbnailOnly) 240 else 720,
          height = if (thumbnailOnly) 400 else 1440,
        )
      thumbMemoryCache.put(cacheKey, fallback)
      fallback
    }

  suspend fun loadActiveWallpaperBitmap(presetId: String?, customPath: String?): Bitmap? {
    if (customPath != null) {
      return loadCustomWallpaperPreview(customPath)
    }
    val preset = findCurated(presetId) ?: return null
    return loadPresetWallpaperBitmap(preset, thumbnailOnly = false)
  }

  suspend fun stagePickedPhotoBitmap(uri: Uri): Result<Bitmap> =
    withContext(Dispatchers.IO) {
      runCatching {
        val stagedFile = File(appContext.filesDir, "staged_wallpaper_crop.jpg")
        appContext.contentResolver.openInputStream(uri)?.use { input ->
          FileOutputStream(stagedFile).use { output -> input.copyTo(output) }
        } ?: throw IllegalStateException("Unable to read selected image")
        decodeFileScaled(stagedFile.absolutePath, maxEdge = 2200)
          ?: throw IllegalStateException("Invalid image format")
      }
    }

  /**
   * Crops [sourceBitmap] around normalized pan offsets & zoom scale for [viewportAspect] (w/h),
   * persists an active cropped copy when modified or user-picked, and applies ONLY to
   * [WallpaperManager.FLAG_SYSTEM] (Home screen only — Lock screen is untouched).
   */
  suspend fun cropAndApplyHomeWallpaper(
    sourceBitmap: Bitmap,
    scale: Float,
    offsetXFraction: Float,
    offsetYFraction: Float,
    viewportAspect: Float,
    saveToCustomFile: Boolean,
  ): Result<ImportedWallpaperResult?> =
    withContext(Dispatchers.IO) {
      runCatching {
        val safeAspect = viewportAspect.coerceIn(0.35f, 2.2f)
        val srcW = sourceBitmap.width.toFloat().coerceAtLeast(1f)
        val srcH = sourceBitmap.height.toFloat().coerceAtLeast(1f)
        val srcAspect = srcW / srcH

        // Base viewport rectangle inscribed inside sourceBitmap matching viewportAspect
        val baseW: Float
        val baseH: Float
        if (srcAspect > safeAspect) {
          baseH = srcH
          baseW = baseH * safeAspect
        } else {
          baseW = srcW
          baseH = baseW / safeAspect
        }

        val safeScale = scale.coerceIn(1f, 4f)
        val cropW = (baseW / safeScale).coerceIn(32f, srcW)
        val cropH = (baseH / safeScale).coerceIn(32f, srcH)

        val maxCenterShiftX = ((srcW - cropW) / 2f).coerceAtLeast(0f)
        val maxCenterShiftY = ((srcH - cropH) / 2f).coerceAtLeast(0f)
        val centerX = (srcW / 2f - offsetXFraction.coerceIn(-1f, 1f) * maxCenterShiftX)
          .coerceIn(srcW / 2f - maxCenterShiftX, srcW / 2f + maxCenterShiftX)
        val centerY = (srcH / 2f - offsetYFraction.coerceIn(-1f, 1f) * maxCenterShiftY)
          .coerceIn(srcH / 2f - maxCenterShiftY, srcH / 2f + maxCenterShiftY)

        val left = (centerX - cropW / 2f).toInt().coerceIn(0, (sourceBitmap.width - 1).coerceAtLeast(0))
        val top = (centerY - cropH / 2f).toInt().coerceIn(0, (sourceBitmap.height - 1).coerceAtLeast(0))
        val width = cropW.toInt().coerceIn(1, sourceBitmap.width - left)
        val height = cropH.toInt().coerceIn(1, sourceBitmap.height - top)

        val croppedRaw = Bitmap.createBitmap(sourceBitmap, left, top, width, height)
        val finalBmp = scaleDownIfNeeded(croppedRaw, maxEdge = 1920)
        val palette = extractPaletteFromBitmap(finalBmp)

        runCatching {
          WallpaperManager.getInstance(appContext)
            .setBitmap(finalBmp, null, true, WallpaperManager.FLAG_SYSTEM)
        }

        val needsCustomFile =
          saveToCustomFile || safeScale > 1.02f ||
            kotlin.math.abs(offsetXFraction) > 0.02f ||
            kotlin.math.abs(offsetYFraction) > 0.02f

        if (needsCustomFile) {
          val target = File(appContext.filesDir, "custom_wallpaper.jpg")
          FileOutputStream(target).use { out ->
            finalBmp.compress(Bitmap.CompressFormat.JPEG, 93, out)
          }
          ImportedWallpaperResult(filePath = target.absolutePath, palette = palette)
        } else {
          ImportedWallpaperResult(filePath = "", palette = palette)
        }
      }
    }

  suspend fun applyCuratedWallpaper(preset: CuratedWallpaper): Result<List<Long>> =
    withContext(Dispatchers.IO) {
      runCatching {
        val bmp = loadPresetWallpaperBitmap(preset, thumbnailOnly = false)
        val palette = extractPaletteFromBitmap(bmp)
        runCatching {
          WallpaperManager.getInstance(appContext)
            .setBitmap(bmp, null, true, WallpaperManager.FLAG_SYSTEM)
        }
        palette
      }
    }

  suspend fun importAndApplyPickedWallpaper(uri: Uri): Result<ImportedWallpaperResult> =
    withContext(Dispatchers.IO) {
      runCatching {
        val target = File(appContext.filesDir, "custom_wallpaper.jpg")
        appContext.contentResolver.openInputStream(uri)?.use { input ->
          FileOutputStream(target).use { output -> input.copyTo(output) }
        } ?: throw IllegalStateException("Unable to read selected image")

        val decoded =
          decodeFileScaled(target.absolutePath, maxEdge = 1920)
            ?: throw IllegalStateException("Invalid image format")
        val palette = extractPaletteFromBitmap(decoded)
        runCatching {
          WallpaperManager.getInstance(appContext)
            .setBitmap(decoded, null, true, WallpaperManager.FLAG_SYSTEM)
        }
        ImportedWallpaperResult(filePath = target.absolutePath, palette = palette)
      }
    }

  suspend fun loadCustomWallpaperPreview(path: String): Bitmap? =
    withContext(Dispatchers.IO) {
      val file = File(path)
      if (!file.exists()) return@withContext null
      decodeFileScaled(file.absolutePath, maxEdge = 960)
    }

  fun createSystemWallpaperPickerIntent(): Intent =
    Intent(Intent.ACTION_SET_WALLPAPER)

  private fun decodeFileScaled(path: String, maxEdge: Int): Bitmap? =
    runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        var sampleSize = 1
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
        while (maxDim / sampleSize > maxEdge * 2) {
          sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = BitmapFactory.decodeFile(path, opts) ?: return@runCatching null
        scaleDownIfNeeded(decoded, maxEdge = maxEdge)
      }
      .getOrNull()

  private fun scaleDownIfNeeded(bitmap: Bitmap, maxEdge: Int): Bitmap {
    val maxDim = maxOf(bitmap.width, bitmap.height)
    if (maxDim <= maxEdge) return bitmap
    val ratio = maxEdge.toFloat() / maxDim
    val w = (bitmap.width * ratio).toInt().coerceAtLeast(1)
    val h = (bitmap.height * ratio).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(bitmap, w, h, true)
  }
}
