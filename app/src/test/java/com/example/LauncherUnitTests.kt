package com.example

import com.example.data.local.HomeLayoutStorage
import com.example.domain.model.AccentPreset
import com.example.domain.model.AppCategory
import com.example.domain.model.AppInfo
import com.example.domain.model.AppShortcutAction
import com.example.domain.model.HomeItem
import com.example.domain.model.HomeLayout
import com.example.domain.model.HomePage
import com.example.domain.model.IconShapeOption
import com.example.domain.model.LauncherSettings
import com.example.domain.model.SearchActionProvider
import com.example.domain.model.SearchPillPlacement
import com.example.domain.model.SearchResult
import com.example.domain.model.SwipeAction
import com.example.domain.usecase.GetInstalledAppsUseCase
import com.example.domain.usecase.GridLayoutCalculator
import com.example.domain.usecase.SearchAppsUseCase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherUnitTests {

  private val sampleApps =
    listOf(
      AppInfo("com.zeta.notes", "Main", "Zeta Notes", AppCategory.PRODUCTIVITY, isSystemApp = false),
      AppInfo("com.alpha.mail", "Main", "Alpha Mail", AppCategory.COMMUNICATION, isSystemApp = true),
      AppInfo(
        "com.beta.music",
        "Main",
        "Beta Player",
        AppCategory.MEDIA,
        isSystemApp = false,
        shortcuts =
          listOf(
            AppShortcutAction("play_fav", "com.beta.music", "Play Favorites", "Play Favorites")
          ),
      ),
    )

  @Test
  fun `default LauncherSettings reflect Pixel M3 preferences`() {
    val defaults = LauncherSettings()
    assertTrue(defaults.showDateHeader)
    assertFalse(defaults.showDock)
    assertTrue(defaults.useDrawerBlur)
    assertFalse(defaults.useThemedIcons)
    assertTrue(defaults.showHomeLabels)
    assertFalse(defaults.showNotificationDots)
    assertNull(defaults.wallpaperSeedColorHex)
    assertEquals(IconShapeOption.CIRCLE, defaults.iconShape)
    assertEquals(SearchPillPlacement.BOTTOM, defaults.searchPillPlacement)
    assertEquals(SwipeAction.OPEN_DRAWER, defaults.swipeUpAction)
    assertEquals(SwipeAction.OPEN_SEARCH, defaults.swipeDownAction)
    assertEquals(AccentPreset.SAGE, defaults.accentPreset)
    assertEquals(5, defaults.gridColumns)
    assertEquals(5, defaults.gridRows)
    assertEquals(5, com.example.core.LauncherConstants.DEFAULT_DOCK_CAPACITY)
    assertEquals(50, defaults.iconSizeDp)
    assertEquals(16, defaults.horizontalPaddingDp)
    assertTrue(IconShapeOption.entries.size >= 4)

    // Verify Pixel 5x5 proportion geometry on a standard 360dp phone width
    val availableWidthDp = 360f - (defaults.horizontalPaddingDp * 2)
    val cellWidthDp = availableWidthDp / defaults.gridColumns
    val horizontalGapDp = cellWidthDp - defaults.iconSizeDp
    assertTrue(cellWidthDp >= 56f)
    assertTrue(horizontalGapDp >= 12f)
  }

  @Test
  fun `sortApps sorts alphabetically ignoring case`() {
    val sorted = GetInstalledAppsUseCase.sortApps(sampleApps, alphabetical = true)
    assertEquals(listOf("Alpha Mail", "Beta Player", "Zeta Notes"), sorted.map { it.label })
  }

  @Test
  fun `sortApps puts user apps before system apps when alphabetical disabled`() {
    val sorted = GetInstalledAppsUseCase.sortApps(sampleApps, alphabetical = false)
    assertEquals(listOf("Beta Player", "Zeta Notes", "Alpha Mail"), sorted.map { it.label })
  }

  @Test
  fun `searchApps searches apps shortcuts and websites without launcher bloat`() = runTest {
    val customProvider =
      object : SearchActionProvider {
        override val providerId: String = "test"
        override suspend fun search(query: String): List<SearchResult> = emptyList()
      }
    val useCase = SearchAppsUseCase(listOf(customProvider))

    val appResults = useCase("beta", sampleApps)
    assertTrue(appResults.first() is SearchResult.AppMatch)
    assertEquals("Beta Player", appResults.first().title)

    val shortcutResults = useCase("favorites", sampleApps)
    assertTrue(shortcutResults.any { it is SearchResult.ShortcutMatch && it.title == "Play Favorites" })

    val websiteResults = useCase("wikipedia.org", sampleApps)
    assertTrue(
      websiteResults.any {
        it is SearchResult.WebsiteMatch && it.url == "https://wikipedia.org"
      }
    )

    val blankResults = useCase("", sampleApps)
    assertTrue(blankResults.isEmpty())
  }

  @Test
  fun `grid calculator detects widget overlaps and finds free cell`() {
    val widget =
      HomeItem.WidgetHomeItem(
        id = "w1",
        appWidgetId = 10,
        providerPackage = "pkg",
        providerClass = "Cls",
        label = "Clock",
        page = 0,
        row = 0,
        col = 0,
        colSpan = 2,
        rowSpan = 2,
      )
    assertFalse(
      GridLayoutCalculator.isCellRangeFree(
        items = listOf(widget),
        row = 1,
        col = 1,
        colSpan = 1,
        rowSpan = 1,
        gridColumns = 4,
        gridRows = 5,
      )
    )
    val free =
      GridLayoutCalculator.findFirstFreeCell(
        items = listOf(widget),
        colSpan = 2,
        rowSpan = 1,
        gridColumns = 4,
        gridRows = 5,
      )
    assertNotNull(free)
    assertEquals(0, free!!.row)
    assertEquals(2, free.col)
  }

  @Test
  fun `layout validator prevents duplicate shortcuts and drops uninstalled apps and stale widgets`() {
    val app1 =
      HomeItem.AppShortcutItem(
        id = "a1",
        componentKey = "com.alpha.mail/Main",
        packageName = "com.alpha.mail",
        activityName = "Main",
        label = "Alpha Mail",
        page = 0,
        row = 0,
        col = 0,
      )
    val duplicate = app1.copy(id = "a1_dup", col = 1)
    val uninstalled =
      HomeItem.AppShortcutItem(
        id = "a_gone",
        componentKey = "com.gone/Main",
        packageName = "com.gone",
        activityName = "Main",
        label = "Gone",
        page = 0,
        row = 0,
        col = 2,
      )
    val validWidget =
      HomeItem.WidgetHomeItem("w_ok", 42, "com.alpha.mail", "W", "Clock", 0, 1, 0, 2, 1)
    val staleWidget =
      HomeItem.WidgetHomeItem("w_bad", 99, "com.gone", "W", "Old", 0, 2, 0, 2, 1)

    val layout = HomeLayout(pages = listOf(HomePage(0, listOf(app1, duplicate, uninstalled, validWidget, staleWidget))))
    val repaired =
      GridLayoutCalculator.validateAndRepairLayout(
        layout = layout,
        installedAppKeys = setOf("com.alpha.mail/Main"),
        validWidgetIds = setOf(42),
        gridColumns = 4,
        gridRows = 5,
        dockCapacity = 4,
      )

    val repairedItems = repaired.pages.first().items
    assertEquals(2, repairedItems.size)
    assertTrue(repairedItems.any { it.id == "a1" })
    assertTrue(repairedItems.any { it.id == "w_ok" })
    assertNull(repairedItems.firstOrNull { it.id == "a1_dup" })
  }

  @Test
  fun `HomeLayoutStorage round trips shortcuts folders and widgets via JSON`() {
    val child =
      HomeItem.AppShortcutItem("c1", "com.alpha.mail/Main", "com.alpha.mail", "Main", "Mail", 0, 0, 0)
    val folder = HomeItem.FolderItem("f1", "Social", listOf(child), 0, 0, 1)
    val widget = HomeItem.WidgetHomeItem("w1", 7, "com.beta.music", "PlayerWidget", "Music", 0, 1, 0, 4, 2)
    val dockApp =
      HomeItem.AppShortcutItem("d1", "com.zeta.notes/Main", "com.zeta.notes", "Main", "Notes", 0, 0, 0, isDock = true)

    val original = HomeLayout(pages = listOf(HomePage(0, listOf(folder, widget))), dockItems = listOf(dockApp))
    val encoded = HomeLayoutStorage.encodeLayout(original)
    val decoded = HomeLayoutStorage.decodeLayout(encoded)

    assertEquals(1, decoded.pages.size)
    assertEquals(2, decoded.pages.first().items.size)
    assertEquals(1, decoded.dockItems.size)
    val decodedFolder = decoded.pages.first().items.filterIsInstance<HomeItem.FolderItem>().first()
    assertEquals("Social", decodedFolder.title)
    assertEquals(1, decodedFolder.items.size)
    val decodedWidget = decoded.pages.first().items.filterIsInstance<HomeItem.WidgetHomeItem>().first()
    assertEquals(7, decodedWidget.appWidgetId)
    assertEquals(4, decodedWidget.colSpan)

    val pinnedShortcut =
      HomeItem.AppShortcutItem(
        id = "sc1",
        componentKey = "com.beta.music/Main",
        packageName = "com.beta.music",
        activityName = "Main",
        label = "Play Favorites",
        page = 0,
        row = 2,
        col = 1,
        shortcutId = "play_fav",
      )
    val shortcutRoundTrip =
      HomeLayoutStorage.decodeLayout(
        HomeLayoutStorage.encodeLayout(HomeLayout(pages = listOf(HomePage(0, listOf(pinnedShortcut)))))
      )
    val decodedShortcut =
      shortcutRoundTrip.pages.first().items.filterIsInstance<HomeItem.AppShortcutItem>().first()
    assertEquals("play_fav", decodedShortcut.shortcutId)
    assertEquals("Play Favorites", decodedShortcut.label)
  }

  @Test
  fun `shrinking grid preserves overflowing dock and page items across free cells or new pages`() {
    val pageItems =
      (0 until 5).flatMap { r ->
        (0 until 5).map { c ->
          val key = "com.app.$r.$c/Main"
          HomeItem.AppShortcutItem(
            id = "id_${r}_$c",
            componentKey = key,
            packageName = "com.app.$r.$c",
            activityName = "Main",
            label = "App $r $c",
            page = 0,
            row = r,
            col = c,
          )
        }
      }
    val dockItems =
      (0 until 5).map { c ->
        val key = "com.dock.$c/Main"
        HomeItem.AppShortcutItem(
          id = "dock_$c",
          componentKey = key,
          packageName = "com.dock.$c",
          activityName = "Main",
          label = "Dock $c",
          page = 0,
          row = 0,
          col = c,
          isDock = true,
        )
      }
    val installedKeys = (pageItems + dockItems).map { it.componentKey }.toSet()
    val shrunk =
      GridLayoutCalculator.validateAndRepairLayout(
        layout = HomeLayout(pages = listOf(HomePage(0, pageItems)), dockItems = dockItems),
        installedAppKeys = installedKeys,
        validWidgetIds = emptySet(),
        gridColumns = 4,
        gridRows = 5,
        dockCapacity = 4,
      )

    assertEquals(4, shrunk.dockItems.size)
    assertTrue(shrunk.pages.size >= 2)
    val totalPreserved = shrunk.dockItems.size + shrunk.pages.sumOf { it.items.size }
    assertEquals(30, totalPreserved)
  }

  @Test
  fun `createDefaultSeedLayout leaves dock empty and seeds top home rows`() {
    val apps =
      (0 until 14).map { idx ->
        AppInfo("com.sample.app$idx", "Main", "App $idx", AppCategory.OTHER, isSystemApp = false)
      }
    val seeded = GridLayoutCalculator.createDefaultSeedLayout(apps, gridColumns = 5, gridRows = 5)
    assertTrue(seeded.dockItems.isEmpty())
    assertEquals(1, seeded.pages.size)
    val pageItems = seeded.pages.first().items
    assertEquals(10, pageItems.size)
    assertTrue(pageItems.all { !it.isDock && it.row in 0..1 && it.col in 0..4 })
  }

  @Test
  fun `AppUsageStat ranks frequent and recent launches highest`() {
    val now = 1_000_000_000L
    val frequentRecent = com.example.data.local.AppUsageStat(launchCount = 12, lastLaunchedMs = now - 60_000L)
    val rareOld = com.example.data.local.AppUsageStat(launchCount = 1, lastLaunchedMs = now - 48 * 3_600_000L)
    assertTrue(frequentRecent.score(now) > rareOld.score(now))
  }
}
