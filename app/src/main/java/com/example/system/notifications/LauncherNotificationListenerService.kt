package com.example.system.notifications

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object NotificationBadgeStore {
  private val _activePackages = MutableStateFlow<Set<String>>(emptySet())
  val activePackages: StateFlow<Set<String>> = _activePackages.asStateFlow()

  fun updateFromActiveNotifications(notifications: Array<StatusBarNotification>?, selfPackage: String) {
    val packages =
      notifications
        ?.asSequence()
        ?.filter { sbn -> !sbn.isOngoing && sbn.packageName != selfPackage }
        ?.map { it.packageName }
        ?.toSet()
        ?: emptySet()
    _activePackages.value = packages
  }

  fun onPosted(packageName: String?, isOngoing: Boolean, selfPackage: String) {
    if (packageName.isNullOrBlank() || isOngoing || packageName == selfPackage) return
    _activePackages.value = _activePackages.value + packageName
  }

  fun clear() {
    _activePackages.value = emptySet()
  }

  fun isNotificationAccessGranted(context: Context): Boolean =
    runCatching {
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
      }
      .getOrDefault(false)

  fun createNotificationAccessSettingsIntent(): Intent =
    Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}

class LauncherNotificationListenerService : NotificationListenerService() {

  override fun onListenerConnected() {
    super.onListenerConnected()
    refreshActive()
  }

  override fun onNotificationPosted(sbn: StatusBarNotification?) {
    super.onNotificationPosted(sbn)
    refreshActive()
    NotificationBadgeStore.onPosted(
      packageName = sbn?.packageName,
      isOngoing = sbn?.isOngoing == true,
      selfPackage = packageName,
    )
  }

  override fun onNotificationRemoved(sbn: StatusBarNotification?) {
    super.onNotificationRemoved(sbn)
    refreshActive()
  }

  override fun onListenerDisconnected() {
    super.onListenerDisconnected()
    NotificationBadgeStore.clear()
  }

  private fun refreshActive() {
    val active = runCatching { activeNotifications }.getOrNull()
    NotificationBadgeStore.updateFromActiveNotifications(active, packageName)
  }
}
