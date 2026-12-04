package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.example.domain.model.AccentPreset
import kotlin.math.abs

fun buildStaticColorScheme(preset: AccentPreset, darkTheme: Boolean): ColorScheme =
  buildTonalColorScheme(
    seedColor = Color(preset.swatchHex),
    darkTheme = darkTheme,
    isMonochrome = preset == AccentPreset.MONOCHROME,
  )

/**
 * Generates a cohesive Material 3 ColorScheme (including all surfaceContainer* roles) from any
 * seed color (wallpaper-extracted or preset accent) so cards, popups, search pills, and themed
 * icons share a unified tonal palette without baseline purple-gray fallbacks.
 */
fun buildTonalColorScheme(
  seedColor: Color,
  darkTheme: Boolean,
  isMonochrome: Boolean = false,
): ColorScheme {
  val hsl = rgbToHsl(seedColor)
  val h = hsl[0]
  val rawS = hsl[1]
  val monochrome = isMonochrome || rawS < 0.06f

  val primarySat = if (monochrome) 0.04f else rawS.coerceIn(0.32f, 0.72f)
  val secondaryHue = (h + 14f) % 360f
  val secondarySat = if (monochrome) 0.03f else (primarySat * 0.44f).coerceAtMost(0.32f)
  val tertiaryHue = (h + 52f) % 360f
  val tertiarySat = if (monochrome) 0.04f else (primarySat * 0.62f).coerceIn(0.24f, 0.58f)
  val neutralSat = if (monochrome) 0.02f else (primarySat * 0.22f).coerceAtMost(0.14f)

  return if (darkTheme) {
    val containerSat = if (monochrome) 0.03f else (primarySat * 0.58f).coerceAtMost(0.38f)
    val primary = hslToColor(h, primarySat, 0.80f)
    val onPrimary = hslToColor(h, primarySat, 0.16f)
    val primaryContainer = hslToColor(h, containerSat, 0.21f)
    val onPrimaryContainer = hslToColor(h, primarySat, 0.86f)

    val secondary = hslToColor(secondaryHue, secondarySat, 0.78f)
    val onSecondary = hslToColor(secondaryHue, secondarySat, 0.18f)
    val secondaryContainer = hslToColor(secondaryHue, secondarySat, 0.26f)
    val onSecondaryContainer = hslToColor(secondaryHue, secondarySat, 0.90f)

    val tertiary = hslToColor(tertiaryHue, tertiarySat, 0.80f)
    val onTertiary = hslToColor(tertiaryHue, tertiarySat, 0.18f)
    val tertiaryContainer = hslToColor(tertiaryHue, tertiarySat, 0.28f)
    val onTertiaryContainer = hslToColor(tertiaryHue, tertiarySat, 0.90f)

    val surface = hslToColor(h, neutralSat, 0.08f)
    val onSurface = hslToColor(h, neutralSat, 0.91f)
    val surfaceVariant = hslToColor(h, (neutralSat * 1.3f).coerceAtMost(0.18f), 0.24f)
    val onSurfaceVariant = hslToColor(h, (neutralSat * 1.1f).coerceAtMost(0.16f), 0.76f)

    darkColorScheme(
      primary = primary,
      onPrimary = onPrimary,
      primaryContainer = primaryContainer,
      onPrimaryContainer = onPrimaryContainer,
      secondary = secondary,
      onSecondary = onSecondary,
      secondaryContainer = secondaryContainer,
      onSecondaryContainer = onSecondaryContainer,
      tertiary = tertiary,
      onTertiary = onTertiary,
      tertiaryContainer = tertiaryContainer,
      onTertiaryContainer = onTertiaryContainer,
      background = surface,
      onBackground = onSurface,
      surface = surface,
      onSurface = onSurface,
      surfaceVariant = surfaceVariant,
      onSurfaceVariant = onSurfaceVariant,
      surfaceDim = hslToColor(h, neutralSat, 0.06f),
      surfaceBright = hslToColor(h, neutralSat, 0.24f),
      surfaceContainerLowest = hslToColor(h, neutralSat, 0.05f),
      surfaceContainerLow = hslToColor(h, neutralSat, 0.11f),
      surfaceContainer = hslToColor(h, neutralSat, 0.14f),
      surfaceContainerHigh = hslToColor(h, neutralSat, 0.18f),
      surfaceContainerHighest = hslToColor(h, neutralSat, 0.22f),
      outline = hslToColor(h, neutralSat, 0.56f),
      outlineVariant = hslToColor(h, neutralSat, 0.28f),
    )
  } else {
    val primary = hslToColor(h, primarySat, 0.36f)
    val onPrimary = Color.White
    val primaryContainer = hslToColor(h, primarySat, 0.89f)
    val onPrimaryContainer = hslToColor(h, primarySat, 0.12f)

    val secondary = hslToColor(secondaryHue, secondarySat, 0.40f)
    val onSecondary = Color.White
    val secondaryContainer = hslToColor(secondaryHue, secondarySat, 0.90f)
    val onSecondaryContainer = hslToColor(secondaryHue, secondarySat, 0.14f)

    val tertiary = hslToColor(tertiaryHue, tertiarySat, 0.40f)
    val onTertiary = Color.White
    val tertiaryContainer = hslToColor(tertiaryHue, tertiarySat, 0.89f)
    val onTertiaryContainer = hslToColor(tertiaryHue, tertiarySat, 0.14f)

    val surface = hslToColor(h, neutralSat, 0.975f)
    val onSurface = hslToColor(h, neutralSat, 0.11f)
    val surfaceVariant = hslToColor(h, (neutralSat * 1.4f).coerceAtMost(0.20f), 0.89f)
    val onSurfaceVariant = hslToColor(h, (neutralSat * 1.2f).coerceAtMost(0.18f), 0.29f)

    lightColorScheme(
      primary = primary,
      onPrimary = onPrimary,
      primaryContainer = primaryContainer,
      onPrimaryContainer = onPrimaryContainer,
      secondary = secondary,
      onSecondary = onSecondary,
      secondaryContainer = secondaryContainer,
      onSecondaryContainer = onSecondaryContainer,
      tertiary = tertiary,
      onTertiary = onTertiary,
      tertiaryContainer = tertiaryContainer,
      onTertiaryContainer = onTertiaryContainer,
      background = surface,
      onBackground = onSurface,
      surface = surface,
      onSurface = onSurface,
      surfaceVariant = surfaceVariant,
      onSurfaceVariant = onSurfaceVariant,
      surfaceDim = hslToColor(h, neutralSat, 0.87f),
      surfaceBright = hslToColor(h, neutralSat, 0.985f),
      surfaceContainerLowest = Color.White,
      surfaceContainerLow = hslToColor(h, neutralSat, 0.955f),
      surfaceContainer = hslToColor(h, neutralSat, 0.935f),
      surfaceContainerHigh = hslToColor(h, neutralSat, 0.91f),
      surfaceContainerHighest = hslToColor(h, neutralSat, 0.88f),
      outline = hslToColor(h, neutralSat, 0.46f),
      outlineVariant = hslToColor(h, neutralSat, 0.78f),
    )
  }
}

