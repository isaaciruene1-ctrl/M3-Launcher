package com.example.domain.repository

import android.graphics.Bitmap
import com.example.core.LauncherResult
import com.example.domain.model.AppInfo
import com.example.domain.model.AppShortcutAction
import kotlinx.coroutines.flow.StateFlow

interface AppRepository {
  val appsState: StateFlow<LauncherResult<List<AppInfo>>>

  suspend fun refreshApps(forceReload: Boolean = false)

  suspend fun getAppIcon(componentKey: String): Bitmap?

  suspend fun getThemedGlyph(componentKey: String): Bitmap?

  suspend fun launchApp(componentKey: String): Result<Unit>

  suspend fun launchShortcut(shortcut: AppShortcutAction): Result<Unit>

  fun openAppInfo(packageName: String): Result<Unit>

  fun requestUninstall(packageName: String): Result<Unit>
}
