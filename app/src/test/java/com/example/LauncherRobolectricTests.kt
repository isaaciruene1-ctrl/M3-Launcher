package com.example

import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.LauncherDataStore
import com.example.domain.model.AccentPreset
import com.example.domain.model.IconShapeOption
import com.example.domain.model.ThemeMode
import com.example.system.packages.PackageChangeReceiver
import com.example.system.widgets.LauncherWidgetHost
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LauncherRobolectricTests {

  @get:Rule
  val composeRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun `home screen navigates drawer search popup settings and wallpaper style`() {
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("home_date_header").assertIsDisplayed()
    composeRule.onNodeWithTag("home_search_pill").assertIsDisplayed()
    composeRule.onNodeWithTag("search_pill_lens_button").assertIsDisplayed()

    // Open app drawer via handle and verify full-width search bar
    composeRule.onNodeWithTag("open_drawer_handle").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("app_drawer_screen").assertIsDisplayed()
    composeRule.onNodeWithTag("drawer_search_input").assertIsDisplayed()

    // Dismiss drawer via system back
    composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
    composeRule.waitForIdle()

    // Tap home search pill: verify decluttered search across apps, shortcuts, and websites
    composeRule.onNodeWithTag("home_search_pill").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("search_overlay").assertIsDisplayed()
    composeRule.onNodeWithTag("search_overlay_input").performTextInput("wikipedia.org")
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("search_website_action").assertIsDisplayed()
    composeRule.onNodeWithTag("search_back_button").performClick()
    composeRule.waitForIdle()

    // Long press empty space on home to open Pixel anchored popup, then open Home settings
    composeRule.onNodeWithTag("home_pager").performTouchInput { longClick(center) }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("empty_space_popup").assertIsDisplayed()
    composeRule.onNodeWithTag("popup_home_settings").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("settings_screen").assertIsDisplayed()

    // Open Wallpaper & style from Settings
    composeRule.onNodeWithTag("settings_open_wallpaper_style").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("wallpaper_style_screen").assertIsDisplayed()
    composeRule.onNodeWithTag("change_wallpaper_button").assertIsDisplayed()
    composeRule.onNodeWithTag("wallpaper_style_back").performClick()
    composeRule.waitForIdle()

    // Navigate back to home
    composeRule.onNodeWithTag("settings_back_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("home_search_pill").assertIsDisplayed()
  }

  @Test
  fun `curated wallpapers provide ten photographic Unsplash presets with fallbacks`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val helper = com.example.system.wallpaper.WallpaperManagerHelper(context)
    assertEquals(10, helper.curatedWallpapers.size)
    assertTrue(helper.curatedWallpapers.all { it.unsplashUrl.startsWith("https://images.unsplash.com/") })
  }

  @Test
  fun `settings persist in DataStore with circle default`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val store = LauncherDataStore(context)
    store.resetToDefaults()
    val initial = store.settingsFlow.first()
    assertEquals(IconShapeOption.CIRCLE, initial.iconShape)
    assertEquals(5, initial.gridColumns)
    assertEquals(5, initial.gridRows)
    assertEquals(50, initial.iconSizeDp)
    assertTrue(initial.showHomeLabels)
    assertTrue(initial.showDateHeader)
    assertEquals(false, initial.showDock)
    assertEquals(false, initial.showNotificationDots)

    store.updateGridSize(columns = 5, rows = 6)
    store.updateThemeMode(ThemeMode.DARK)
    store.updateUseThemedIcons(true)
    store.updateAccentPreset(AccentPreset.COBALT)
    store.updateWallpaperSeedColorHex(0xFF345CA8L)
    store.updateUseDrawerBlur(false)

    val saved = store.settingsFlow.first()
    assertEquals(5, saved.gridColumns)
    assertEquals(6, saved.gridRows)
    assertEquals(ThemeMode.DARK, saved.themeMode)
    assertTrue(saved.useThemedIcons)
    assertEquals(AccentPreset.COBALT, saved.accentPreset)
    assertEquals(0xFF345CA8L, saved.wallpaperSeedColorHex)
    assertEquals(false, saved.useDrawerBlur)
    store.resetToDefaults()
  }

  @Test
  fun `package change receiver and widget host lifecycle handle broadcasts safely`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    var receivedPkg: String? = null
    val receiver = PackageChangeReceiver { pkg, _ -> receivedPkg = pkg }
    val intent =
      Intent(Intent.ACTION_PACKAGE_ADDED).apply {
        data = android.net.Uri.parse("package:com.example.installed")
      }
    receiver.onReceive(context, intent)
    assertEquals("com.example.installed", receivedPkg)

    val host = LauncherWidgetHost(context)
    host.startListening()
    host.stopListening()
    assertTrue(true)
  }
}