private fun rgbToHsl(color: Color): FloatArray {
  val r = color.red
  val g = color.green
  val b = color.blue
  val max = maxOf(r, g, b)
  val min = minOf(r, g, b)
  val l = (max + min) / 2f
  if (max == min) return floatArrayOf(0f, 0f, l)

  val d = max - min
  val s = if (l > 0.5f) d / (2f - max - min) else d / (max + min)
  val h =
    when (max) {
      r -> ((g - b) / d + (if (g < b) 6f else 0f)) * 60f
      g -> ((b - r) / d + 2f) * 60f
      else -> ((r - g) / d + 4f) * 60f
    }
  return floatArrayOf((h + 360f) % 360f, s.coerceIn(0f, 1f), l.coerceIn(0f, 1f))
}

private fun hslToColor(h: Float, s: Float, l: Float): Color {
  val c = (1f - abs(2f * l - 1f)) * s
  val x = c * (1f - abs((h / 60f) % 2f - 1f))
  val m = l - c / 2f
  val (r1, g1, b1) =
    when {
      h < 60f -> Triple(c, x, 0f)
      h < 120f -> Triple(x, c, 0f)
      h < 180f -> Triple(0f, c, x)
      h < 240f -> Triple(0f, x, c)
      h < 300f -> Triple(x, 0f, c)
      else -> Triple(c, 0f, x)
    }
  return Color(
    red = (r1 + m).coerceIn(0f, 1f),
    green = (g1 + m).coerceIn(0f, 1f),
    blue = (b1 + m).coerceIn(0f, 1f),
    alpha = 1f,
  )
}
