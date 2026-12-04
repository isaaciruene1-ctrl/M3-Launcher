package com.example.presentation.settings

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.LauncherContainer
import com.example.core.LauncherResult
import com.example.domain.model.AccentPreset
import com.example.domain.model.IconShapeOption
import com.example.domain.model.LauncherSettings
import com.example.domain.model.SearchPillPlacement
import com.example.domain.model.SwipeAction
import com.example.domain.model.ThemeMode
import com.example.domain.model.WidgetRecord
import com.example.domain.repository.AppRepository
import com.example.domain.repository.HomeRepository
import com.example.domain.repository.SettingsRepository
import com.example.domain.repository.WidgetRepository
import com.example.system.ataglance.AtAGlanceDataSource
import com.example.system.launcher.DefaultLauncherManager
import com.example.system.notifications.NotificationBadgeStore
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
  val settings: LauncherSettings = LauncherSettings(),
  val placedWidgets: List<WidgetRecord> = emptyList(),
  val isDefaultLauncher: Boolean = false,
  val isRolePromptSupported: Boolean = false,
  val isNotificationAccessGranted: Boolean = false,
  val isCalendarPermissionGranted: Boolean = false,
)

class SettingsViewModel(
  private val appContext: Context,
  private val settingsRepository: SettingsRepository,
  private val homeRepository: HomeRepository,
  private val appRepository: AppRepository,
  private val widgetRepository: WidgetRepository,
  private val defaultLauncherManager: DefaultLauncherManager,
  private val atAGlanceDataSource: AtAGlanceDataSource,
) : ViewModel() {

  private val isDefaultLauncher = MutableStateFlow(defaultLauncherManager.isDefaultLauncher())
  private val isNotificationAccessGranted =
    MutableStateFlow(NotificationBadgeStore.isNotificationAccessGranted(appContext))
  private val isCalendarPermissionGranted =
    MutableStateFlow(atAGlanceDataSource.hasCalendarPermission())
  private val _messages = MutableSharedFlow<String>()
  val messages = _messages.asSharedFlow()

  val uiState: StateFlow<SettingsUiState> =
    combine(
      settingsRepository.settings,
      widgetRepository.placedWidgets,
      isDefaultLauncher,
      isNotificationAccessGranted,
      isCalendarPermissionGranted,
    ) { settings, widgets, isDefault, notifGranted, calGranted ->
      SettingsUiState(
        settings = settings,
        placedWidgets = widgets,
        isDefaultLauncher = isDefault,
        isRolePromptSupported = defaultLauncherManager.isRolePromptSupported(),
        isNotificationAccessGranted = notifGranted,
        isCalendarPermissionGranted = calGranted,
      )
    }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsUiState())

  fun refreshDefaultLauncherStatus() {
    isDefaultLauncher.value = defaultLauncherManager.isDefaultLauncher()
    isNotificationAccessGranted.value =
      NotificationBadgeStore.isNotificationAccessGranted(appContext)
    isCalendarPermissionGranted.value = atAGlanceDataSource.hasCalendarPermission()
  }

  fun createNotificationAccessIntent(): Intent =
    NotificationBadgeStore.createNotificationAccessSettingsIntent()

  fun updateGridColumns(columns: Int) {
    viewModelScope.launch {
      settingsRepository.updateGridSize(columns, uiState.value.settings.gridRows)
    }
  }

  fun updateGridRows(rows: Int) {
    viewModelScope.launch {
      settingsRepository.updateGridSize(uiState.value.settings.gridColumns, rows)
    }
  }

  fun updateIconSizeDp(sizeDp: Int) {
    viewModelScope.launch { settingsRepository.updateIconSizeDp(sizeDp) }
  }

  fun updateHorizontalPaddingDp(paddingDp: Int) {
    viewModelScope.launch { settingsRepository.updateHorizontalPaddingDp(paddingDp) }
  }

  fun updateShowDock(show: Boolean) {
    viewModelScope.launch { settingsRepository.updateShowDock(show) }
  }

  fun updateShowHomeLabels(show: Boolean) {
    viewModelScope.launch { settingsRepository.updateShowHomeLabels(show) }
  }

  fun updateShowNotificationDots(enabled: Boolean) {
    viewModelScope.launch { settingsRepository.updateShowNotificationDots(enabled) }
  }

  fun updateSearchPillPlacement(placement: SearchPillPlacement) {
    viewModelScope.launch { settingsRepository.updateSearchPillPlacement(placement) }
  }

  fun updateShowPageIndicators(show: Boolean) {
    viewModelScope.launch { settingsRepository.updateShowPageIndicators(show) }
  }

  fun updateShowDateHeader(show: Boolean) {
    viewModelScope.launch { settingsRepository.updateShowDateHeader(show) }
  }

  fun updateShowSearchMicAction(show: Boolean) {
    viewModelScope.launch { settingsRepository.updateShowSearchMicAction(show) }
  }

  fun updateDrawerAlphabeticalSort(enabled: Boolean) {
    viewModelScope.launch { settingsRepository.updateDrawerAlphabeticalSort(enabled) }
  }

  fun updateDrawerAutoFocusSearch(enabled: Boolean) {
    viewModelScope.launch { settingsRepository.updateDrawerAutoFocusSearch(enabled) }
  }

  fun updateDrawerShowLabels(enabled: Boolean) {
    viewModelScope.launch { settingsRepository.updateDrawerShowLabels(enabled) }
  }

  fun updateUseDrawerBlur(enabled: Boolean) {
    viewModelScope.launch { settingsRepository.updateUseDrawerBlur(enabled) }
  }

  fun updateThemeMode(mode: ThemeMode) {
    viewModelScope.launch { settingsRepository.updateThemeMode(mode) }
  }

  fun updateUseDynamicColors(enabled: Boolean) {
    viewModelScope.launch { settingsRepository.updateUseDynamicColors(enabled) }
  }

  fun updateAccentPreset(preset: AccentPreset) {
    viewModelScope.launch { settingsRepository.updateAccentPreset(preset) }
  }

  fun updateIconShape(shape: IconShapeOption) {
    viewModelScope.launch { settingsRepository.updateIconShape(shape) }
  }

  fun updateUseThemedIcons(enabled: Boolean) {
    viewModelScope.launch { settingsRepository.updateUseThemedIcons(enabled) }
  }

  fun updateSwipeUpAction(action: SwipeAction) {
    viewModelScope.launch { settingsRepository.updateSwipeUpAction(action) }
  }

  fun updateSwipeDownAction(action: SwipeAction) {
    viewModelScope.launch { settingsRepository.updateSwipeDownAction(action) }
  }

  fun updateDoubleTapAction(action: SwipeAction) {
    viewModelScope.launch { settingsRepository.updateDoubleTapAction(action) }
  }

  fun removeWidget(appWidgetId: Int) {
    viewModelScope.launch {
      widgetRepository.unregisterWidget(appWidgetId)
      _messages.emit("Widget removed")
    }
  }

  fun resetSettings() {
    viewModelScope.launch {
      settingsRepository.resetToDefaults()
      _messages.emit("Launcher settings restored to defaults")
    }
  }

  fun resetHomeLayout() {
    viewModelScope.launch {
      widgetRepository.clearAllWidgets()
      val apps = (appRepository.appsState.value as? LauncherResult.Success)?.data.orEmpty()
      val defaults = LauncherSettings()
      homeRepository.resetLayout(apps, defaults.gridColumns, defaults.gridRows)
      _messages.emit("Home screen layout restored")
    }
  }

  class Factory(private val container: LauncherContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
      SettingsViewModel(
        appContext = container.appContext,
        settingsRepository = container.settingsRepository,
        homeRepository = container.homeRepository,
        appRepository = container.appRepository,
        widgetRepository = container.widgetRepository,
        defaultLauncherManager = container.defaultLauncherManager,
        atAGlanceDataSource = container.atAGlanceDataSource,
      ) as T
  }
}
