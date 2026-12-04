package com.example.presentation.home

import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.LauncherContainer
import com.example.core.LauncherResult
import com.example.domain.model.AppInfo
import com.example.domain.model.AppShortcutAction
import com.example.domain.model.HomeItem
import com.example.domain.model.HomeLayout
import com.example.domain.model.LauncherSettings
import com.example.domain.repository.AppRepository
import com.example.domain.repository.HomeRepository
import com.example.domain.repository.SettingsRepository
import com.example.domain.repository.WidgetRepository
import com.example.domain.usecase.LaunchAppUseCase
import com.example.system.ataglance.AtAGlanceDataSource
import com.example.system.ataglance.AtAGlanceInfo
import com.example.system.launcher.DefaultLauncherManager
import com.example.system.notifications.NotificationBadgeStore
import com.example.system.wallpaper.WallpaperManagerHelper
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AnchoredMenuTarget {
  val anchorX: Float
  val anchorY: Float

  data class EmptySpace(
    override val anchorX: Float,
    override val anchorY: Float,
  ) : AnchoredMenuTarget

  data class ItemOptions(
    val item: HomeItem,
    override val anchorX: Float,
    override val anchorY: Float,
  ) : AnchoredMenuTarget
}

data class DraggedAppShortcut(
  val packageName: String,
  val shortcut: AppShortcutAction,
)

data class HomeUiState(
  val layout: HomeLayout = HomeLayout(),
  val settings: LauncherSettings = LauncherSettings(),
  val installedApps: List<AppInfo> = emptyList(),
  val isAppsLoading: Boolean = true,
  val isDefaultLauncher: Boolean = false,
  val isNotificationAccessGranted: Boolean = false,
  val notificationDotPackages: Set<String> = emptySet(),
  val currentPage: Int = 0,
  val activeFolderId: String? = null,
  val anchoredMenu: AnchoredMenuTarget? = null,
  val draggingItemId: String? = null,
  val draggingShortcut: DraggedAppShortcut? = null,
  val inlineResizeWidgetId: String? = null,
  val activeWallpaperBitmap: Bitmap? = null,
  val atAGlance: AtAGlanceInfo = AtAGlanceInfo(),
) {
  val activeFolder: HomeItem.FolderItem?
    get() {
      val id = activeFolderId ?: return null
      return layout.dockItems.filterIsInstance<HomeItem.FolderItem>().firstOrNull { it.id == id }
        ?: layout.pages
          .flatMap { it.items }
          .filterIsInstance<HomeItem.FolderItem>()
          .firstOrNull { it.id == id }
    }

  val draggingItem: HomeItem?
    get() {
      val id = draggingItemId ?: return null
      return layout.dockItems.firstOrNull { it.id == id }
        ?: layout.pages.flatMap { it.items }.firstOrNull { it.id == id }
    }
}

sealed interface HomeEvent {
  data class ShowMessage(val message: String) : HomeEvent
}

private data class HomeInteractionState(
  val isDefaultLauncher: Boolean = false,
  val isNotificationAccessGranted: Boolean = false,
  val currentPage: Int = 0,
  val activeFolderId: String? = null,
  val anchoredMenu: AnchoredMenuTarget? = null,
  val draggingItemId: String? = null,
  val draggingShortcut: DraggedAppShortcut? = null,
  val inlineResizeWidgetId: String? = null,
)

