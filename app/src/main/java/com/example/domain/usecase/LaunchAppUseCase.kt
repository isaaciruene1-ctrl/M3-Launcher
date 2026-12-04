package com.example.domain.usecase

import com.example.data.local.AppUsageStore
import com.example.domain.model.AppShortcutAction
import com.example.domain.repository.AppRepository

class LaunchAppUseCase(
  private val appRepository: AppRepository,
  private val appUsageStore: AppUsageStore? = null,
) {
  suspend fun launchApp(componentKey: String): Result<Unit> =
    appRepository.launchApp(componentKey).onSuccess {
      appUsageStore?.recordLaunch(componentKey)
    }

  suspend fun launchShortcut(shortcut: AppShortcutAction): Result<Unit> =
    appRepository.launchShortcut(shortcut)
}
