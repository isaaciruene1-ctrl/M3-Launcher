package com.example.core

object LauncherConstants {
  const val APP_WIDGET_HOST_ID = 1024
  const val DEFAULT_GRID_COLUMNS = 5
  const val DEFAULT_GRID_ROWS = 5
  const val MIN_GRID_COLUMNS = 3
  const val MAX_GRID_COLUMNS = 6
  const val MIN_GRID_ROWS = 4
  const val MAX_GRID_ROWS = 7
  const val DEFAULT_DOCK_CAPACITY = 5
  const val DEFAULT_ICON_SIZE_DP = 50
  const val MIN_ICON_SIZE_DP = 44
  const val MAX_ICON_SIZE_DP = 68
  const val DEFAULT_HORIZONTAL_PADDING_DP = 16
  const val SEARCH_DEBOUNCE_MS = 100L
  const val MAX_HOME_PAGES = 6
  const val LAYOUT_SCHEMA_VERSION = 1
  const val HOME_LAYOUT_FILE_NAME = "home_layout_v1.json"
  const val DATASTORE_NAME = "m3_launcher_settings"
  val VALID_GRID_PRESETS: List<Pair<Int, Int>> = listOf(4 to 5, 4 to 6, 5 to 5, 5 to 6)
}
