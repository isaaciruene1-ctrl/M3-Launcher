package com.example.data.repository

import com.example.domain.model.HomeItem
import com.example.domain.model.WidgetProviderSummary
import com.example.domain.model.WidgetRecord
import com.example.domain.repository.HomeRepository
import com.example.domain.repository.WidgetRepository
import com.example.system.widgets.LauncherWidgetHost
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

class WidgetRepositoryImpl(
  private val widgetHost: LauncherWidgetHost,
  private val homeRepository: HomeRepository,
) : WidgetRepository {

  private val _availableProviders = MutableStateFlow<List<WidgetProviderSummary>>(emptyList())
  override val availableProviders: StateFlow<List<WidgetProviderSummary>> =
    _availableProviders.asStateFlow()

  private val _placedWidgets = MutableStateFlow<List<WidgetRecord>>(emptyList())
  override val placedWidgets: StateFlow<List<WidgetRecord>> = _placedWidgets.asStateFlow()

  override suspend fun refreshProviders() {
    val providers = withContext(Dispatchers.IO) { widgetHost.getInstalledProviders() }
    _availableProviders.value = providers
    syncPlacedFromLayout()
  }

  override suspend fun registerWidget(record: WidgetRecord) {
    syncPlacedFromLayout()
    val updated = (_placedWidgets.value.filterNot { it.appWidgetId == record.appWidgetId }) + record
    _placedWidgets.value = updated
  }

  override suspend fun unregisterWidget(appWidgetId: Int) {
    widgetHost.deleteAppWidgetId(appWidgetId)
    val matchingItem =
      homeRepository.homeLayout.value.pages
        .flatMap { it.items }
        .filterIsInstance<HomeItem.WidgetHomeItem>()
        .firstOrNull { it.appWidgetId == appWidgetId }
    if (matchingItem != null) {
      homeRepository.removeItem(matchingItem.id)
    }
    _placedWidgets.value = _placedWidgets.value.filterNot { it.appWidgetId == appWidgetId }
  }

  override suspend fun updateWidgetPlacement(
    appWidgetId: Int,
    page: Int,
    row: Int,
    col: Int,
    colSpan: Int,
    rowSpan: Int,
  ) {
    val existing =
      homeRepository.homeLayout.value.pages
        .flatMap { it.items }
        .filterIsInstance<HomeItem.WidgetHomeItem>()
        .firstOrNull { it.appWidgetId == appWidgetId } ?: return
    homeRepository.removeItem(existing.id)
    homeRepository.addWidgetToHome(
      widgetItem =
        existing.copy(
          page = page,
          row = row,
          col = col,
          colSpan = colSpan,
          rowSpan = rowSpan,
        ),
      gridColumns = maxOf(col + colSpan, 4),
      gridRows = maxOf(row + rowSpan, 5),
    )
    syncPlacedFromLayout()
  }

  override suspend fun validateWidgets(): Set<Int> {
    val layoutWidgets =
      homeRepository.homeLayout.value.pages
        .flatMap { it.items }
        .filterIsInstance<HomeItem.WidgetHomeItem>()

    val validIds = HashSet<Int>()
    for (widget in layoutWidgets) {
      if (widgetHost.isWidgetIdValid(widget.appWidgetId)) {
        validIds.add(widget.appWidgetId)
      } else {
        widgetHost.deleteAppWidgetId(widget.appWidgetId)
      }
    }
    syncPlacedFromLayout()
    return validIds
  }

  override suspend fun clearAllWidgets() {
    val layoutWidgets =
      homeRepository.homeLayout.value.pages
        .flatMap { it.items }
        .filterIsInstance<HomeItem.WidgetHomeItem>()
    layoutWidgets.forEach { widgetHost.deleteAppWidgetId(it.appWidgetId) }
    _placedWidgets.value = emptyList()
  }

  fun syncPlacedFromLayout() {
    _placedWidgets.value =
      homeRepository.homeLayout.value.pages
        .flatMap { it.items }
        .filterIsInstance<HomeItem.WidgetHomeItem>()
        .map {
          WidgetRecord(
            appWidgetId = it.appWidgetId,
            providerPackage = it.providerPackage,
            providerClass = it.providerClass,
            label = it.label,
            page = it.page,
            row = it.row,
            col = it.col,
            colSpan = it.colSpan,
            rowSpan = it.rowSpan,
          )
        }
  }
}
