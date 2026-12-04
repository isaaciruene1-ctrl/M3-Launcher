package com.example.domain.usecase

import com.example.core.LauncherResult
import com.example.domain.model.AppCategory
import com.example.domain.model.AppInfo
import com.example.domain.repository.AppRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GetInstalledAppsUseCase(
  private val appRepository: AppRepository,
) {
  operator fun invoke(
    alphabetical: Boolean = true,
    category: AppCategory = AppCategory.ALL,
  ): Flow<LauncherResult<List<AppInfo>>> =
    appRepository.appsState.map { result ->
      when (result) {
        is LauncherResult.Loading -> result
        is LauncherResult.Error -> result
        is LauncherResult.Success -> {
          val filtered =
            if (category == AppCategory.ALL) result.data
            else result.data.filter { it.category == category }
          val sorted = sortApps(filtered, alphabetical)
          LauncherResult.Success(sorted)
        }
      }
    }

  companion object {
    fun sortApps(apps: List<AppInfo>, alphabetical: Boolean): List<AppInfo> =
      if (alphabetical) {
        apps.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
      } else {
        apps.sortedWith(
          compareBy<AppInfo> { it.isSystemApp }
            .thenBy(String.CASE_INSENSITIVE_ORDER) { it.label }
        )
      }
  }
}
