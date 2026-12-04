package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.LauncherConstants
import com.example.domain.model.AccentPreset
import com.example.domain.model.IconShapeOption
import com.example.domain.model.LauncherSettings
import com.example.domain.model.SearchPillPlacement
import com.example.domain.model.SwipeAction
import com.example.domain.model.ThemeMode
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.launcherPreferencesDataStore: DataStore<Preferences> by
  preferencesDataStore(name = LauncherConstants.DATASTORE_NAME)

class LauncherDataStore(private val context: Context) {

  private object Keys {
    val GRID_COLUMNS = intPreferencesKey("grid_columns")
    val GRID_ROWS = intPreferencesKey("grid_rows")
    val ICON_SIZE_DP = intPreferencesKey("icon_size_dp")
    val HORIZONTAL_PADDING_DP = intPreferencesKey("horizontal_padding_dp")
    val SHOW_DOCK = booleanPreferencesKey("show_dock")
    val SHOW_HOME_LABELS = booleanPreferencesKey("show_home_labels")
    val SHOW_NOTIFICATION_DOTS = booleanPreferencesKey("show_notification_dots")
    val SEARCH_PILL_PLACEMENT = stringPreferencesKey("search_pill_placement")
    val SHOW_PAGE_INDICATORS = booleanPreferencesKey("show_page_indicators")
    val SHOW_DATE_HEADER = booleanPreferencesKey("show_date_header")
    val SHOW_SEARCH_MIC_ACTION = booleanPreferencesKey("show_search_mic_action")
    val DRAWER_ALPHABETICAL_SORT = booleanPreferencesKey("drawer_alphabetical_sort")
    val DRAWER_AUTO_FOCUS_SEARCH = booleanPreferencesKey("drawer_auto_focus_search")
    val DRAWER_SHOW_LABELS = booleanPreferencesKey("drawer_show_labels")
    val USE_DRAWER_BLUR = booleanPreferencesKey("use_drawer_blur")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val USE_DYNAMIC_COLORS = booleanPreferencesKey("use_dynamic_colors")
    val ACCENT_PRESET = stringPreferencesKey("accent_preset")
    val WALLPAPER_SEED_COLOR_HEX = longPreferencesKey("wallpaper_seed_color_hex")
    val ICON_SHAPE = stringPreferencesKey("icon_shape")
    val USE_THEMED_ICONS = booleanPreferencesKey("use_themed_icons")
    val WALLPAPER_PRESET_ID = stringPreferencesKey("wallpaper_preset_id")
    val CUSTOM_WALLPAPER_PATH = stringPreferencesKey("custom_wallpaper_path")
    val SWIPE_UP_ACTION = stringPreferencesKey("swipe_up_action")
    val SWIPE_DOWN_ACTION = stringPreferencesKey("swipe_down_action")
    val DOUBLE_TAP_ACTION = stringPreferencesKey("double_tap_action")
    val HAS_SEEDED_HOME = booleanPreferencesKey("has_seeded_home")
    val PREFS_SCHEMA_VERSION = intPreferencesKey("prefs_schema_version")
  }

  val settingsFlow: Flow<LauncherSettings> =
    context.launcherPreferencesDataStore.data
      .catch { exception ->
        if (exception is IOException) emit(emptyPreferences()) else throw exception
      }
      .map { prefs ->
        LauncherSettings(
          gridColumns = (prefs[Keys.GRID_COLUMNS] ?: LauncherConstants.DEFAULT_GRID_COLUMNS)
            .coerceIn(LauncherConstants.MIN_GRID_COLUMNS, LauncherConstants.MAX_GRID_COLUMNS),
          gridRows = (prefs[Keys.GRID_ROWS] ?: LauncherConstants.DEFAULT_GRID_ROWS)
            .coerceIn(LauncherConstants.MIN_GRID_ROWS, LauncherConstants.MAX_GRID_ROWS),
          iconSizeDp = (prefs[Keys.ICON_SIZE_DP] ?: LauncherConstants.DEFAULT_ICON_SIZE_DP)
            .coerceIn(LauncherConstants.MIN_ICON_SIZE_DP, LauncherConstants.MAX_ICON_SIZE_DP),
          horizontalPaddingDp = (prefs[Keys.HORIZONTAL_PADDING_DP]
              ?: LauncherConstants.DEFAULT_HORIZONTAL_PADDING_DP)
            .coerceIn(8, 32),
          showDock = prefs[Keys.SHOW_DOCK] ?: false,
          showHomeLabels = prefs[Keys.SHOW_HOME_LABELS] ?: true,
          showNotificationDots = prefs[Keys.SHOW_NOTIFICATION_DOTS] ?: false,
          searchPillPlacement =
            parseEnum(prefs[Keys.SEARCH_PILL_PLACEMENT], SearchPillPlacement.BOTTOM),
          showPageIndicators = prefs[Keys.SHOW_PAGE_INDICATORS] ?: true,
          showDateHeader = prefs[Keys.SHOW_DATE_HEADER] ?: true,
          showSearchMicAction = prefs[Keys.SHOW_SEARCH_MIC_ACTION] ?: true,
          drawerAlphabeticalSort = prefs[Keys.DRAWER_ALPHABETICAL_SORT] ?: true,
          drawerAutoFocusSearch = prefs[Keys.DRAWER_AUTO_FOCUS_SEARCH] ?: false,
          drawerShowLabels = prefs[Keys.DRAWER_SHOW_LABELS] ?: true,
          useDrawerBlur = prefs[Keys.USE_DRAWER_BLUR] ?: true,
          themeMode = parseEnum(prefs[Keys.THEME_MODE], ThemeMode.SYSTEM),
          useDynamicColors = prefs[Keys.USE_DYNAMIC_COLORS] ?: true,
          accentPreset = parseEnum(prefs[Keys.ACCENT_PRESET], AccentPreset.SAGE),
          wallpaperSeedColorHex = prefs[Keys.WALLPAPER_SEED_COLOR_HEX],
          iconShape = parseEnum(prefs[Keys.ICON_SHAPE], IconShapeOption.CIRCLE),
          useThemedIcons = prefs[Keys.USE_THEMED_ICONS] ?: false,
          wallpaperPresetId = prefs[Keys.WALLPAPER_PRESET_ID]?.takeIf { it.isNotBlank() },
          customWallpaperPath = prefs[Keys.CUSTOM_WALLPAPER_PATH]?.takeIf { it.isNotBlank() },
          swipeUpAction = parseEnum(prefs[Keys.SWIPE_UP_ACTION], SwipeAction.OPEN_DRAWER),
          swipeDownAction = parseEnum(prefs[Keys.SWIPE_DOWN_ACTION], SwipeAction.OPEN_SEARCH),
          doubleTapAction = parseEnum(prefs[Keys.DOUBLE_TAP_ACTION], SwipeAction.OPEN_SEARCH),
        )
      }

