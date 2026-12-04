package com.example.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.example.domain.model.IconShapeOption
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

private val PebbleShape: Shape =
  GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    moveTo(w * 0.5f, 0f)
    cubicTo(w * 0.88f, 0f, w, h * 0.14f, w, h * 0.48f)
    cubicTo(w, h * 0.85f, w * 0.82f, h, w * 0.5f, h)
    cubicTo(w * 0.16f, h, 0f, h * 0.84f, 0f, h * 0.5f)
    cubicTo(0f, h * 0.14f, w * 0.15f, 0f, w * 0.5f, 0f)
    close()
  }

fun IconShapeOption.toComposeShape(): Shape =
  when (this) {
    IconShapeOption.CIRCLE -> CircleShape
    IconShapeOption.SQUIRCLE -> RoundedCornerShape(18.dp)
    IconShapeOption.ROUNDED_SQUARE -> RoundedCornerShape(12.dp)
    IconShapeOption.TEARDROP ->
      RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp, bottomStart = 26.dp, bottomEnd = 6.dp)
    IconShapeOption.PEBBLE -> PebbleShape
  }

fun monogramForLabel(label: String): String =
  label.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"

fun createThemedIconColorFilter(darkTone: Color, lightTone: Color): ColorFilter {
  val contrast = 1.28f
  val dr = lightTone.red - darkTone.red
  val dg = lightTone.green - darkTone.green
  val db = lightTone.blue - darkTone.blue

  val offsetR = (darkTone.red + dr * (0.5f - 0.5f * contrast)) * 255f
  val offsetG = (darkTone.green + dg * (0.5f - 0.5f * contrast)) * 255f
  val offsetB = (darkTone.blue + db * (0.5f - 0.5f * contrast)) * 255f

  val matrix =
    ColorMatrix(
      floatArrayOf(
        0.2126f * contrast * dr, 0.7152f * contrast * dr, 0.0722f * contrast * dr, 0f, offsetR,
        0.2126f * contrast * dg, 0.7152f * contrast * dg, 0.0722f * contrast * dg, 0f, offsetG,
        0.2126f * contrast * db, 0.7152f * contrast * db, 0.0722f * contrast * db, 0f, offsetB,
        0f, 0f, 0f, 1f, 0f,
      )
    )
  return ColorFilter.colorMatrix(matrix)
}

fun createThemedGlyphTintFilter(glyphColor: Color): ColorFilter =
  ColorFilter.tint(glyphColor, BlendMode.SrcIn)

/**
 * Extracts a crisp white-alpha monochrome glyph for ALL installed apps:
 * 1) Uses Android 13+ native [AdaptiveIconDrawable.monochrome] when declared.
 * 2) Falls back to [AdaptiveIconDrawable.foreground] (stripping the app's colored background shape
 *    and isolating clean foreground symbols/logos even when the icon carries its own white disc).
 * 3) Falls back to silhouette extraction on legacy non-adaptive drawables.
 */
fun extractThemedGlyphBitmap(drawable: Drawable, sizePx: Int = 128): Bitmap? {
  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && drawable is AdaptiveIconDrawable) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val mono = drawable.monochrome
      if (mono != null) {
        val raw = renderAdaptiveLayerCropped(mono, sizePx)
        val normalized = normalizeAlphaMask(raw, preferOpaqueWhite = true)
        if (normalized != null) return trimAndCenterGlyph(normalized)
      }
    }
    val fg = drawable.foreground
    if (fg != null) {
      val fgBmp = renderAdaptiveLayerCropped(fg, sizePx)
      return trimAndCenterGlyph(extractSilhouetteFromBitmap(fgBmp))
    }
  }

  val full = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
  val canvas = Canvas(full)
  drawable.setBounds(0, 0, sizePx, sizePx)
  drawable.draw(canvas)
  return trimAndCenterGlyph(extractSilhouetteFromBitmap(full))
}

/**
 * Isolates a crisp monochrome foreground silhouette from any icon bitmap:
 * - If the icon has a solid/circular background plate (e.g. white circle behind Maps/Drive/Gmail/Chrome,
 *   or blue circle behind Settings/Camera/Files), detects that plate color and cleanly lifts the inner
 *   glyph strokes without solid-disc blobs.
 * - If the icon is a pure transparent-background foreground glyph (e.g. white gear/camera/phone),
 *   preserves clean anti-aliased alpha cleanly.
 */
