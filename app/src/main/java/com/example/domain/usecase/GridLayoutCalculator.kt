package com.example.domain.usecase

import com.example.domain.model.AppInfo
import com.example.domain.model.HomeItem
import com.example.domain.model.HomeLayout
import com.example.domain.model.HomePage

object GridLayoutCalculator {

  data class GridCell(val row: Int, val col: Int)

  fun isCellRangeFree(
    items: List<HomeItem>,
    row: Int,
    col: Int,
    colSpan: Int,
    rowSpan: Int,
    gridColumns: Int,
    gridRows: Int,
    ignoreItemId: String? = null,
  ): Boolean {
    if (row < 0 || col < 0) return false
    if (col + colSpan > gridColumns || row + rowSpan > gridRows) return false
    for (item in items) {
      if (item.id == ignoreItemId || item.isDock) continue
      val horizontalOverlap =
        col < item.col + item.colSpan && col + colSpan > item.col
      val verticalOverlap =
        row < item.row + item.rowSpan && row + rowSpan > item.row
      if (horizontalOverlap && verticalOverlap) return false
    }
    return true
  }

  fun findFirstFreeCell(
    items: List<HomeItem>,
    colSpan: Int,
    rowSpan: Int,
    gridColumns: Int,
    gridRows: Int,
    ignoreItemId: String? = null,
  ): GridCell? {
    val clampedColSpan = colSpan.coerceIn(1, gridColumns)
    val clampedRowSpan = rowSpan.coerceIn(1, gridRows)
    for (r in 0..(gridRows - clampedRowSpan)) {
      for (c in 0..(gridColumns - clampedColSpan)) {
        if (
          isCellRangeFree(
            items = items,
            row = r,
            col = c,
            colSpan = clampedColSpan,
            rowSpan = clampedRowSpan,
            gridColumns = gridColumns,
            gridRows = gridRows,
            ignoreItemId = ignoreItemId,
          )
        ) {
          return GridCell(row = r, col = c)
        }
      }
    }
    return null
  }

  fun findFirstFreeDockSlot(
    dockItems: List<HomeItem>,
    dockCapacity: Int,
    ignoreItemId: String? = null,
  ): Int? {
    val occupied =
      dockItems
        .filter { it.id != ignoreItemId }
        .map { it.col }
        .toSet()
    for (c in 0 until dockCapacity) {
      if (c !in occupied) return c
    }
    return null
  }

  fun containsComponent(layout: HomeLayout, componentKey: String): Boolean {
    val inDock =
      layout.dockItems.any { item ->
        when (item) {
          is HomeItem.AppShortcutItem -> item.shortcutId == null && item.componentKey == componentKey
          is HomeItem.FolderItem -> item.items.any { it.shortcutId == null && it.componentKey == componentKey }
          is HomeItem.WidgetHomeItem -> false
        }
      }
    if (inDock) return true
    return layout.pages.any { page ->
      page.items.any { item ->
        when (item) {
          is HomeItem.AppShortcutItem -> item.shortcutId == null && item.componentKey == componentKey
          is HomeItem.FolderItem -> item.items.any { it.shortcutId == null && it.componentKey == componentKey }
          is HomeItem.WidgetHomeItem -> false
        }
      }
    }
  }

