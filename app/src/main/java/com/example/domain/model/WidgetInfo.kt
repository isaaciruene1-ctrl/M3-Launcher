package com.example.domain.model

data class WidgetProviderSummary(
  val providerPackage: String,
  val providerClass: String,
  val label: String,
  val appName: String,
  val minWidthDp: Int,
  val minHeightDp: Int,
  val minColSpan: Int,
  val minRowSpan: Int,
  val hasConfigureActivity: Boolean,
) {
  val providerComponent: String
    get() = "$providerPackage/$providerClass"
}

data class WidgetRecord(
  val appWidgetId: Int,
  val providerPackage: String,
  val providerClass: String,
  val label: String,
  val page: Int,
  val row: Int,
  val col: Int,
  val colSpan: Int,
  val rowSpan: Int,
) {
  val providerComponent: String
    get() = "$providerPackage/$providerClass"
}
