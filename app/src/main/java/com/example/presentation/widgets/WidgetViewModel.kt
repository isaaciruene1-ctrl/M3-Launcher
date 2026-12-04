package com.example.presentation.widgets

import android.app.Activity
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.graphics.drawable.Drawable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.LauncherContainer
import com.example.domain.model.HomeItem
import com.example.domain.model.LauncherSettings
import com.example.domain.model.WidgetProviderSummary
import com.example.domain.model.WidgetRecord
import com.example.domain.repository.HomeRepository
import com.example.domain.repository.SettingsRepository
import com.example.domain.repository.WidgetRepository
import com.example.system.widgets.LauncherWidgetHost
import com.example.system.widgets.WidgetBindingManager
import com.example.system.widgets.WidgetConfigurationHandler
import java.util.UUID
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WidgetPickerUiState(
  val providers: List<WidgetProviderSummary> = emptyList(),
  val allProvidersCount: Int = 0,
  val placedWidgets: List<WidgetRecord> = emptyList(),
  val searchQuery: String = "",
  val packageFilter: String? = null,
  val packageFilterAppName: String? = null,
  val settings: LauncherSettings = LauncherSettings(),
)

sealed interface WidgetPickerEvent {
  data class RequestBindPermission(val appWidgetId: Int, val bindIntent: Intent) : WidgetPickerEvent
  data class LaunchConfiguration(val appWidgetId: Int) : WidgetPickerEvent
  data class ShowMessage(val message: String) : WidgetPickerEvent
  data object WidgetPlacedAndClose : WidgetPickerEvent
}

private data class PendingWidgetPlacement(
  val appWidgetId: Int,
  val provider: WidgetProviderSummary,
  val providerInfo: AppWidgetProviderInfo,
  val targetPage: Int,
)

