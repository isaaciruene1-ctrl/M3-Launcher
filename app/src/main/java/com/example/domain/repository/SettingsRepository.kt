package com.example.domain.repository

import com.example.domain.model.AccentPreset
import com.example.domain.model.IconShapeOption
import com.example.domain.model.LauncherSettings
import com.example.domain.model.SearchPillPlacement
import com.example.domain.model.SwipeAction
import com.example.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
  val settings: Flow<LauncherSettings>

  suspend fun updateGridSize(columns: Int, rows: Int)

  suspend fun updateIconSizeDp(sizeDp: Int)

  suspend fun updateHorizontalPaddingDp(paddingDp: Int)

  suspend fun updateShowDock(show: Boolean)

  suspend fun updateShowHomeLabels(show: Boolean)

  suspend fun updateShowNotificationDots(show: Boolean)

  suspend fun updateSearchPillPlacement(placement: SearchPillPlacement)

  suspend fun updateShowPageIndicators(show: Boolean)

  suspend fun updateShowDateHeader(show: Boolean)

  suspend fun updateShowSearchMicAction(show: Boolean)

  suspend fun updateDrawerAlphabeticalSort(enabled: Boolean)

  suspend fun updateDrawerAutoFocusSearch(enabled: Boolean)

  suspend fun updateDrawerShowLabels(enabled: Boolean)

  suspend fun updateUseDrawerBlur(enabled: Boolean)

  suspend fun updateThemeMode(mode: ThemeMode)

  suspend fun updateUseDynamicColors(enabled: Boolean)

  suspend fun updateAccentPreset(preset: AccentPreset)

  suspend fun updateWallpaperSeedColorHex(seedColorHex: Long?)

  suspend fun updateIconShape(shape: IconShapeOption)

  suspend fun updateUseThemedIcons(enabled: Boolean)

  suspend fun updateWallpaperSelection(
    presetId: String?,
    customPath: String?,
    seedColorHex: Long? = null,
  )

  suspend fun updateSwipeUpAction(action: SwipeAction)

  suspend fun updateSwipeDownAction(action: SwipeAction)

  suspend fun updateDoubleTapAction(action: SwipeAction)

  suspend fun resetToDefaults()
}
