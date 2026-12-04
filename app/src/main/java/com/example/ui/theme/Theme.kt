package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.domain.model.AccentPreset
import com.example.domain.model.ThemeMode

val LauncherShapes = Shapes(
  extraSmall = RoundedCornerShape(8.dp),
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(20.dp),
  large = RoundedCornerShape(28.dp),
  extraLarge = RoundedCornerShape(36.dp),
)

@Composable
fun M3LauncherTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  useDynamicColors: Boolean = true,
  accentPreset: AccentPreset = AccentPreset.SAGE,
  wallpaperSeedColorHex: Long? = null,
  content: @Composable () -> Unit,
) {
  val systemDark = isSystemInDarkTheme()
  val darkTheme =
    when (themeMode) {
      ThemeMode.SYSTEM -> systemDark
      ThemeMode.LIGHT -> false
      ThemeMode.DARK -> true
    }

  val context = LocalContext.current
  val colorScheme: ColorScheme =
    when {
      useDynamicColors && wallpaperSeedColorHex != null ->
        buildTonalColorScheme(Color(wallpaperSeedColorHex), darkTheme = darkTheme)
      useDynamicColors && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
        runCatching {
          if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }.getOrElse { buildStaticColorScheme(accentPreset, darkTheme) }
      else -> buildStaticColorScheme(accentPreset, darkTheme)
    }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = LauncherTypography,
    shapes = LauncherShapes,
    content = content,
  )
}