  val hasSeededHomeFlow: Flow<Boolean> =
    context.launcherPreferencesDataStore.data
      .catch { exception ->
        if (exception is IOException) emit(emptyPreferences()) else throw exception
      }
      .map { prefs -> prefs[Keys.HAS_SEEDED_HOME] ?: false }

  suspend fun markHomeSeeded(seeded: Boolean) {
    context.launcherPreferencesDataStore.edit { it[Keys.HAS_SEEDED_HOME] = seeded }
  }

  /**
   * One-time migration for older saved launcher preferences so grid (5x5), icon sizing (50dp),
   * At a Glance header (on), and Dock (off) take effect seamlessly on upgrade without overwriting
   * subsequent user customizations.
   */
  suspend fun migrateIfNeeded(): Boolean {
    var migrated = false
    context.launcherPreferencesDataStore.edit { prefs ->
      val version = prefs[Keys.PREFS_SCHEMA_VERSION] ?: 0
      if (version < CURRENT_PREFS_SCHEMA_VERSION) {
        prefs[Keys.GRID_COLUMNS] = LauncherConstants.DEFAULT_GRID_COLUMNS
        prefs[Keys.GRID_ROWS] = LauncherConstants.DEFAULT_GRID_ROWS
        prefs[Keys.ICON_SIZE_DP] = LauncherConstants.DEFAULT_ICON_SIZE_DP
        prefs[Keys.HORIZONTAL_PADDING_DP] = LauncherConstants.DEFAULT_HORIZONTAL_PADDING_DP
        prefs[Keys.SHOW_DOCK] = false
        prefs[Keys.SHOW_DATE_HEADER] = true
        prefs[Keys.PREFS_SCHEMA_VERSION] = CURRENT_PREFS_SCHEMA_VERSION
        migrated = true
      }
    }
    return migrated
  }

  suspend fun updateGridSize(columns: Int, rows: Int) {
    context.launcherPreferencesDataStore.edit {
      it[Keys.GRID_COLUMNS] =
        columns.coerceIn(LauncherConstants.MIN_GRID_COLUMNS, LauncherConstants.MAX_GRID_COLUMNS)
      it[Keys.GRID_ROWS] =
        rows.coerceIn(LauncherConstants.MIN_GRID_ROWS, LauncherConstants.MAX_GRID_ROWS)
    }
  }

  suspend fun updateIconSizeDp(sizeDp: Int) {
    context.launcherPreferencesDataStore.edit {
      it[Keys.ICON_SIZE_DP] =
        sizeDp.coerceIn(LauncherConstants.MIN_ICON_SIZE_DP, LauncherConstants.MAX_ICON_SIZE_DP)
    }
  }

  suspend fun updateHorizontalPaddingDp(paddingDp: Int) {
    context.launcherPreferencesDataStore.edit {
      it[Keys.HORIZONTAL_PADDING_DP] = paddingDp.coerceIn(8, 32)
    }
  }

  suspend fun updateShowDock(show: Boolean) {
    context.launcherPreferencesDataStore.edit { it[Keys.SHOW_DOCK] = show }
  }

  suspend fun updateSearchPillPlacement(placement: SearchPillPlacement) {
    context.launcherPreferencesDataStore.edit { it[Keys.SEARCH_PILL_PLACEMENT] = placement.name }
  }

