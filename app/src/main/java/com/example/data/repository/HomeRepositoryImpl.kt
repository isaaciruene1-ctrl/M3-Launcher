package com.example.data.repository

import com.example.core.LauncherConstants
import com.example.data.local.HomeLayoutStorage
import com.example.data.local.LauncherDataStore
import com.example.domain.model.AppInfo
import com.example.domain.model.HomeItem
import com.example.domain.model.HomeLayout
import com.example.domain.model.HomePage
import com.example.domain.repository.HomeRepository
import com.example.domain.usecase.GridLayoutCalculator
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class HomeRepositoryImpl(
  private val storage: HomeLayoutStorage,
  private val dataStore: LauncherDataStore,
) : HomeRepository {

  private val _homeLayout = MutableStateFlow(HomeLayout())
  override val homeLayout: StateFlow<HomeLayout> = _homeLayout.asStateFlow()

  private val mutex = Mutex()
  private var loadedFromDisk = false

  override suspend fun loadOrSeedLayout(
    installedApps: List<AppInfo>,
    gridColumns: Int,
    gridRows: Int,
  ) {
    mutex.withLock {
      val migrated = dataStore.migrateIfNeeded()
      if (!loadedFromDisk) {
        val rawPersisted = storage.readLayout()
        val persisted =
          if (migrated && rawPersisted != null && rawPersisted.dockItems.isNotEmpty()) {
            val demoted =
              rawPersisted.dockItems.mapNotNull { item ->
                when (item) {
                  is HomeItem.AppShortcutItem -> item.copy(isDock = false, row = 0, col = 0)
                  is HomeItem.FolderItem -> item.copy(isDock = false, row = 0, col = 0)
                  is HomeItem.WidgetHomeItem -> null
                }
              }
            val updatedPages =
              rawPersisted.pages.ifEmpty { listOf(HomePage(index = 0)) }.toMutableList()
            updatedPages[0] = updatedPages[0].copy(items = updatedPages[0].items + demoted)
            rawPersisted.copy(pages = updatedPages, dockItems = emptyList())
          } else {
            rawPersisted
          }
        val hasSeeded = dataStore.hasSeededHomeFlow.first()
        val initial =
          when {
            persisted != null -> persisted
            !hasSeeded && installedApps.isNotEmpty() -> {
              dataStore.markHomeSeeded(true)
              GridLayoutCalculator.createDefaultSeedLayout(installedApps, gridColumns, gridRows)
            }
            else -> HomeLayout()
          }
        val repaired =
          if (installedApps.isNotEmpty()) {
            GridLayoutCalculator.validateAndRepairLayout(
              layout = initial,
              installedAppKeys = installedApps.map { it.componentKey }.toSet(),
              validWidgetIds = null,
              gridColumns = gridColumns,
              gridRows = gridRows,
              dockCapacity = gridColumns,
            )
          } else {
            initial
          }
        _homeLayout.value = repaired
        storage.writeLayout(repaired)
        loadedFromDisk = true
      }
    }
  }

  override suspend fun reconcileWithInstalled(
    installedApps: List<AppInfo>,
    validWidgetIds: Set<Int>,
    gridColumns: Int,
    gridRows: Int,
  ) {
    mutex.withLock {
      if (!loadedFromDisk) {
        val persisted = storage.readLayout()
        if (persisted != null) {
          _homeLayout.value = persisted
          loadedFromDisk = true
        }
      }
      val hasSeeded = dataStore.hasSeededHomeFlow.first()
      val base =
        if (!hasSeeded && _homeLayout.value.pages.all { it.items.isEmpty() } &&
          _homeLayout.value.dockItems.isEmpty() && installedApps.isNotEmpty()
        ) {
          dataStore.markHomeSeeded(true)
          GridLayoutCalculator.createDefaultSeedLayout(installedApps, gridColumns, gridRows)
        } else {
          _homeLayout.value
        }

      val repaired =
        GridLayoutCalculator.validateAndRepairLayout(
          layout = base,
          installedAppKeys = installedApps.map { it.componentKey }.toSet(),
          validWidgetIds = validWidgetIds,
          gridColumns = gridColumns,
          gridRows = gridRows,
          dockCapacity = gridColumns,
        )
      if (repaired != _homeLayout.value) {
        _homeLayout.value = repaired
        storage.writeLayout(repaired)
      }
    }
  }

  override suspend fun pinAppToHome(
    app: AppInfo,
    targetPage: Int,
    gridColumns: Int,
    gridRows: Int,
    toDock: Boolean,
  ): Result<Unit> =
    mutex.withLock {
      val current = _homeLayout.value
      if (GridLayoutCalculator.containsComponent(current, app.componentKey)) {
        return@withLock Result.failure(
          IllegalStateException("${app.label} is already on your home screen")
        )
      }

      if (toDock) {
        val freeCol =
          GridLayoutCalculator.findFirstFreeDockSlot(current.dockItems, gridColumns)
            ?: return@withLock Result.failure(IllegalStateException("Dock is full"))
        val newItem =
          HomeItem.AppShortcutItem(
            id = "dock_${UUID.randomUUID()}",
            componentKey = app.componentKey,
            packageName = app.packageName,
            activityName = app.activityName,
            label = app.label,
            page = 0,
            row = 0,
            col = freeCol,
            isDock = true,
          )
        val updated = current.copy(dockItems = current.dockItems + newItem)
        _homeLayout.value = updated
        storage.writeLayout(updated)
        return@withLock Result.success(Unit)
      }

      val pages = current.pages.toMutableList()
      var placed = false
      val startIdx = targetPage.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
      for (idx in startIdx until pages.size) {
        val page = pages[idx]
        val freeCell =
          GridLayoutCalculator.findFirstFreeCell(
            items = page.items,
            colSpan = 1,
            rowSpan = 1,
            gridColumns = gridColumns,
            gridRows = gridRows,
          )
        if (freeCell != null) {
          val item =
            HomeItem.AppShortcutItem(
              id = "app_${UUID.randomUUID()}",
              componentKey = app.componentKey,
              packageName = app.packageName,
              activityName = app.activityName,
              label = app.label,
              page = idx,
              row = freeCell.row,
              col = freeCell.col,
              isDock = false,
            )
          pages[idx] = page.copy(items = page.items + item)
          placed = true
          break
        }
      }

      if (!placed) {
        if (pages.size >= LauncherConstants.MAX_HOME_PAGES) {
          return@withLock Result.failure(IllegalStateException("Home pages are full"))
        }
        val newPageIndex = pages.size
        val item =
          HomeItem.AppShortcutItem(
            id = "app_${UUID.randomUUID()}",
            componentKey = app.componentKey,
            packageName = app.packageName,
            activityName = app.activityName,
            label = app.label,
            page = newPageIndex,
            row = 0,
            col = 0,
            isDock = false,
          )
        pages.add(HomePage(index = newPageIndex, items = listOf(item)))
      }

      val updated = current.copy(pages = pages)
      _homeLayout.value = updated
      storage.writeLayout(updated)
      Result.success(Unit)
    }

  override suspend fun pinShortcutToHome(
    app: AppInfo,
    shortcutId: String,
    shortcutLabel: String,
    targetPage: Int,
    targetRow: Int?,
    targetCol: Int?,
    gridColumns: Int,
    gridRows: Int,
  ): Result<Unit> =
    mutex.withLock {
      val current = _homeLayout.value
      val pages = current.pages.toMutableList()
      if (pages.isEmpty()) pages.add(HomePage(index = 0))
      val safePage = targetPage.coerceIn(0, pages.lastIndex)

      var placedPage = safePage
      var placedCell: GridLayoutCalculator.GridCell? = null

      if (targetRow != null && targetCol != null) {
        val clampedRow = targetRow.coerceIn(0, (gridRows - 1).coerceAtLeast(0))
        val clampedCol = targetCol.coerceIn(0, (gridColumns - 1).coerceAtLeast(0))
        if (
          GridLayoutCalculator.isCellRangeFree(
            items = pages[safePage].items,
            row = clampedRow,
            col = clampedCol,
            colSpan = 1,
            rowSpan = 1,
            gridColumns = gridColumns,
            gridRows = gridRows,
          )
        ) {
          placedCell = GridLayoutCalculator.GridCell(clampedRow, clampedCol)
        }
      }

      if (placedCell == null) {
        for (idx in safePage until pages.size) {
          val free =
            GridLayoutCalculator.findFirstFreeCell(
              items = pages[idx].items,
              colSpan = 1,
              rowSpan = 1,
              gridColumns = gridColumns,
              gridRows = gridRows,
            )
          if (free != null) {
            placedPage = idx
            placedCell = free
            break
          }
        }
      }

      if (placedCell == null) {
        if (pages.size >= LauncherConstants.MAX_HOME_PAGES) {
          return@withLock Result.failure(IllegalStateException("Home pages are full"))
        }
        placedPage = pages.size
        placedCell = GridLayoutCalculator.GridCell(0, 0)
        pages.add(HomePage(index = placedPage))
      }

      val shortcutItem =
        HomeItem.AppShortcutItem(
          id = "shortcut_${UUID.randomUUID()}",
          componentKey = app.componentKey,
          packageName = app.packageName,
          activityName = app.activityName,
          label = shortcutLabel,
          page = placedPage,
          row = placedCell.row,
          col = placedCell.col,
          isDock = false,
          shortcutId = shortcutId,
        )
      pages[placedPage] = pages[placedPage].copy(items = pages[placedPage].items + shortcutItem)
      val updated = current.copy(pages = pages)
      _homeLayout.value = updated
      storage.writeLayout(updated)
      Result.success(Unit)
    }

  override suspend fun addWidgetToHome(
    widgetItem: HomeItem.WidgetHomeItem,
    gridColumns: Int,
    gridRows: Int,
  ): Result<Unit> =
    mutex.withLock {
      val current = _homeLayout.value
      val pages = current.pages.toMutableList()
      val spanCols = widgetItem.colSpan.coerceIn(1, gridColumns)
      val spanRows = widgetItem.rowSpan.coerceIn(1, gridRows)
      val startIdx = widgetItem.page.coerceIn(0, (pages.size - 1).coerceAtLeast(0))

      var placed = false
      for (idx in startIdx until pages.size) {
        val page = pages[idx]
        val freeCell =
          GridLayoutCalculator.findFirstFreeCell(
            items = page.items,
            colSpan = spanCols,
            rowSpan = spanRows,
            gridColumns = gridColumns,
            gridRows = gridRows,
          )
        if (freeCell != null) {
          val placedWidget =
            widgetItem.copy(
              page = idx,
              row = freeCell.row,
              col = freeCell.col,
              colSpan = spanCols,
              rowSpan = spanRows,
            )
          pages[idx] = page.copy(items = page.items + placedWidget)
          placed = true
          break
        }
      }

      if (!placed) {
        if (pages.size >= LauncherConstants.MAX_HOME_PAGES) {
          return@withLock Result.failure(IllegalStateException("No space available for widget"))
        }
        val newPageIdx = pages.size
        val placedWidget =
          widgetItem.copy(
            page = newPageIdx,
            row = 0,
            col = 0,
            colSpan = spanCols,
            rowSpan = spanRows,
          )
        pages.add(HomePage(index = newPageIdx, items = listOf(placedWidget)))
      }

      val updated = current.copy(pages = pages)
      _homeLayout.value = updated
      storage.writeLayout(updated)
      Result.success(Unit)
    }

  override suspend fun moveItem(
    itemId: String,
    targetPage: Int,
    targetRow: Int,
    targetCol: Int,
    targetDock: Boolean,
    gridColumns: Int,
    gridRows: Int,
  ) {
    mutex.withLock {
      val current = _homeLayout.value
      val found = findItemById(current, itemId) ?: return
      if (targetDock && found is HomeItem.WidgetHomeItem) return

      val withoutSource = removeItemInternal(current, itemId)
      if (targetDock) {
        val clampedCol = targetCol.coerceIn(0, (gridColumns - 1).coerceAtLeast(0))
        val existingAtTarget = withoutSource.dockItems.firstOrNull { it.col == clampedCol }
        val updatedDock =
          if (existingAtTarget != null) {
            // Swap existing dock item to old position if possible
            val swapped =
              when (existingAtTarget) {
                is HomeItem.AppShortcutItem ->
                  existingAtTarget.copy(
                    page = found.page,
                    row = found.row,
                    col = found.col,
                    isDock = found.isDock,
                  )
                is HomeItem.FolderItem ->
                  existingAtTarget.copy(
                    page = found.page,
                    row = found.row,
                    col = found.col,
                    isDock = found.isDock,
                  )
                is HomeItem.WidgetHomeItem -> existingAtTarget
              }
            val moving =
              when (found) {
                is HomeItem.AppShortcutItem ->
                  found.copy(page = 0, row = 0, col = clampedCol, isDock = true)
                is HomeItem.FolderItem ->
                  found.copy(page = 0, row = 0, col = clampedCol, isDock = true)
                is HomeItem.WidgetHomeItem -> return
              }
            val dockAfter = withoutSource.dockItems.filterNot { it.id == existingAtTarget.id } + moving
            if (found.isDock) {
              withoutSource.copy(dockItems = dockAfter + swapped)
            } else {
              val pages = withoutSource.pages.toMutableList()
              val pIdx = found.page.coerceIn(0, pages.lastIndex)
              pages[pIdx] = pages[pIdx].copy(items = pages[pIdx].items + swapped)
              withoutSource.copy(pages = pages, dockItems = dockAfter)
            }
          } else {
            val moving =
              when (found) {
                is HomeItem.AppShortcutItem ->
                  found.copy(page = 0, row = 0, col = clampedCol, isDock = true)
                is HomeItem.FolderItem ->
                  found.copy(page = 0, row = 0, col = clampedCol, isDock = true)
                is HomeItem.WidgetHomeItem -> return
              }
            withoutSource.copy(dockItems = withoutSource.dockItems + moving)
          }
        _homeLayout.value = updatedDock
        storage.writeLayout(updatedDock)
        return
      }

      val pages = withoutSource.pages.toMutableList()
      val safePage = targetPage.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
      val pageItems = pages[safePage].items
      val clampedRow = targetRow.coerceIn(0, (gridRows - found.rowSpan).coerceAtLeast(0))
      val clampedCol = targetCol.coerceIn(0, (gridColumns - found.colSpan).coerceAtLeast(0))

      val free =
        GridLayoutCalculator.isCellRangeFree(
          items = pageItems,
          row = clampedRow,
          col = clampedCol,
          colSpan = found.colSpan,
          rowSpan = found.rowSpan,
          gridColumns = gridColumns,
          gridRows = gridRows,
        )

      val updatedLayout =
        if (free) {
          val moved = withNewPosition(found, safePage, clampedRow, clampedCol, isDock = false)
          pages[safePage] = pages[safePage].copy(items = pageItems + moved)
          withoutSource.copy(pages = pages)
        } else {
          // If 1x1 onto another 1x1 on same/other page, swap!
          val occupant =
            pageItems.firstOrNull {
              clampedRow in it.row until (it.row + it.rowSpan) &&
                clampedCol in it.col until (it.col + it.colSpan)
            }
          if (occupant != null && found.colSpan == 1 && found.rowSpan == 1 && occupant.colSpan == 1 && occupant.rowSpan == 1) {
            val moved = withNewPosition(found, safePage, clampedRow, clampedCol, isDock = false)
            val swapped = withNewPosition(occupant, found.page, found.row, found.col, isDock = found.isDock)
            val cleanedTarget = pageItems.filterNot { it.id == occupant.id } + moved
            pages[safePage] = pages[safePage].copy(items = cleanedTarget)
            if (found.isDock) {
              withoutSource.copy(pages = pages, dockItems = withoutSource.dockItems + swapped)
            } else {
              val srcPageIdx = found.page.coerceIn(0, pages.lastIndex)
              pages[srcPageIdx] = pages[srcPageIdx].copy(items = pages[srcPageIdx].items + swapped)
              withoutSource.copy(pages = pages)
            }
          } else {
            val fallbackCell =
              GridLayoutCalculator.findFirstFreeCell(
                items = pageItems,
                colSpan = found.colSpan,
                rowSpan = found.rowSpan,
                gridColumns = gridColumns,
                gridRows = gridRows,
              ) ?: return
            val moved = withNewPosition(found, safePage, fallbackCell.row, fallbackCell.col, isDock = false)
            pages[safePage] = pages[safePage].copy(items = pageItems + moved)
            withoutSource.copy(pages = pages)
          }
        }
      _homeLayout.value = updatedLayout
      storage.writeLayout(updatedLayout)
    }
  }

  override suspend fun createOrMergeFolder(
    draggedItemId: String,
    targetItemId: String,
    defaultFolderName: String,
  ) {
    mutex.withLock {
      if (draggedItemId == targetItemId) return
      val current = _homeLayout.value
      val dragged = findItemById(current, draggedItemId) as? HomeItem.AppShortcutItem ?: return
      val target = findItemById(current, targetItemId) ?: return
      if (target is HomeItem.WidgetHomeItem) return

      val withoutDragged = removeItemInternal(current, draggedItemId)
      val folder =
        when (target) {
          is HomeItem.AppShortcutItem ->
            HomeItem.FolderItem(
              id = "folder_${UUID.randomUUID()}",
              title = defaultFolderName,
              items = listOf(target.copy(isDock = false), dragged.copy(isDock = false)),
              page = target.page,
              row = target.row,
              col = target.col,
              isDock = target.isDock,
            )
          is HomeItem.FolderItem ->
            target.copy(items = target.items + dragged.copy(isDock = false))
          is HomeItem.WidgetHomeItem -> return
        }

      val updated = replaceItemInternal(withoutDragged, targetItemId, folder)
      _homeLayout.value = updated
      storage.writeLayout(updated)
    }
  }

  override suspend fun renameFolder(folderId: String, newTitle: String) {
    mutex.withLock {
      val cleanTitle = newTitle.trim().ifEmpty { "Folder" }
      val current = _homeLayout.value
      val target = findItemById(current, folderId) as? HomeItem.FolderItem ?: return
      val updated = replaceItemInternal(current, folderId, target.copy(title = cleanTitle))
      _homeLayout.value = updated
      storage.writeLayout(updated)
    }
  }

  override suspend fun removeAppFromFolder(
    folderId: String,
    appItemId: String,
    placeBackOnHome: Boolean,
    gridColumns: Int,
    gridRows: Int,
  ) {
    mutex.withLock {
      val current = _homeLayout.value
      val folder = findItemById(current, folderId) as? HomeItem.FolderItem ?: return
      val removedApp = folder.items.firstOrNull { it.id == appItemId } ?: return
      val remainingChildren = folder.items.filterNot { it.id == appItemId }

      var updated =
        when {
          remainingChildren.isEmpty() -> removeItemInternal(current, folderId)
          remainingChildren.size == 1 -> {
            val sole =
              remainingChildren.first().copy(
                page = folder.page,
                row = folder.row,
                col = folder.col,
                isDock = folder.isDock,
              )
            replaceItemInternal(current, folderId, sole)
          }
          else -> replaceItemInternal(current, folderId, folder.copy(items = remainingChildren))
        }

      if (placeBackOnHome) {
        val pages = updated.pages.toMutableList()
        val pIdx = folder.page.coerceIn(0, pages.lastIndex)
        val freeCell =
          GridLayoutCalculator.findFirstFreeCell(
            items = pages[pIdx].items,
            colSpan = 1,
            rowSpan = 1,
            gridColumns = gridColumns,
            gridRows = gridRows,
          )
        if (freeCell != null) {
          val placed =
            removedApp.copy(
              page = pIdx,
              row = freeCell.row,
              col = freeCell.col,
              isDock = false,
            )
          pages[pIdx] = pages[pIdx].copy(items = pages[pIdx].items + placed)
          updated = updated.copy(pages = pages)
        }
      }

      _homeLayout.value = updated
      storage.writeLayout(updated)
    }
  }

  override suspend fun removeItem(itemId: String) {
    mutex.withLock {
      val updated = removeItemInternal(_homeLayout.value, itemId)
      _homeLayout.value = updated
      storage.writeLayout(updated)
    }
  }

  override suspend fun addPage() {
    mutex.withLock {
      val current = _homeLayout.value
      if (current.pages.size >= LauncherConstants.MAX_HOME_PAGES) return
      val nextIndex = current.pages.size
      val updated = current.copy(pages = current.pages + HomePage(index = nextIndex))
      _homeLayout.value = updated
      storage.writeLayout(updated)
    }
  }

  override suspend fun removeEmptyTrailingPage(pageIndex: Int) {
    mutex.withLock {
      val current = _homeLayout.value
      if (current.pages.size <= 1 || pageIndex != current.pages.lastIndex) return
      val target = current.pages[pageIndex]
      if (target.items.isNotEmpty()) return
      val updated = current.copy(pages = current.pages.dropLast(1))
      _homeLayout.value = updated
      storage.writeLayout(updated)
    }
  }

  override suspend fun resetLayout(
    installedApps: List<AppInfo>,
    gridColumns: Int,
    gridRows: Int,
  ) {
    mutex.withLock {
      val seeded = GridLayoutCalculator.createDefaultSeedLayout(installedApps, gridColumns, gridRows)
      dataStore.markHomeSeeded(true)
      _homeLayout.value = seeded
      storage.writeLayout(seeded)
    }
  }

  private fun findItemById(layout: HomeLayout, id: String): HomeItem? =
    layout.dockItems.firstOrNull { it.id == id }
      ?: layout.pages.firstNotNullOfOrNull { page -> page.items.firstOrNull { it.id == id } }

  private fun removeItemInternal(layout: HomeLayout, id: String): HomeLayout =
    layout.copy(
      dockItems = layout.dockItems.filterNot { it.id == id },
      pages = layout.pages.map { page -> page.copy(items = page.items.filterNot { it.id == id }) },
    )

  private fun replaceItemInternal(layout: HomeLayout, id: String, replacement: HomeItem): HomeLayout =
    layout.copy(
      dockItems = layout.dockItems.map { if (it.id == id) replacement else it },
      pages =
        layout.pages.map { page ->
          page.copy(items = page.items.map { if (it.id == id) replacement else it })
        },
    )

  private fun withNewPosition(
    item: HomeItem,
    page: Int,
    row: Int,
    col: Int,
    isDock: Boolean,
  ): HomeItem =
    when (item) {
      is HomeItem.AppShortcutItem -> item.copy(page = page, row = row, col = col, isDock = isDock)
      is HomeItem.FolderItem -> item.copy(page = page, row = row, col = col, isDock = isDock)
      is HomeItem.WidgetHomeItem -> item.copy(page = page, row = row, col = col)
    }
}
