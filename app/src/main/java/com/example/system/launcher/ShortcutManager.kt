package com.example.system.launcher

import android.content.Context
import android.content.pm.LauncherApps
import android.os.Build
import android.os.Process
import com.example.domain.model.AppShortcutAction

class ShortcutManager(private val context: Context) {

  fun queryShortcutsForPackage(packageName: String): List<AppShortcutAction> {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return emptyList()
    val launcherApps =
      context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps ?: return emptyList()
    if (!launcherApps.hasShortcutHostPermission()) return emptyList()

    return runCatching {
        val query =
          LauncherApps.ShortcutQuery().apply {
            setPackage(packageName)
            setQueryFlags(
              LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
            )
          }
        val infos = launcherApps.getShortcuts(query, Process.myUserHandle()).orEmpty()
        infos
          .filter { it.isEnabled }
          .take(5)
          .map { info ->
            AppShortcutAction(
              id = info.id,
              packageName = info.`package`,
              shortLabel = info.shortLabel?.toString().orEmpty().ifBlank { info.id },
              longLabel = info.longLabel?.toString().orEmpty().ifBlank {
                info.shortLabel?.toString().orEmpty()
              },
              isDynamic = info.isDynamic,
            )
          }
      }
      .getOrDefault(emptyList())
  }

  fun launchShortcut(shortcut: AppShortcutAction): Result<Unit> {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) {
      return Result.failure(UnsupportedOperationException("App shortcuts require Android 7.1+"))
    }
    val launcherApps =
      context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
        ?: return Result.failure(IllegalStateException("LauncherApps service unavailable"))
    if (!launcherApps.hasShortcutHostPermission()) {
      return Result.failure(
        SecurityException("Set M3 Launcher as default home app to launch app shortcuts")
      )
    }
    return runCatching {
      launcherApps.startShortcut(
        shortcut.packageName,
        shortcut.id,
        null,
        null,
        Process.myUserHandle(),
      )
    }
  }
}
