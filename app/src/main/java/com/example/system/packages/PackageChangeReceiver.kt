package com.example.system.packages

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat

class PackageChangeReceiver(
  private val onPackageChanged: (packageName: String?, action: String) -> Unit,
) : BroadcastReceiver() {

  override fun onReceive(context: Context?, intent: Intent?) {
    val action = intent?.action ?: return
    if (action !in SUPPORTED_ACTIONS) return
    val packageName = intent.data?.schemeSpecificPart
    onPackageChanged(packageName, action)
  }

  fun register(context: Context) {
    val filter =
      IntentFilter().apply {
        addAction(Intent.ACTION_PACKAGE_ADDED)
        addAction(Intent.ACTION_PACKAGE_REMOVED)
        addAction(Intent.ACTION_PACKAGE_REPLACED)
        addAction(Intent.ACTION_PACKAGE_CHANGED)
        addDataScheme("package")
      }
    ContextCompat.registerReceiver(context, this, filter, ContextCompat.RECEIVER_EXPORTED)
  }

  fun safeUnregister(context: Context) {
    runCatching { context.unregisterReceiver(this) }
  }

  companion object {
    private val SUPPORTED_ACTIONS =
      setOf(
        Intent.ACTION_PACKAGE_ADDED,
        Intent.ACTION_PACKAGE_REMOVED,
        Intent.ACTION_PACKAGE_REPLACED,
        Intent.ACTION_PACKAGE_CHANGED,
      )
  }
}