  fun validateAndRepairLayout(
    layout: HomeLayout,
    installedAppKeys: Set<String>,
    validWidgetIds: Set<Int>?,
    gridColumns: Int,
    gridRows: Int,
    dockCapacity: Int,
  ): HomeLayout {
    val seenIds = HashSet<String>()
    val seenComponents = HashSet<String>()
    val seenShortcutKeys = HashSet<String>()
    val seenWidgetIds = HashSet<Int>()

    fun isInstalledShortcut(item: HomeItem.AppShortcutItem): Boolean {
      if (item.shortcutId != null) {
        val pkgPrefix = "${item.packageName}/"
        if (installedAppKeys.none { it == item.componentKey || it.startsWith(pkgPrefix) }) return false
        return seenShortcutKeys.add("${item.packageName}#${item.shortcutId}")
      }
      if (item.componentKey !in installedAppKeys) return false
      return seenComponents.add(item.componentKey)
    }

    fun filterItem(item: HomeItem): HomeItem? {
      if (!seenIds.add(item.id)) return null
      return when (item) {
        is HomeItem.AppShortcutItem -> if (isInstalledShortcut(item)) item else null
        is HomeItem.FolderItem -> {
          val validChildren =
            item.items.filter { child -> isInstalledShortcut(child) }
          if (validChildren.isEmpty()) return null
          item.copy(items = validChildren)
        }
        is HomeItem.WidgetHomeItem -> {
          if (validWidgetIds != null && item.appWidgetId !in validWidgetIds) return null
          if (!seenWidgetIds.add(item.appWidgetId)) return null
          val clampedColSpan = item.colSpan.coerceIn(1, gridColumns)
          val clampedRowSpan = item.rowSpan.coerceIn(1, gridRows)
          item.copy(colSpan = clampedColSpan, rowSpan = clampedRowSpan)
        }
      }
    }

    val overflowItems = mutableListOf<HomeItem>()
    val repairedDock = mutableListOf<HomeItem>()
    for (raw in layout.dockItems) {
      val filtered = filterItem(raw) ?: continue
      if (filtered is HomeItem.WidgetHomeItem) continue
      val desiredCol = filtered.col.coerceIn(0, (dockCapacity - 1).coerceAtLeast(0))
      val col =
        if (desiredCol < dockCapacity && repairedDock.none { it.col == desiredCol }) desiredCol
        else findFirstFreeDockSlot(repairedDock, dockCapacity)
      if (col == null) {
        // Preserve overflowing dock items by moving them onto Home grid instead of dropping them
        val demoted =
          when (filtered) {
            is HomeItem.AppShortcutItem -> filtered.copy(isDock = false, row = 0, col = 0)
            is HomeItem.FolderItem -> filtered.copy(isDock = false, row = 0, col = 0)
            is HomeItem.WidgetHomeItem -> continue
          }
        overflowItems.add(demoted)
      } else {
        val normalized =
          when (filtered) {
            is HomeItem.AppShortcutItem -> filtered.copy(page = 0, row = 0, col = col, isDock = true)
            is HomeItem.FolderItem -> filtered.copy(page = 0, row = 0, col = col, isDock = true)
            is HomeItem.WidgetHomeItem -> continue
          }
        repairedDock.add(normalized)
      }
    }

    val repairedPages =
      layout.pages
        .sortedBy { it.index }
        .ifEmpty { listOf(HomePage(index = 0)) }
        .mapIndexed { pageIdx, page ->
          val placed = mutableListOf<HomeItem>()
          for (raw in page.items) {
            val filtered = filterItem(raw) ?: continue
            val colSpan = filtered.colSpan.coerceIn(1, gridColumns)
            val rowSpan = filtered.rowSpan.coerceIn(1, gridRows)
            val desiredRow = filtered.row
            val desiredCol = filtered.col
            val fitsDirectly =
              desiredRow >= 0 &&
                desiredCol >= 0 &&
                desiredRow + rowSpan <= gridRows &&
                desiredCol + colSpan <= gridColumns &&
                isCellRangeFree(
                  items = placed,
                  row = desiredRow,
                  col = desiredCol,
                  colSpan = colSpan,
                  rowSpan = rowSpan,
                  gridColumns = gridColumns,
                  gridRows = gridRows,
                )

            val targetCell =
              if (fitsDirectly) {
                GridCell(desiredRow, desiredCol)
              } else {
                findFirstFreeCell(
                  items = placed,
                  colSpan = colSpan,
                  rowSpan = rowSpan,
                  gridColumns = gridColumns,
                  gridRows = gridRows,
                )
              }

            if (targetCell == null) {
              overflowItems.add(filtered)
            } else {
              placed.add(withPlacedPosition(filtered, pageIdx, targetCell.row, targetCell.col, colSpan, rowSpan))
            }
          }
          HomePage(index = pageIdx, items = placed)
        }
        .toMutableList()

    // Deterministically place all overflowing items into existing free cells or new pages
    for (overflow in overflowItems) {
      val colSpan = overflow.colSpan.coerceIn(1, gridColumns)
      val rowSpan = overflow.rowSpan.coerceIn(1, gridRows)
      var placedOverflow = false
      for (pageIdx in repairedPages.indices) {
        val page = repairedPages[pageIdx]
        val free =
          findFirstFreeCell(
            items = page.items,
            colSpan = colSpan,
            rowSpan = rowSpan,
            gridColumns = gridColumns,
            gridRows = gridRows,
          )
        if (free != null) {
          repairedPages[pageIdx] =
            page.copy(
              items =
                page.items +
                  withPlacedPosition(overflow, pageIdx, free.row, free.col, colSpan, rowSpan)
            )
          placedOverflow = true
          break
        }
      }
      if (!placedOverflow && repairedPages.size < com.example.core.LauncherConstants.MAX_HOME_PAGES) {
        val newIdx = repairedPages.size
        repairedPages.add(
          HomePage(
            index = newIdx,
            items = listOf(withPlacedPosition(overflow, newIdx, 0, 0, colSpan, rowSpan)),
          )
        )
      }
    }

    return HomeLayout(
      pages = repairedPages,
      dockItems = repairedDock,
      schemaVersion = layout.schemaVersion,
    )
  }

  private fun withPlacedPosition(
    item: HomeItem,
    page: Int,
    row: Int,
    col: Int,
    colSpan: Int,
    rowSpan: Int,
  ): HomeItem =
    when (item) {
      is HomeItem.AppShortcutItem ->
        item.copy(page = page, row = row, col = col, isDock = false)
      is HomeItem.FolderItem ->
        item.copy(page = page, row = row, col = col, isDock = false)
      is HomeItem.WidgetHomeItem ->
        item.copy(page = page, row = row, col = col, colSpan = colSpan, rowSpan = rowSpan)
    }

  fun createDefaultSeedLayout(
    installedApps: List<AppInfo>,
    gridColumns: Int,
    gridRows: Int,
  ): HomeLayout {
    if (installedApps.isEmpty()) {
      return HomeLayout(pages = listOf(HomePage(index = 0)), dockItems = emptyList())
    }
    val pageCapacity = (gridColumns * gridRows).coerceAtLeast(1)
    val homeApps = installedApps.take((gridColumns * 2).coerceAtMost(pageCapacity))
    val pageItems =
      homeApps.mapIndexed { index, app ->
        val row = (index / gridColumns).coerceAtMost((gridRows - 1).coerceAtLeast(0))
        val col = index % gridColumns
        HomeItem.AppShortcutItem(
          id = "home_${app.componentKey}",
          componentKey = app.componentKey,
          packageName = app.packageName,
          activityName = app.activityName,
          label = app.label,
          page = 0,
          row = row,
          col = col,
          isDock = false,
        )
      }

    return HomeLayout(
      pages = listOf(HomePage(index = 0, items = pageItems)),
      dockItems = emptyList(),
    )
  }
}
