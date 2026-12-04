package com.example.system.widgets

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.Log
import com.example.core.LauncherConstants
import com.example.domain.model.WidgetProviderSummary
import kotlin.math.ceil

class LauncherWidgetHost(private val context: Context) {

  private val appContext: Context = context.applicationContext
  private val appWidgetManager: AppWidgetManager? =
    runCatching { AppWidgetManager.getInstance(appContext) }.getOrNull()

  private val appWidgetHost: AppWidgetHost =
    object : AppWidgetHost(appContext, LauncherConstants.APP_WIDGET_HOST_ID) {
      override fun onCreateView(
        context: Context,
        appWidgetId: Int,
        appWidget: AppWidgetProviderInfo?,
      ): AppWidgetHostView = LauncherWidgetHostView(context)
    }

  @Volatile
  private var isListening: Boolean = false

  fun startListening() {
    if (isListening) return
    runCatching {
        appWidgetHost.startListening()
        isListening = true
      }
      .onFailure { Log.w(TAG, "Unable to start AppWidgetHost listening", it) }
  }

  fun stopListening() {
    if (!isListening) return
    runCatching {
        appWidgetHost.stopListening()
        isListening = false
      }
      .onFailure { Log.w(TAG, "Unable to stop AppWidgetHost listening", it) }
  }

  fun allocateAppWidgetId(): Int? =
    runCatching { appWidgetHost.allocateAppWidgetId() }
      .onFailure { Log.e(TAG, "Failed to allocate appWidgetId", it) }
      .getOrNull()

  fun deleteAppWidgetId(appWidgetId: Int) {
    if (appWidgetId < 0) return
    runCatching { appWidgetHost.deleteAppWidgetId(appWidgetId) }
      .onFailure { Log.w(TAG, "Failed to delete appWidgetId=$appWidgetId", it) }
  }

  fun getAppWidgetInfo(appWidgetId: Int): AppWidgetProviderInfo? {
    if (appWidgetId < 0) return null
    return runCatching { appWidgetManager?.getAppWidgetInfo(appWidgetId) }.getOrNull()
  }

  fun isWidgetIdValid(appWidgetId: Int): Boolean = getAppWidgetInfo(appWidgetId) != null

  fun createHostView(context: Context, appWidgetId: Int): AppWidgetHostView? {
    val info = getAppWidgetInfo(appWidgetId) ?: return null
    return runCatching {
        val view = appWidgetHost.createView(context, appWidgetId, info)
        view.setAppWidget(appWidgetId, info)
        view
      }
      .onFailure { Log.e(TAG, "Failed to create AppWidgetHostView for id=$appWidgetId", it) }
      .getOrNull()
  }

  fun getRawAppWidgetHost(): AppWidgetHost = appWidgetHost

  fun getRawAppWidgetManager(): AppWidgetManager? = appWidgetManager

  fun getInstalledProviders(): List<WidgetProviderSummary> {
    val manager = appWidgetManager ?: return emptyList()
    val pm = appContext.packageManager
    val providers = runCatching { manager.installedProviders }.getOrDefault(emptyList())
    return providers
      .mapNotNull { info ->
        val component = info.provider ?: return@mapNotNull null
        val label =
          runCatching { info.loadLabel(pm) }.getOrNull()?.trim()?.takeIf { it.isNotEmpty() }
            ?: component.shortClassName
        val appName =
          runCatching {
              val ai = pm.getApplicationInfo(component.packageName, 0)
              pm.getApplicationLabel(ai).toString()
            }
            .getOrDefault(component.packageName)

        val minWidthDp = info.minWidth.coerceAtLeast(40)
        val minHeightDp = info.minHeight.coerceAtLeast(40)
        val minCols = ceil(minWidthDp / 74.0).toInt().coerceIn(1, 4)
        val minRows = ceil(minHeightDp / 74.0).toInt().coerceIn(1, 4)

        WidgetProviderSummary(
          providerPackage = component.packageName,
          providerClass = component.className,
          label = label,
          appName = appName,
          minWidthDp = minWidthDp,
          minHeightDp = minHeightDp,
          minColSpan = minCols,
          minRowSpan = minRows,
          hasConfigureActivity = info.configure != null,
        )
      }
      .sortedWith(
        compareBy<WidgetProviderSummary, String>(String.CASE_INSENSITIVE_ORDER) { it.appName }
          .thenBy(String.CASE_INSENSITIVE_ORDER) { it.label }
      )
  }

  fun loadProviderPreview(providerPackage: String, providerClass: String): Drawable? {
    val manager = appWidgetManager ?: return null
    val component = ComponentName(providerPackage, providerClass)
    val info =
      runCatching {
          manager.installedProviders.firstOrNull { it.provider == component }
        }
        .getOrNull() ?: return null
    val density = appContext.resources.displayMetrics.densityDpi
    return runCatching { info.loadPreviewImage(appContext, density) }
      .getOrNull()
      ?: runCatching { info.loadIcon(appContext, density) }.getOrNull()
  }

  fun loadAppIconForPackage(packageName: String): Drawable? =
    runCatching { appContext.packageManager.getApplicationIcon(packageName) }.getOrNull()

  fun findProviderInfo(providerPackage: String, providerClass: String): AppWidgetProviderInfo? {
    val manager = appWidgetManager ?: return null
    val target = ComponentName(providerPackage, providerClass)
    return runCatching { manager.installedProviders.firstOrNull { it.provider == target } }
      .getOrNull()
  }

  fun isConfigureRequired(info: AppWidgetProviderInfo): Boolean {
    if (info.configure == null) return false
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      val optionalFlag = AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL
      if ((info.widgetFeatures and optionalFlag) != 0) {
        return false
      }
    }
    return true
  }

  companion object {
    private const val TAG = "LauncherWidgetHost"
  }
}
