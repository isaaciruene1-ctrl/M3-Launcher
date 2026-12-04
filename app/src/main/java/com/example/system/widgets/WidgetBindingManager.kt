package com.example.system.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.os.Bundle

class WidgetBindingManager(
  private val widgetHost: LauncherWidgetHost,
) {

  sealed interface BindOutcome {
    data class Bound(val appWidgetId: Int, val providerInfo: AppWidgetProviderInfo) : BindOutcome
    data class NeedsPermission(val appWidgetId: Int, val bindIntent: Intent) : BindOutcome
    data class Failed(val reason: String) : BindOutcome
  }

  fun attemptBind(appWidgetId: Int, providerInfo: AppWidgetProviderInfo): BindOutcome {
    val manager =
      widgetHost.getRawAppWidgetManager()
        ?: run {
          widgetHost.deleteAppWidgetId(appWidgetId)
          return BindOutcome.Failed("AppWidgetManager unavailable on this device")
        }

    val bound =
      runCatching {
          manager.bindAppWidgetIdIfAllowed(appWidgetId, providerInfo.profile, providerInfo.provider, Bundle())
        }
        .recoverCatching {
          @Suppress("DEPRECATION")
          manager.bindAppWidgetIdIfAllowed(appWidgetId, providerInfo.provider)
        }
        .getOrDefault(false)

    return if (bound) {
      BindOutcome.Bound(appWidgetId = appWidgetId, providerInfo = providerInfo)
    } else {
      val bindIntent =
        Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
          putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
          putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, providerInfo.provider)
          putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, providerInfo.profile)
        }
      BindOutcome.NeedsPermission(appWidgetId = appWidgetId, bindIntent = bindIntent)
    }
  }
}
