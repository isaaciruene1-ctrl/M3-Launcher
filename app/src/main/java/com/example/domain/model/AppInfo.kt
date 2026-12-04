package com.example.domain.model

enum class AppCategory(val displayName: String) {
  ALL("All"),
  COMMUNICATION("Social"),
  MEDIA("Media"),
  PRODUCTIVITY("Work"),
  TOOLS("Tools"),
  GAMES("Games"),
  OTHER("Other"),
}

data class AppShortcutAction(
  val id: String,
  val packageName: String,
  val shortLabel: String,
  val longLabel: String,
  val isDynamic: Boolean = false,
)

data class AppInfo(
  val packageName: String,
  val activityName: String,
  val label: String,
  val category: AppCategory = AppCategory.OTHER,
  val isSystemApp: Boolean = false,
  val shortcuts: List<AppShortcutAction> = emptyList(),
) {
  val componentKey: String
    get() = "$packageName/$activityName"
}
