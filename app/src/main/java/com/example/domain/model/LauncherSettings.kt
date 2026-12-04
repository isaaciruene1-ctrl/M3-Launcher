package com.example.domain.model

import com.example.core.LauncherConstants

enum class ThemeMode(val label: String) {
  SYSTEM("System default"),
  LIGHT("Light"),
  DARK("Dark"),
}

enum class AccentPreset(val label: String, val swatchHex: Long) {
  SAGE("Soft Sage", 0xFF3B6951),
  COBALT("Pixel Blue", 0xFF345CA8),
  TERRACOTTA("Terracotta", 0xFF8F4B36),
  LAVENDER("Iris Mist", 0xFF6750A4),
  TEAL("Mineral Teal", 0xFF006A6A),
  AMBER("Warm Ochre", 0xFF7D5700),
  ROSE("Dusty Rose", 0xFF984061),
  MONOCHROME("Monochrome", 0xFF2B2B2B),
}

enum class IconShapeOption(val label: String) {
  CIRCLE("Circle"),
  SQUIRCLE("Squircle"),
  ROUNDED_SQUARE("Rounded"),
  TEARDROP("Teardrop"),
  PEBBLE("Pebble"),
}

enum class SearchPillPlacement(val label: String) {
  BOTTOM("Bottom above dock"),
  TOP("Top below header"),
  HIDDEN("Hidden on home"),
}

enum class SwipeAction(val label: String) {
  OPEN_DRAWER("Open App Drawer"),
  OPEN_SEARCH("Open Search"),
  OPEN_SETTINGS("Open Home settings"),
  NONE("Disabled"),
}

data class LauncherSettings(
  // Home
  val gridColumns: Int = LauncherConstants.DEFAULT_GRID_COLUMNS,
  val gridRows: Int = LauncherConstants.DEFAULT_GRID_ROWS,
  val iconSizeDp: Int = LauncherConstants.DEFAULT_ICON_SIZE_DP,
  val horizontalPaddingDp: Int = LauncherConstants.DEFAULT_HORIZONTAL_PADDING_DP,
  val showDock: Boolean = false,
  val showHomeLabels: Boolean = true,
  val showNotificationDots: Boolean = false,
  val searchPillPlacement: SearchPillPlacement = SearchPillPlacement.BOTTOM,
  val showPageIndicators: Boolean = true,
  val showDateHeader: Boolean = true,
  val showSearchMicAction: Boolean = true,
  // Drawer (category-free alphabetical Pixel layout)
  val drawerAlphabeticalSort: Boolean = true,
  val drawerAutoFocusSearch: Boolean = false,
  val drawerShowLabels: Boolean = true,
  val useDrawerBlur: Boolean = true,
  // Appearance & Wallpaper/Style
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val useDynamicColors: Boolean = true,
  val accentPreset: AccentPreset = AccentPreset.SAGE,
  val wallpaperSeedColorHex: Long? = null,
  val iconShape: IconShapeOption = IconShapeOption.CIRCLE,
  val useThemedIcons: Boolean = false,
  val wallpaperPresetId: String? = null,
  val customWallpaperPath: String? = null,
  // Gestures
  val swipeUpAction: SwipeAction = SwipeAction.OPEN_DRAWER,
  val swipeDownAction: SwipeAction = SwipeAction.OPEN_SEARCH,
  val doubleTapAction: SwipeAction = SwipeAction.OPEN_SEARCH,
)