class HomeViewModel(
  private val appContext: Context,
  private val appRepository: AppRepository,
  private val homeRepository: HomeRepository,
  private val settingsRepository: SettingsRepository,
  private val widgetRepository: WidgetRepository,
  private val wallpaperManagerHelper: WallpaperManagerHelper,
  private val atAGlanceDataSource: AtAGlanceDataSource,
  private val launchAppUseCase: LaunchAppUseCase,
  private val defaultLauncherManager: DefaultLauncherManager,
) : ViewModel() {

  private val interactionState =
    MutableStateFlow(
      HomeInteractionState(
        isDefaultLauncher = defaultLauncherManager.isDefaultLauncher(),
        isNotificationAccessGranted = NotificationBadgeStore.isNotificationAccessGranted(appContext),
      )
    )
  private val activeWallpaperBitmap = MutableStateFlow<Bitmap?>(null)
  private val atAGlanceState = MutableStateFlow(AtAGlanceInfo())

  private val _events = MutableSharedFlow<HomeEvent>()
  val events = _events.asSharedFlow()

  val uiState: StateFlow<HomeUiState> =
    combine(
      homeRepository.homeLayout,
      settingsRepository.settings,
      appRepository.appsState,
      combine(interactionState, NotificationBadgeStore.activePackages) { interaction, badges ->
        interaction to badges
      },
      combine(activeWallpaperBitmap, atAGlanceState) { wallpaperBmp, atAGlance ->
        wallpaperBmp to atAGlance
      },
    ) { layout, settings, appsResult, (interaction, badgePackages), (wallpaperBmp, atAGlance) ->
      val apps = (appsResult as? LauncherResult.Success)?.data.orEmpty()
      val safePage = interaction.currentPage.coerceIn(0, (layout.pages.size - 1).coerceAtLeast(0))
      val activeDots =
        if (settings.showNotificationDots && interaction.isNotificationAccessGranted) {
          badgePackages
        } else {
          emptySet()
        }
      HomeUiState(
        layout = layout,
        settings = settings,
        installedApps = apps,
        isAppsLoading = appsResult is LauncherResult.Loading,
        isDefaultLauncher = interaction.isDefaultLauncher,
        isNotificationAccessGranted = interaction.isNotificationAccessGranted,
        notificationDotPackages = activeDots,
        currentPage = safePage,
        activeFolderId = interaction.activeFolderId,
        anchoredMenu = interaction.anchoredMenu,
        draggingItemId = interaction.draggingItemId,
        draggingShortcut = interaction.draggingShortcut,
        inlineResizeWidgetId = interaction.inlineResizeWidgetId,
        activeWallpaperBitmap = wallpaperBmp,
        atAGlance = atAGlance,
      )
    }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())

  init {
    refreshAll(forceAppsReload = false)
    viewModelScope.launch {
      settingsRepository.settings
        .map { it.wallpaperPresetId to it.customWallpaperPath }
        .distinctUntilChanged()
        .collect { (presetId, customPath) ->
          activeWallpaperBitmap.value =
            wallpaperManagerHelper.loadActiveWallpaperBitmap(
              presetId = presetId,
              customPath = customPath,
            )
        }
    }
    viewModelScope.launch {
      settingsRepository.settings
        .map { it.gridColumns to it.gridRows }
        .distinctUntilChanged()
        .drop(1)
        .collect { (cols, rows) ->
          val apps = (appRepository.appsState.value as? LauncherResult.Success)?.data.orEmpty()
          if (apps.isNotEmpty()) {
            val validWidgets = widgetRepository.validateWidgets()
            homeRepository.reconcileWithInstalled(
              installedApps = apps,
              validWidgetIds = validWidgets,
              gridColumns = cols,
              gridRows = rows,
            )
          }
        }
    }
  }

  fun refreshAll(forceAppsReload: Boolean) {
    viewModelScope.launch {
      interactionState.value =
        interactionState.value.copy(
          isDefaultLauncher = defaultLauncherManager.isDefaultLauncher(),
          isNotificationAccessGranted =
            NotificationBadgeStore.isNotificationAccessGranted(appContext),
        )
      appRepository.refreshApps(forceReload = forceAppsReload)
      val apps = (appRepository.appsState.value as? LauncherResult.Success)?.data.orEmpty()
      val currentSettings = uiState.value.settings
      homeRepository.loadOrSeedLayout(
        installedApps = apps,
        gridColumns = currentSettings.gridColumns,
        gridRows = currentSettings.gridRows,
      )
      val validWidgets = widgetRepository.validateWidgets()
      homeRepository.reconcileWithInstalled(
        installedApps = apps,
        validWidgetIds = validWidgets,
        gridColumns = currentSettings.gridColumns,
        gridRows = currentSettings.gridRows,
      )
      widgetRepository.refreshProviders()
      refreshAtAGlance()
    }
  }

  fun refreshDefaultLauncherStatus() {
    interactionState.value =
      interactionState.value.copy(
        isDefaultLauncher = defaultLauncherManager.isDefaultLauncher(),
        isNotificationAccessGranted = NotificationBadgeStore.isNotificationAccessGranted(appContext),
      )
    refreshAtAGlance()
  }

  fun refreshAtAGlance() {
    viewModelScope.launch {
      atAGlanceState.value = atAGlanceDataSource.loadSnapshot()
    }
  }

  fun openAtAGlance() {
    val intent =
      atAGlanceDataSource.createActionIntent(uiState.value.atAGlance.eventType).apply {
        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    runCatching { appContext.startActivity(intent) }.onFailure {
      viewModelScope.launch { _events.emit(HomeEvent.ShowMessage("Unable to open calendar or clock")) }
    }
  }

  suspend fun loadIcon(componentKey: String): Bitmap? = appRepository.getAppIcon(componentKey)

  suspend fun loadThemedGlyph(componentKey: String): Bitmap? =
    appRepository.getThemedGlyph(componentKey)

  fun widgetCountForPackage(packageName: String): Int =
    widgetRepository.availableProviders.value.count { it.providerPackage == packageName }

  fun setCurrentPage(page: Int) {
    interactionState.value = interactionState.value.copy(currentPage = page)
  }

  fun launchItem(item: HomeItem.AppShortcutItem) {
    val sid = item.shortcutId
    if (sid != null) {
      val resolved =
        shortcutsForPackage(item.packageName).firstOrNull { it.id == sid }
          ?: AppShortcutAction(
            id = sid,
            packageName = item.packageName,
            shortLabel = item.label,
            longLabel = item.label,
          )
      launchShortcut(resolved)
    } else {
      launchApp(item.componentKey)
    }
  }

  fun launchApp(componentKey: String) {
    viewModelScope.launch {
      launchAppUseCase.launchApp(componentKey).onFailure { error ->
        _events.emit(HomeEvent.ShowMessage(error.message ?: "Unable to open application"))
      }
    }
  }

  fun launchShortcut(shortcut: AppShortcutAction) {
    viewModelScope.launch {
      launchAppUseCase.launchShortcut(shortcut).onFailure { error ->
        _events.emit(HomeEvent.ShowMessage(error.message ?: "Unable to launch shortcut"))
      }
    }
  }

  fun openAppInfo(packageName: String) {
    appRepository.openAppInfo(packageName).onFailure {
      viewModelScope.launch { _events.emit(HomeEvent.ShowMessage("App info unavailable")) }
    }
  }

  fun requestUninstall(packageName: String) {
    appRepository.requestUninstall(packageName).onFailure {
      viewModelScope.launch { _events.emit(HomeEvent.ShowMessage("Unable to uninstall app")) }
    }
  }

  fun openFolder(folder: HomeItem.FolderItem) {
    interactionState.value =
      interactionState.value.copy(activeFolderId = folder.id, anchoredMenu = null)
  }

  fun closeFolder() {
    interactionState.value = interactionState.value.copy(activeFolderId = null)
  }

  fun renameFolder(folderId: String, title: String) {
    viewModelScope.launch { homeRepository.renameFolder(folderId, title) }
  }

  fun removeAppFromFolder(folderId: String, appItemId: String) {
    viewModelScope.launch {
      val s = uiState.value.settings
      homeRepository.removeAppFromFolder(
        folderId = folderId,
        appItemId = appItemId,
        placeBackOnHome = true,
        gridColumns = s.gridColumns,
        gridRows = s.gridRows,
      )
    }
  }

  fun showEmptySpacePopup(anchorX: Float, anchorY: Float) {
    interactionState.value =
      interactionState.value.copy(
        anchoredMenu = AnchoredMenuTarget.EmptySpace(anchorX, anchorY),
        inlineResizeWidgetId = null,
      )
  }

  fun showItemPopup(item: HomeItem, anchorX: Float, anchorY: Float) {
    interactionState.value =
      interactionState.value.copy(
        anchoredMenu = AnchoredMenuTarget.ItemOptions(item, anchorX, anchorY),
        inlineResizeWidgetId = null,
      )
  }

  fun dismissAnchoredMenu() {
    interactionState.value = interactionState.value.copy(anchoredMenu = null)
  }

  fun beginDraggingItem(itemId: String) {
    interactionState.value =
      interactionState.value.copy(
        draggingItemId = itemId,
        draggingShortcut = null,
        anchoredMenu = null,
        inlineResizeWidgetId = null,
      )
  }

  fun beginDraggingShortcut(packageName: String, shortcut: AppShortcutAction) {
    interactionState.value =
      interactionState.value.copy(
        draggingItemId = null,
        draggingShortcut = DraggedAppShortcut(packageName = packageName, shortcut = shortcut),
        anchoredMenu = null,
        inlineResizeWidgetId = null,
      )
  }

  fun pinDraggedShortcutToCell(page: Int, row: Int?, col: Int?) {
    val dragged = interactionState.value.draggingShortcut ?: return
    val app =
      uiState.value.installedApps.firstOrNull { it.packageName == dragged.packageName }
    interactionState.value = interactionState.value.copy(draggingShortcut = null)
    if (app == null) return
    val s = uiState.value.settings
    viewModelScope.launch {
      homeRepository
        .pinShortcutToHome(
          app = app,
          shortcutId = dragged.shortcut.id,
          shortcutLabel = dragged.shortcut.shortLabel,
          targetPage = page,
          targetRow = row,
          targetCol = col,
          gridColumns = s.gridColumns,
          gridRows = s.gridRows,
        )
        .onFailure { err ->
          _events.emit(HomeEvent.ShowMessage(err.message ?: "Unable to pin shortcut"))
        }
    }
  }

  fun cancelDrag() {
    interactionState.value =
      interactionState.value.copy(draggingItemId = null, draggingShortcut = null)
  }

  fun startInlineWidgetResize(widget: HomeItem.WidgetHomeItem) {
    interactionState.value =
      interactionState.value.copy(
        inlineResizeWidgetId = widget.id,
        anchoredMenu = null,
        draggingItemId = null,
        draggingShortcut = null,
      )
  }

  fun stopInlineWidgetResize() {
    interactionState.value = interactionState.value.copy(inlineResizeWidgetId = null)
  }

  fun cancelMovingOrEditing() {
    interactionState.value =
      interactionState.value.copy(
        draggingItemId = null,
        draggingShortcut = null,
        anchoredMenu = null,
        inlineResizeWidgetId = null,
      )
  }

  fun moveItemToCell(page: Int, row: Int, col: Int, toDock: Boolean = false) {
    val movingId = interactionState.value.draggingItemId ?: return
    val s = uiState.value.settings
    viewModelScope.launch {
      homeRepository.moveItem(
        itemId = movingId,
        targetPage = page,
        targetRow = row,
        targetCol = col,
        targetDock = toDock,
        gridColumns = s.gridColumns,
        gridRows = s.gridRows,
      )
      interactionState.value = interactionState.value.copy(draggingItemId = null)
    }
  }

  fun mergeDraggedItemInto(targetItem: HomeItem) {
    val movingId = interactionState.value.draggingItemId ?: return
    viewModelScope.launch {
      homeRepository.createOrMergeFolder(
        draggedItemId = movingId,
        targetItemId = targetItem.id,
      )
      interactionState.value = interactionState.value.copy(draggingItemId = null)
    }
  }

  fun removeItem(item: HomeItem) {
    viewModelScope.launch {
      if (item is HomeItem.WidgetHomeItem) {
        widgetRepository.unregisterWidget(item.appWidgetId)
      } else {
        homeRepository.removeItem(item.id)
      }
      interactionState.value =
        interactionState.value.copy(
          anchoredMenu = null,
          draggingItemId = null,
          draggingShortcut = null,
          inlineResizeWidgetId = null,
        )
    }
  }

  fun removeAtAGlance() {
    viewModelScope.launch {
      settingsRepository.updateShowDateHeader(false)
      _events.emit(HomeEvent.ShowMessage("At a Glance removed"))
    }
  }

  fun applyWidgetSpan(widget: HomeItem.WidgetHomeItem, colSpan: Int, rowSpan: Int) {
    viewModelScope.launch {
      widgetRepository.updateWidgetPlacement(
        appWidgetId = widget.appWidgetId,
        page = widget.page,
        row = widget.row,
        col = widget.col,
        colSpan = colSpan,
        rowSpan = rowSpan,
      )
    }
  }

  fun addPage() {
    viewModelScope.launch {
      homeRepository.addPage()
      val newLast = (uiState.value.layout.pages.size - 1).coerceAtLeast(0)
      interactionState.value = interactionState.value.copy(currentPage = newLast)
    }
  }

  fun shortcutsForPackage(packageName: String): List<AppShortcutAction> =
    uiState.value.installedApps.firstOrNull { it.packageName == packageName }?.shortcuts.orEmpty()

  fun isSystemApp(packageName: String): Boolean =
    uiState.value.installedApps.firstOrNull { it.packageName == packageName }?.isSystemApp ?: false

  class Factory(private val container: LauncherContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
      HomeViewModel(
        appContext = container.appContext,
        appRepository = container.appRepository,
        homeRepository = container.homeRepository,
        settingsRepository = container.settingsRepository,
        widgetRepository = container.widgetRepository,
        wallpaperManagerHelper = container.wallpaperManagerHelper,
        atAGlanceDataSource = container.atAGlanceDataSource,
        launchAppUseCase = container.launchAppUseCase,
        defaultLauncherManager = container.defaultLauncherManager,
      ) as T
  }
}