fun extractSilhouetteFromBitmap(src: Bitmap): Bitmap {
  val w = src.width.coerceAtLeast(1)
  val h = src.height.coerceAtLeast(1)
  val pixels = IntArray(w * h)
  src.getPixels(pixels, 0, w, 0, 0, w, h)

  // Sample edge ring and inner perimeter circle (~38% radius) to detect opaque background or embedded disc plate
  val edgeSamples = mutableListOf<Int>()
  for (x in 0 until w step max(1, w / 16)) {
    edgeSamples.add(pixels[x])
    edgeSamples.add(pixels[(h - 1) * w + x])
  }
  for (y in 0 until h step max(1, h / 16)) {
    edgeSamples.add(pixels[y * w])
    edgeSamples.add(pixels[y * w + (w - 1)])
  }

  val opaqueEdges = edgeSamples.filter { AndroidColor.alpha(it) > 190 }
  val hasOpaqueBoxEdges = opaqueEdges.size > edgeSamples.size * 0.55

  val out = IntArray(w * h)

  if (hasOpaqueBoxEdges) {
    // Solid rectangular/adaptive background fill: isolate everything contrasting with border background color
    val bgR = opaqueEdges.map { AndroidColor.red(it) }.average().toFloat()
    val bgG = opaqueEdges.map { AndroidColor.green(it) }.average().toFloat()
    val bgB = opaqueEdges.map { AndroidColor.blue(it) }.average().toFloat()

    for (i in pixels.indices) {
      val p = pixels[i]
      val a = AndroidColor.alpha(p)
      if (a < 24) {
        out[i] = AndroidColor.TRANSPARENT
        continue
      }
      val dist = colorDistance(p, bgR, bgG, bgB)
      if (dist > 26f) {
        val alphaBoost = min(255, ((dist - 22f) * 4.2f).toInt()).coerceIn(95, 255)
        out[i] = AndroidColor.argb((alphaBoost * a) / 255, 255, 255, 255)
      } else {
        out[i] = AndroidColor.TRANSPARENT
      }
    }
    return finalizeMaskOrFallback(out, pixels, w, h)
  }

  // Transparent outer corners: analyze opaque pixels inside the icon bounds
  val opaquePixels = pixels.filter { AndroidColor.alpha(it) > 180 }
  if (opaquePixels.isEmpty()) {
    for (i in pixels.indices) {
      val a = AndroidColor.alpha(pixels[i])
      out[i] = if (a > 16) AndroidColor.argb(a, 255, 255, 255) else AndroidColor.TRANSPARENT
    }
    return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
  }

  // Check if the opaque region fills a large disc (>58% of icon area), which indicates an embedded
  // circular plate (e.g., white disc behind Maps/Gmail/Photos/Chrome or red/blue disc behind YouTube/Clock)
  val opaqueRatio = opaquePixels.size.toFloat() / (w * h).toFloat()
  if (opaqueRatio > 0.50f) {
    // Sample perimeter ring at ~36%..44% radius from center to find dominant plate color
    val cx = w * 0.5f
    val cy = h * 0.5f
    val rimSamples = mutableListOf<Int>()
    for (y in 0 until h step 2) {
      for (x in 0 until w step 2) {
        val dx = (x - cx) / w
        val dy = (y - cy) / h
        val r = sqrt(dx * dx + dy * dy)
        if (r in 0.34f..0.44f) {
          val p = pixels[y * w + x]
          if (AndroidColor.alpha(p) > 200) rimSamples.add(p)
        }
      }
    }

    if (rimSamples.isNotEmpty()) {
      // Find dominant plate color cluster among rim samples using quantized RGB bucket
      val bestBucket =
        rimSamples.groupBy { p ->
          val qr = AndroidColor.red(p) / 28
          val qg = AndroidColor.green(p) / 28
          val qb = AndroidColor.blue(p) / 28
          (qr shl 10) or (qg shl 5) or qb
        }.maxByOrNull { it.value.size }?.value

      val plateSamples = bestBucket ?: rimSamples
      val plateR = plateSamples.map { AndroidColor.red(it) }.average().toFloat()
      val plateG = plateSamples.map { AndroidColor.green(it) }.average().toFloat()
      val plateB = plateSamples.map { AndroidColor.blue(it) }.average().toFloat()

      var liftedCount = 0
      for (i in pixels.indices) {
        val p = pixels[i]
        val a = AndroidColor.alpha(p)
        if (a < 24) {
          out[i] = AndroidColor.TRANSPARENT
          continue
        }
        val dist = colorDistance(p, plateR, plateG, plateB)
        if (dist > 30f) {
          val alphaBoost = min(255, ((dist - 24f) * 4.4f).toInt()).coerceIn(110, 255)
          out[i] = AndroidColor.argb((alphaBoost * a) / 255, 255, 255, 255)
          liftedCount++
        } else {
          out[i] = AndroidColor.TRANSPARENT
        }
      }
      // Accept lifted mask whenever meaningful interior details were separated from the circular plate
      if (liftedCount in (w * h * 0.03f).toInt()..(w * h * 0.72f).toInt()) {
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
      }
    }
  }

  // Pure foreground symbol with transparent corners: preserve smooth alpha cleanly
  for (i in pixels.indices) {
    val a = AndroidColor.alpha(pixels[i])
    out[i] = if (a > 16) AndroidColor.argb(a, 255, 255, 255) else AndroidColor.TRANSPARENT
  }
  return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
}

