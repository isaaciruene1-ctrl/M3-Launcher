package com.example.system.widgets

import android.app.Activity
import android.appwidget.AppWidgetProviderInfo

class WidgetConfigurationHandler(
  private val widgetHost: LauncherWidgetHost,
) {

  fun needsConfiguration(providerInfo: AppWidgetProviderInfo): Boolean =
    widgetHost.isConfigureRequired(providerInfo)

  fun launchConfiguration(
    activity: Activity,
    appWidgetId: Int,
    requestCode: Int,
  ): Result<Unit> =
    runCatching {
      widgetHost.getRawAppWidgetHost().startAppWidgetConfigureActivityForResult(
        activity,
        appWidgetId,
        0,
        requestCode,
        null,
      )
    }
}