  suspend fun updateShowPageIndicators(show: Boolean) {
    context.launcherPreferencesDataStore.edit { it[Keys.SHOW_PAGE_INDICATORS] = show }
  }

  suspend fun updateShowDateHeader(show: Boolean) {
    context.launcherPreferencesDataStore.edit { it[Keys.SHOW_DATE_HEADER] = show }
  }

  suspend fun updateShowSearchMicAction(show: Boolean) {
    context.launcherPreferencesDataStore.edit { it[Keys.SHOW_SEARCH_MIC_ACTION] = show }
  }

  suspend fun updateShowHomeLabels(show: Boolean) {
    context.launcherPreferencesDataStore.edit { it[Keys.SHOW_HOME_LABELS] = show }
  }

  suspend fun updateShowNotificationDots(show: Boolean) {
    context.launcherPreferencesDataStore.edit { it[Keys.SHOW_NOTIFICATION_DOTS] = show }
  }

  suspend fun updateDrawerAlphabeticalSort(enabled: Boolean) {
    context.launcherPreferencesDataStore.edit { it[Keys.DRAWER_ALPHABETICAL_SORT] = enabled }
  }

  suspend fun updateDrawerAutoFocusSearch(enabled: Boolean) {
    context.launcherPreferencesDataStore.edit { it[Keys.DRAWER_AUTO_FOCUS_SEARCH] = enabled }
  }

  suspend fun updateDrawerShowLabels(enabled: Boolean) {
    context.launcherPreferencesDataStore.edit { it[Keys.DRAWER_SHOW_LABELS] = enabled }
  }

  suspend fun updateUseDrawerBlur(enabled: Boolean) {
    context.launcherPreferencesDataStore.edit { it[Keys.USE_DRAWER_BLUR] = enabled }
  }

  suspend fun updateThemeMode(mode: ThemeMode) {
    context.launcherPreferencesDataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun updateUseDynamicColors(enabled: Boolean) {
    context.launcherPreferencesDataStore.edit { it[Keys.USE_DYNAMIC_COLORS] = enabled }
  }

  suspend fun updateAccentPreset(preset: AccentPreset) {
    context.launcherPreferencesDataStore.edit { it[Keys.ACCENT_PRESET] = preset.name }
  }

  suspend fun updateWallpaperSeedColorHex(seedColorHex: Long?) {
    context.launcherPreferencesDataStore.edit {
      if (seedColorHex != null) it[Keys.WALLPAPER_SEED_COLOR_HEX] = seedColorHex
      else it.remove(Keys.WALLPAPER_SEED_COLOR_HEX)
    }
  }

  suspend fun updateIconShape(shape: IconShapeOption) {
    context.launcherPreferencesDataStore.edit { it[Keys.ICON_SHAPE] = shape.name }
  }

  suspend fun updateUseThemedIcons(enabled: Boolean) {
    context.launcherPreferencesDataStore.edit { it[Keys.USE_THEMED_ICONS] = enabled }
  }

  suspend fun updateWallpaperSelection(
    presetId: String?,
    customPath: String?,
    seedColorHex: Long? = null,
  ) {
    context.launcherPreferencesDataStore.edit {
      if (presetId != null) it[Keys.WALLPAPER_PRESET_ID] = presetId
      else it.remove(Keys.WALLPAPER_PRESET_ID)

      if (customPath != null) it[Keys.CUSTOM_WALLPAPER_PATH] = customPath
      else it.remove(Keys.CUSTOM_WALLPAPER_PATH)

      if (seedColorHex != null) it[Keys.WALLPAPER_SEED_COLOR_HEX] = seedColorHex
      else it.remove(Keys.WALLPAPER_SEED_COLOR_HEX)
    }
  }

  suspend fun updateSwipeUpAction(action: SwipeAction) {
    context.launcherPreferencesDataStore.edit { it[Keys.SWIPE_UP_ACTION] = action.name }
  }

  suspend fun updateSwipeDownAction(action: SwipeAction) {
    context.launcherPreferencesDataStore.edit { it[Keys.SWIPE_DOWN_ACTION] = action.name }
  }

  suspend fun updateDoubleTapAction(action: SwipeAction) {
    context.launcherPreferencesDataStore.edit { it[Keys.DOUBLE_TAP_ACTION] = action.name }
  }

  suspend fun resetToDefaults() {
    context.launcherPreferencesDataStore.edit { prefs ->
      val seeded = prefs[Keys.HAS_SEEDED_HOME] ?: false
      prefs.clear()
      if (seeded) prefs[Keys.HAS_SEEDED_HOME] = true
      prefs[Keys.PREFS_SCHEMA_VERSION] = CURRENT_PREFS_SCHEMA_VERSION
    }
  }

  private inline fun <reified T : Enum<T>> parseEnum(raw: String?, default: T): T {
    if (raw.isNullOrBlank()) return default
    return enumValues<T>().firstOrNull { it.name == raw } ?: default
  }

  companion object {
    const val CURRENT_PREFS_SCHEMA_VERSION = 2
  }
}
