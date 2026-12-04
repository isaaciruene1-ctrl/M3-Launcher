package com.example.domain.repository

import com.example.domain.model.AppInfo
import com.example.domain.model.HomeItem
import com.example.domain.model.HomeLayout
import kotlinx.coroutines.flow.StateFlow

interface HomeRepository {
  val homeLayout: StateFlow<HomeLayout>

  suspend fun loadOrSeedLayout(installedApps: List<AppInfo>, gridColumns: Int, gridRows: Int)

  suspend fun reconcileWithInstalled(
    installedApps: List<AppInfo>,
    validWidgetIds: Set<Int>,
    gridColumns: Int,
    gridRows: Int,
  )

  suspend fun pinAppToHome(
    app: AppInfo,
    targetPage: Int,
    gridColumns: Int,
    gridRows: Int,
    toDock: Boolean = false,
  ): Result<Unit>

  suspend fun pinShortcutToHome(
    app: AppInfo,
    shortcutId: String,
    shortcutLabel: String,
    targetPage: Int,
    targetRow: Int?,
    targetCol: Int?,
    gridColumns: Int,
    gridRows: Int,
  ): Result<Unit>

  suspend fun addWidgetToHome(
    widgetItem: HomeItem.WidgetHomeItem,
    gridColumns: Int,
    gridRows: Int,
  ): Result<Unit>

  suspend fun moveItem(
    itemId: String,
    targetPage: Int,
    targetRow: Int,
    targetCol: Int,
    targetDock: Boolean,
    gridColumns: Int,
    gridRows: Int,
  )

  suspend fun createOrMergeFolder(
    draggedItemId: String,
    targetItemId: String,
    defaultFolderName: String = "Folder",
  )

  suspend fun renameFolder(folderId: String, newTitle: String)

  suspend fun removeAppFromFolder(
    folderId: String,
    appItemId: String,
    placeBackOnHome: Boolean,
    gridColumns: Int,
    gridRows: Int,
  )

  suspend fun removeItem(itemId: String)

  suspend fun addPage()

  suspend fun removeEmptyTrailingPage(pageIndex: Int)

  suspend fun resetLayout(installedApps: List<AppInfo>, gridColumns: Int, gridRows: Int)
}