private fun finalizeMaskOrFallback(out: IntArray, pixels: IntArray, w: Int, h: Int): Bitmap {
  val fgPixels = out.count { AndroidColor.alpha(it) > 32 }
  if (fgPixels < (w * h * 0.02f)) {
    for (i in pixels.indices) {
      val a = AndroidColor.alpha(pixels[i])
      out[i] = if (a > 24) AndroidColor.argb(a, 255, 255, 255) else AndroidColor.TRANSPARENT
    }
  }
  return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
}

private fun colorDistance(pixel: Int, refR: Float, refG: Float, refB: Float): Float {
  val dr = abs(AndroidColor.red(pixel) - refR)
  val dg = abs(AndroidColor.green(pixel) - refG)
  val db = abs(AndroidColor.blue(pixel) - refB)
  return dr * 0.34f + dg * 0.46f + db * 0.20f
}

private fun renderAdaptiveLayerCropped(layer: Drawable, sizePx: Int): Bitmap {
  // AdaptiveIconDrawable layers are 108dp with 72dp visible viewport (center ~66.7%).
  val fullPx = (sizePx * 1.45f).toInt().coerceAtLeast(sizePx)
  val full = Bitmap.createBitmap(fullPx, fullPx, Bitmap.Config.ARGB_8888)
  val canvas = Canvas(full)
  layer.setBounds(0, 0, fullPx, fullPx)
  layer.draw(canvas)

  val inset = ((fullPx - sizePx) / 2).coerceAtLeast(0)
  val cropSize = (fullPx - inset * 2).coerceAtLeast(1)
  val cropped = Bitmap.createBitmap(full, inset, inset, cropSize, cropSize)
  if (cropped !== full) full.recycle()
  return if (cropped.width == sizePx && cropped.height == sizePx) cropped
  else Bitmap.createScaledBitmap(cropped, sizePx, sizePx, true).also {
    if (it !== cropped) cropped.recycle()
  }
}

private fun normalizeAlphaMask(src: Bitmap, preferOpaqueWhite: Boolean): Bitmap? {
  val w = src.width
  val h = src.height
  val pixels = IntArray(w * h)
  src.getPixels(pixels, 0, w, 0, 0, w, h)
  var visibleCount = 0
  for (i in pixels.indices) {
    val a = AndroidColor.alpha(pixels[i])
    if (a > 12) {
      visibleCount++
      pixels[i] =
        if (preferOpaqueWhite) AndroidColor.argb(a, 255, 255, 255)
        else pixels[i]
    } else {
      pixels[i] = AndroidColor.TRANSPARENT
    }
  }
  if (visibleCount == 0) return null
  return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
}

/**
 * Normalizes inconsistent padding across app drawables by centering the visible glyph bounds
 * into a crisp square canvas so every themed icon fills a uniform Pixel proportion.
 */
private fun trimAndCenterGlyph(src: Bitmap): Bitmap {
  val w = src.width
  val h = src.height
  if (w <= 4 || h <= 4) return src
  val pixels = IntArray(w * h)
  src.getPixels(pixels, 0, w, 0, 0, w, h)

  var minX = w
  var minY = h
  var maxX = -1
  var maxY = -1
  for (y in 0 until h) {
    for (x in 0 until w) {
      val a = AndroidColor.alpha(pixels[y * w + x])
      if (a >= 48) {
        if (x < minX) minX = x
        if (x > maxX) maxX = x
        if (y < minY) minY = y
        if (y > maxY) maxY = y
      }
    }
  }
  if (maxX <= minX || maxY <= minY) return src
  val spanW = maxX - minX + 1
  val spanH = maxY - minY + 1
  if (spanW < w * 0.14f && spanH < h * 0.14f) return src
  if (spanW >= w * 0.92f && spanH >= h * 0.92f) return src

  val outSize = max(w, h)
  val maxDim = max(spanW, spanH).toFloat()
  val scale = (outSize * 0.90f) / maxDim
  val destW = (spanW * scale).toInt().coerceAtLeast(1)
  val destH = (spanH * scale).toInt().coerceAtLeast(1)
  val left = (outSize - destW) / 2
  val top = (outSize - destH) / 2

  val cropped = Bitmap.createBitmap(src, minX, minY, spanW, spanH)
  val scaled = Bitmap.createScaledBitmap(cropped, destW, destH, true)
  if (cropped !== src) cropped.recycle()

  val result = Bitmap.createBitmap(outSize, outSize, Bitmap.Config.ARGB_8888)
  val canvas = Canvas(result)
  canvas.drawBitmap(scaled, left.toFloat(), top.toFloat(), null)
  if (scaled !== cropped && scaled !== src) scaled.recycle()
  return result
}
