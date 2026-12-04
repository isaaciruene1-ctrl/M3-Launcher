package com.example.data.repository

import android.graphics.Bitmap
import com.example.core.LauncherResult
import com.example.domain.model.AppInfo
import com.example.domain.model.AppShortcutAction
import com.example.domain.repository.AppRepository
import com.example.system.launcher.ShortcutManager
import com.example.system.packages.PackageManagerDataSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class AppRepositoryImpl(
  private val dataSource: PackageManagerDataSource,
  private val shortcutManager: ShortcutManager,
) : AppRepository {

  private val _appsState = MutableStateFlow<LauncherResult<List<AppInfo>>>(LauncherResult.Loading)
  override val appsState: StateFlow<LauncherResult<List<AppInfo>>> = _appsState.asStateFlow()

  private val refreshMutex = Mutex()
  private var hasLoadedOnce = false

  override suspend fun refreshApps(forceReload: Boolean) {
    refreshMutex.withLock {
      if (hasLoadedOnce && !forceReload && _appsState.value is LauncherResult.Success) {
        return
      }
      if (!hasLoadedOnce) {
        _appsState.value = LauncherResult.Loading
      }
      runCatching { dataSource.queryInstalledApps() }
        .onSuccess { apps ->
          hasLoadedOnce = true
          _appsState.value = LauncherResult.Success(apps)
        }
        .onFailure { throwable ->
          if (!hasLoadedOnce) {
            _appsState.value =
              LauncherResult.Error(
                message = throwable.message ?: "Unable to load installed applications",
                cause = throwable,
              )
          }
        }
    }
  }

  fun onPackageBroadcast(packageName: String?) {
    if (!packageName.isNullOrBlank()) {
      dataSource.clearIconCacheForPackage(packageName)
    }
  }

  override suspend fun getAppIcon(componentKey: String): Bitmap? =
    dataSource.loadIcon(componentKey)

  override suspend fun getThemedGlyph(componentKey: String): Bitmap? =
    dataSource.loadThemedGlyph(componentKey)

  override suspend fun launchApp(componentKey: String): Result<Unit> {
    val result = dataSource.launchApp(componentKey)
    if (result.isFailure) {
      refreshApps(forceReload = true)
    }
    return result
  }

  override suspend fun launchShortcut(shortcut: AppShortcutAction): Result<Unit> =
    shortcutManager.launchShortcut(shortcut)

  override fun openAppInfo(packageName: String): Result<Unit> =
    dataSource.openAppInfo(packageName)

  override fun requestUninstall(packageName: String): Result<Unit> =
    dataSource.requestUninstall(packageName)
}
