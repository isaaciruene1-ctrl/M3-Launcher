package com.example.data.repository

import com.example.data.local.LauncherDataStore
import com.example.domain.model.AccentPreset
import com.example.domain.model.IconShapeOption
import com.example.domain.model.LauncherSettings
import com.example.domain.model.SearchPillPlacement
import com.example.domain.model.SwipeAction
import com.example.domain.model.ThemeMode
import com.example.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow

class SettingsRepositoryImpl(
  private val dataStore: LauncherDataStore,
) : SettingsRepository {

  override val settings: Flow<LauncherSettings> = dataStore.settingsFlow

  override suspend fun updateGridSize(columns: Int, rows: Int) =
    dataStore.updateGridSize(columns, rows)

  override suspend fun updateIconSizeDp(sizeDp: Int) = dataStore.updateIconSizeDp(sizeDp)

  override suspend fun updateHorizontalPaddingDp(paddingDp: Int) =
    dataStore.updateHorizontalPaddingDp(paddingDp)

  override suspend fun updateShowDock(show: Boolean) = dataStore.updateShowDock(show)

  override suspend fun updateShowHomeLabels(show: Boolean) = dataStore.updateShowHomeLabels(show)

  override suspend fun updateShowNotificationDots(show: Boolean) =
    dataStore.updateShowNotificationDots(show)

  override suspend fun updateSearchPillPlacement(placement: SearchPillPlacement) =
    dataStore.updateSearchPillPlacement(placement)

  override suspend fun updateShowPageIndicators(show: Boolean) =
    dataStore.updateShowPageIndicators(show)

  override suspend fun updateShowDateHeader(show: Boolean) = dataStore.updateShowDateHeader(show)

  override suspend fun updateShowSearchMicAction(show: Boolean) =
    dataStore.updateShowSearchMicAction(show)

  override suspend fun updateDrawerAlphabeticalSort(enabled: Boolean) =
    dataStore.updateDrawerAlphabeticalSort(enabled)

  override suspend fun updateDrawerAutoFocusSearch(enabled: Boolean) =
    dataStore.updateDrawerAutoFocusSearch(enabled)

  override suspend fun updateDrawerShowLabels(enabled: Boolean) =
    dataStore.updateDrawerShowLabels(enabled)

  override suspend fun updateUseDrawerBlur(enabled: Boolean) =
    dataStore.updateUseDrawerBlur(enabled)

  override suspend fun updateThemeMode(mode: ThemeMode) = dataStore.updateThemeMode(mode)

  override suspend fun updateUseDynamicColors(enabled: Boolean) =
    dataStore.updateUseDynamicColors(enabled)

  override suspend fun updateAccentPreset(preset: AccentPreset) =
    dataStore.updateAccentPreset(preset)

  override suspend fun updateWallpaperSeedColorHex(seedColorHex: Long?) =
    dataStore.updateWallpaperSeedColorHex(seedColorHex)

  override suspend fun updateIconShape(shape: IconShapeOption) = dataStore.updateIconShape(shape)

  override suspend fun updateUseThemedIcons(enabled: Boolean) =
    dataStore.updateUseThemedIcons(enabled)

  override suspend fun updateWallpaperSelection(
    presetId: String?,
    customPath: String?,
    seedColorHex: Long?,
  ) = dataStore.updateWallpaperSelection(presetId, customPath, seedColorHex)

  override suspend fun updateSwipeUpAction(action: SwipeAction) =
    dataStore.updateSwipeUpAction(action)

  override suspend fun updateSwipeDownAction(action: SwipeAction) =
    dataStore.updateSwipeDownAction(action)

  override suspend fun updateDoubleTapAction(action: SwipeAction) =
    dataStore.updateDoubleTapAction(action)

  override suspend fun resetToDefaults() = dataStore.resetToDefaults()
}
