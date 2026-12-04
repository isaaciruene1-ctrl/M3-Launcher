package com.example.presentation.drawer

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.LauncherContainer
import com.example.core.LauncherConstants
import com.example.core.LauncherResult
import com.example.data.local.AppUsageStore
import com.example.domain.model.AppInfo
import com.example.domain.model.AppShortcutAction
import com.example.domain.model.LauncherSettings
import com.example.domain.repository.AppRepository
import com.example.domain.repository.SettingsRepository
import com.example.domain.repository.WidgetRepository
import com.example.domain.usecase.GetInstalledAppsUseCase
import com.example.domain.usecase.LaunchAppUseCase
import com.example.domain.usecase.PinAppUseCase
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DrawerAppMenuSelection(
  val app: AppInfo,
  val anchorOffset: Offset,
)

data class DrawerUiState(
  val apps: List<AppInfo> = emptyList(),
  val suggestedApps: List<AppInfo> = emptyList(),
  val allAppsCount: Int = 0,
  val searchQuery: String = "",
  val settings: LauncherSettings = LauncherSettings(),
  val isLoading: Boolean = true,
  val errorMessage: String? = null,
  val selectedAppMenu: DrawerAppMenuSelection? = null,
)

sealed interface DrawerEvent {
  data class ShowMessage(val message: String) : DrawerEvent
  data object CloseDrawer : DrawerEvent
}

@OptIn(FlowPreview::class)
class DrawerViewModel(
  private val appRepository: AppRepository,
  private val settingsRepository: SettingsRepository,
  private val widgetRepository: WidgetRepository,
  private val appUsageStore: AppUsageStore,
  private val launchAppUseCase: LaunchAppUseCase,
  private val pinAppUseCase: PinAppUseCase,
) : ViewModel() {

  private val rawQuery = MutableStateFlow("")
  private val debouncedQuery = rawQuery.debounce(LauncherConstants.SEARCH_DEBOUNCE_MS)
  private val selectedAppMenu = MutableStateFlow<DrawerAppMenuSelection?>(null)

  private val _events = MutableSharedFlow<DrawerEvent>()
  val events = _events.asSharedFlow()

  val uiState: StateFlow<DrawerUiState> =
    combine(
      appRepository.appsState,
      settingsRepository.settings,
      debouncedQuery,
      selectedAppMenu,
      appUsageStore.usageFlow,
    ) { appsResult, settings, query, menuSelection, usageMap ->
      when (appsResult) {
        is LauncherResult.Loading ->
          DrawerUiState(
            searchQuery = rawQuery.value,
            settings = settings,
            isLoading = true,
          )
        is LauncherResult.Error ->
          DrawerUiState(
            searchQuery = rawQuery.value,
            settings = settings,
            isLoading = false,
            errorMessage = appsResult.message,
          )
        is LauncherResult.Success -> {
          val allApps = appsResult.data
          val q = query.trim()
          val queryFiltered =
            if (q.isEmpty()) allApps
            else {
              allApps.filter {
                it.label.contains(q, ignoreCase = true) ||
                  it.packageName.contains(q, ignoreCase = true)
              }
            }
          val sorted =
            GetInstalledAppsUseCase.sortApps(queryFiltered, settings.drawerAlphabeticalSort)

          val maxSuggested = settings.gridColumns.coerceIn(4, 5)
          val suggested =
            if (q.isEmpty() && (usageMap.isNotEmpty() || allApps.size > maxSuggested)) {
              val nowMs = System.currentTimeMillis()
              allApps
                .sortedWith(
                  compareByDescending<AppInfo> { usageMap[it.componentKey]?.score(nowMs) ?: 0.0 }
                    .thenBy { it.isSystemApp }
                    .thenBy { it.label.lowercase() }
                )
                .take(maxSuggested)
            } else {
              emptyList()
            }

          DrawerUiState(
            apps = sorted,
            suggestedApps = suggested,
            allAppsCount = allApps.size,
            searchQuery = rawQuery.value,
            settings = settings,
            isLoading = false,
            selectedAppMenu = menuSelection,
          )
        }
      }
    }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DrawerUiState())

  fun updateSearchQuery(query: String) {
    rawQuery.value = query
  }

  fun refreshApps() {
    viewModelScope.launch { appRepository.refreshApps(forceReload = true) }
  }

  suspend fun loadIcon(componentKey: String): Bitmap? = appRepository.getAppIcon(componentKey)

  suspend fun loadThemedGlyph(componentKey: String): Bitmap? =
    appRepository.getThemedGlyph(componentKey)

  fun widgetCountForPackage(packageName: String): Int =
    widgetRepository.availableProviders.value.count { it.providerPackage == packageName }

  fun launchApp(app: AppInfo) {
    viewModelScope.launch {
      launchAppUseCase
        .launchApp(app.componentKey)
        .onSuccess { _events.emit(DrawerEvent.CloseDrawer) }
        .onFailure {
          _events.emit(DrawerEvent.ShowMessage(it.message ?: "Unable to launch ${app.label}"))
        }
    }
  }

  fun launchShortcut(shortcut: AppShortcutAction) {
    viewModelScope.launch {
      launchAppUseCase
        .launchShortcut(shortcut)
        .onSuccess { _events.emit(DrawerEvent.CloseDrawer) }
        .onFailure {
          _events.emit(DrawerEvent.ShowMessage(it.message ?: "Unable to open shortcut"))
        }
    }
  }

  fun pinToHome(app: AppInfo, targetPage: Int, toDock: Boolean = false) {
    val settings = uiState.value.settings
    viewModelScope.launch {
      pinAppUseCase(
          app = app,
          targetPage = targetPage,
          gridColumns = settings.gridColumns,
          gridRows = settings.gridRows,
          toDock = toDock,
        )
        .onSuccess {
          selectedAppMenu.value = null
          _events.emit(DrawerEvent.ShowMessage("Pinned ${app.label} to home"))
        }
        .onFailure { error ->
          selectedAppMenu.value = null
          _events.emit(DrawerEvent.ShowMessage(error.message ?: "Unable to pin ${app.label}"))
        }
    }
  }

  fun openAppInfo(app: AppInfo) {
    selectedAppMenu.value = null
    appRepository.openAppInfo(app.packageName).onFailure {
      viewModelScope.launch { _events.emit(DrawerEvent.ShowMessage("App info unavailable")) }
    }
  }

  fun requestUninstall(app: AppInfo) {
    selectedAppMenu.value = null
    if (app.isSystemApp) {
      viewModelScope.launch {
        _events.emit(DrawerEvent.ShowMessage("${app.label} is a system app and cannot be uninstalled"))
      }
      return
    }
    appRepository.requestUninstall(app.packageName).onFailure {
      viewModelScope.launch { _events.emit(DrawerEvent.ShowMessage("Unable to start uninstall")) }
    }
  }

  fun showAppMenu(app: AppInfo, anchorOffset: Offset) {
    selectedAppMenu.value = DrawerAppMenuSelection(app = app, anchorOffset = anchorOffset)
  }

  fun dismissAppMenu() {
    selectedAppMenu.value = null
  }

  class Factory(private val container: LauncherContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
      DrawerViewModel(
        appRepository = container.appRepository,
        settingsRepository = container.settingsRepository,
        widgetRepository = container.widgetRepository,
        appUsageStore = container.appUsageStore,
        launchAppUseCase = container.launchAppUseCase,
        pinAppUseCase = container.pinAppUseCase,
      ) as T
  }
}
