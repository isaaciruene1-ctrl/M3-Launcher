package com.example.domain.model

sealed interface HomeItem {
  val id: String
  val page: Int
  val row: Int
  val col: Int
  val colSpan: Int
  val rowSpan: Int
  val isDock: Boolean

  data class AppShortcutItem(
    override val id: String,
    val componentKey: String,
    val packageName: String,
    val activityName: String,
    val label: String,
    override val page: Int,
    override val row: Int,
    override val col: Int,
    override val isDock: Boolean = false,
    val shortcutId: String? = null,
  ) : HomeItem {
    override val colSpan: Int = 1
    override val rowSpan: Int = 1
  }

  data class FolderItem(
    override val id: String,
    val title: String,
    val items: List<AppShortcutItem>,
    override val page: Int,
    override val row: Int,
    override val col: Int,
    override val isDock: Boolean = false,
  ) : HomeItem {
    override val colSpan: Int = 1
    override val rowSpan: Int = 1
  }

  data class WidgetHomeItem(
    override val id: String,
    val appWidgetId: Int,
    val providerPackage: String,
    val providerClass: String,
    val label: String,
    override val page: Int,
    override val row: Int,
    override val col: Int,
    override val colSpan: Int,
    override val rowSpan: Int,
  ) : HomeItem {
    override val isDock: Boolean = false
    val providerComponent: String
      get() = "$providerPackage/$providerClass"
  }
}