class WidgetViewModel(
  private val widgetHost: LauncherWidgetHost,
  private val bindingManager: WidgetBindingManager,
  private val configurationHandler: WidgetConfigurationHandler,
  private val widgetRepository: WidgetRepository,
  private val homeRepository: HomeRepository,
  private val settingsRepository: SettingsRepository,
) : ViewModel() {

  private val searchQuery = MutableStateFlow("")
  private val packageFilter = MutableStateFlow<String?>(null)
  private var pendingPlacement: PendingWidgetPlacement? = null

  private val _events = MutableSharedFlow<WidgetPickerEvent>()
  val events = _events.asSharedFlow()

  val uiState: StateFlow<WidgetPickerUiState> =
    combine(
      widgetRepository.availableProviders,
      widgetRepository.placedWidgets,
      searchQuery,
      packageFilter,
      settingsRepository.settings,
    ) { providers, placed, query, pkgFilter, settings ->
      val matchingPackage =
        if (pkgFilter != null) providers.filter { it.providerPackage == pkgFilter } else emptyList()
      val activeBase =
        if (pkgFilter != null && matchingPackage.isNotEmpty()) matchingPackage else providers
      val q = query.trim()
      val filtered =
        if (q.isEmpty()) activeBase
        else {
          activeBase.filter {
            it.label.contains(q, ignoreCase = true) ||
              it.appName.contains(q, ignoreCase = true)
          }
        }
      WidgetPickerUiState(
        providers = filtered,
        allProvidersCount = providers.size,
        placedWidgets = placed,
        searchQuery = query,
        packageFilter = pkgFilter,
        packageFilterAppName = matchingPackage.firstOrNull()?.appName,
        settings = settings,
      )
    }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WidgetPickerUiState())

  init {
    refresh()
  }

  fun refresh() {
    viewModelScope.launch { widgetRepository.refreshProviders() }
  }

  fun updateSearchQuery(query: String) {
    searchQuery.value = query
  }

  fun setPackageFilter(packageName: String?) {
    packageFilter.value = packageName
    if (packageName != null) {
      searchQuery.value = ""
    }
  }

  fun loadProviderPreview(provider: WidgetProviderSummary): Drawable? =
    widgetHost.loadProviderPreview(provider.providerPackage, provider.providerClass)

  fun loadAppIcon(packageName: String): Drawable? = widgetHost.loadAppIconForPackage(packageName)

  fun selectProviderToPlace(provider: WidgetProviderSummary, targetPage: Int) {
    viewModelScope.launch {
      val info = widgetHost.findProviderInfo(provider.providerPackage, provider.providerClass)
      if (info == null) {
        _events.emit(WidgetPickerEvent.ShowMessage("Widget provider is no longer available"))
        refresh()
        return@launch
      }
      val appWidgetId = widgetHost.allocateAppWidgetId()
      if (appWidgetId == null) {
        _events.emit(WidgetPickerEvent.ShowMessage("Unable to allocate widget ID"))
        return@launch
      }

      pendingPlacement =
        PendingWidgetPlacement(
          appWidgetId = appWidgetId,
          provider = provider,
          providerInfo = info,
          targetPage = targetPage,
        )

      when (val outcome = bindingManager.attemptBind(appWidgetId, info)) {
        is WidgetBindingManager.BindOutcome.Bound -> handleBoundSuccess(appWidgetId, info)
        is WidgetBindingManager.BindOutcome.NeedsPermission ->
          _events.emit(
            WidgetPickerEvent.RequestBindPermission(
              appWidgetId = appWidgetId,
              bindIntent = outcome.bindIntent,
            )
          )
        is WidgetBindingManager.BindOutcome.Failed -> {
          pendingPlacement = null
          _events.emit(WidgetPickerEvent.ShowMessage(outcome.reason))
        }
      }
    }
  }

  fun onBindPermissionResult(granted: Boolean) {
    val pending = pendingPlacement ?: return
    viewModelScope.launch {
      if (!granted) {
        widgetHost.deleteAppWidgetId(pending.appWidgetId)
        pendingPlacement = null
        _events.emit(WidgetPickerEvent.ShowMessage("Widget permission declined"))
        return@launch
      }
      handleBoundSuccess(pending.appWidgetId, pending.providerInfo)
    }
  }

  fun startConfigureActivity(activity: Activity, appWidgetId: Int, requestCode: Int) {
    configurationHandler
      .launchConfiguration(activity = activity, appWidgetId = appWidgetId, requestCode = requestCode)
      .onFailure {
        // Fallback: if provider configure activity cannot be launched, clean up abandoned widget ID
        onConfigurationResult(succeeded = false)
      }
  }

  fun onConfigurationResult(succeeded: Boolean) {
    val pending = pendingPlacement ?: return
    viewModelScope.launch {
      if (!succeeded) {
        widgetHost.deleteAppWidgetId(pending.appWidgetId)
        pendingPlacement = null
        _events.emit(WidgetPickerEvent.ShowMessage("Widget setup canceled"))
        return@launch
      }
      finalizePendingPlacement(pending)
    }
  }

  fun removePlacedWidget(appWidgetId: Int) {
    viewModelScope.launch { widgetRepository.unregisterWidget(appWidgetId) }
  }

  private suspend fun handleBoundSuccess(
    appWidgetId: Int,
    info: AppWidgetProviderInfo,
  ) {
    val pending = pendingPlacement ?: return
    if (configurationHandler.needsConfiguration(info)) {
      _events.emit(WidgetPickerEvent.LaunchConfiguration(appWidgetId))
    } else {
      finalizePendingPlacement(pending)
    }
  }

  private suspend fun finalizePendingPlacement(pending: PendingWidgetPlacement) {
    val settings = uiState.value.settings
    val colSpan = pending.provider.minColSpan.coerceIn(1, settings.gridColumns)
    val rowSpan = pending.provider.minRowSpan.coerceIn(1, settings.gridRows)
    val widgetItem =
      HomeItem.WidgetHomeItem(
        id = "widget_${pending.appWidgetId}_${UUID.randomUUID()}",
        appWidgetId = pending.appWidgetId,
        providerPackage = pending.provider.providerPackage,
        providerClass = pending.provider.providerClass,
        label = pending.provider.label,
        page = pending.targetPage,
        row = 0,
        col = 0,
        colSpan = colSpan,
        rowSpan = rowSpan,
      )
    val result =
      homeRepository.addWidgetToHome(
        widgetItem = widgetItem,
        gridColumns = settings.gridColumns,
        gridRows = settings.gridRows,
      )
    pendingPlacement = null

    if (result.isSuccess) {
      val placed =
        homeRepository.homeLayout.value.pages
          .flatMap { it.items }
          .filterIsInstance<HomeItem.WidgetHomeItem>()
          .firstOrNull { it.appWidgetId == widgetItem.appWidgetId } ?: widgetItem
      widgetRepository.registerWidget(
        WidgetRecord(
          appWidgetId = placed.appWidgetId,
          providerPackage = placed.providerPackage,
          providerClass = placed.providerClass,
          label = placed.label,
          page = placed.page,
          row = placed.row,
          col = placed.col,
          colSpan = placed.colSpan,
          rowSpan = placed.rowSpan,
        )
      )
      _events.emit(WidgetPickerEvent.WidgetPlacedAndClose)
    } else {
      widgetHost.deleteAppWidgetId(pending.appWidgetId)
      _events.emit(
        WidgetPickerEvent.ShowMessage(
          result.exceptionOrNull()?.message ?: "Could not place widget on home screen"
        )
      )
    }
  }

  class Factory(private val container: LauncherContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
      WidgetViewModel(
        widgetHost = container.widgetHost,
        bindingManager = container.widgetBindingManager,
        configurationHandler = container.widgetConfigurationHandler,
        widgetRepository = container.widgetRepository,
        homeRepository = container.homeRepository,
        settingsRepository = container.settingsRepository,
      ) as T
  }
}
