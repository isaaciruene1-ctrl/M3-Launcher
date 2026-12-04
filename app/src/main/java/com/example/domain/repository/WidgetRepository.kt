package com.example.domain.repository

import com.example.domain.model.WidgetProviderSummary
import com.example.domain.model.WidgetRecord
import kotlinx.coroutines.flow.StateFlow

interface WidgetRepository {
  val availableProviders: StateFlow<List<WidgetProviderSummary>>
  val placedWidgets: StateFlow<List<WidgetRecord>>

  suspend fun refreshProviders()

  suspend fun registerWidget(record: WidgetRecord)

  suspend fun unregisterWidget(appWidgetId: Int)

  suspend fun updateWidgetPlacement(
    appWidgetId: Int,
    page: Int,
    row: Int,
    col: Int,
    colSpan: Int,
    rowSpan: Int,
  )

  suspend fun validateWidgets(): Set<Int>

  suspend fun clearAllWidgets()
}
