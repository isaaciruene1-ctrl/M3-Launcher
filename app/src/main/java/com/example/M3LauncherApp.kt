package com.example

import android.app.Application
import com.example.data.local.AppUsageStore
import com.example.data.local.HomeLayoutStorage
import com.example.data.local.LauncherDataStore
import com.example.data.repository.AppRepositoryImpl
import com.example.data.repository.HomeRepositoryImpl
import com.example.data.repository.SettingsRepositoryImpl
import com.example.data.repository.WidgetRepositoryImpl
import com.example.domain.usecase.GetInstalledAppsUseCase
import com.example.domain.usecase.LaunchAppUseCase
import com.example.domain.usecase.PinAppUseCase
import com.example.domain.usecase.SearchAppsUseCase
import com.example.system.ataglance.AtAGlanceDataSource
import com.example.system.launcher.DefaultLauncherManager
import com.example.system.launcher.ShortcutManager
import com.example.system.packages.PackageManagerDataSource
import com.example.system.wallpaper.WallpaperManagerHelper
import com.example.system.widgets.LauncherWidgetHost
import com.example.system.widgets.WidgetBindingManager
import com.example.system.widgets.WidgetConfigurationHandler

class LauncherContainer(application: Application) {
  val appContext = application.applicationContext
  val dataStore = LauncherDataStore(application)
  val appUsageStore = AppUsageStore(application)
  val layoutStorage = HomeLayoutStorage(application)
  val defaultLauncherManager = DefaultLauncherManager(application)
  val atAGlanceDataSource = AtAGlanceDataSource(application)
  val shortcutManager = ShortcutManager(application)
  val packageManagerDataSource = PackageManagerDataSource(application, shortcutManager)
  val widgetHost = LauncherWidgetHost(application)
  val widgetBindingManager = WidgetBindingManager(widgetHost)
  val widgetConfigurationHandler = WidgetConfigurationHandler(widgetHost)
  val wallpaperManagerHelper = WallpaperManagerHelper(application)

  val appRepository = AppRepositoryImpl(packageManagerDataSource, shortcutManager)
  val settingsRepository = SettingsRepositoryImpl(dataStore)
  val homeRepository = HomeRepositoryImpl(layoutStorage, dataStore)
  val widgetRepository = WidgetRepositoryImpl(widgetHost, homeRepository)

  val getInstalledAppsUseCase = GetInstalledAppsUseCase(appRepository)
  val searchAppsUseCase = SearchAppsUseCase()
  val launchAppUseCase = LaunchAppUseCase(appRepository, appUsageStore)
  val pinAppUseCase = PinAppUseCase(homeRepository)
}

class M3LauncherApp : Application() {
  val container: LauncherContainer by lazy { LauncherContainer(this) }
}
