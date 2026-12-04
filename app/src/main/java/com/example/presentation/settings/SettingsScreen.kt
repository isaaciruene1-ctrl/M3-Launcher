package com.example.presentation.settings

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.LauncherConstants
import com.example.domain.model.SearchPillPlacement
import com.example.domain.model.SwipeAction
import com.example.util.swipeBackFromSides
import com.example.util.swipeUpToGoHome
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  viewModel: SettingsViewModel,
  onOpenWallpaperStyle: () -> Unit,
  onOpenWidgets: () -> Unit,
  onRequestDefaultLauncher: () -> Unit,
  onBack: () -> Unit,
  onGoHome: () -> Unit = onBack,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  val context = LocalContext.current
  var showAboutDialog by remember { mutableStateOf(false) }

  val calendarPermissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestPermission(),
      onResult = { viewModel.refreshDefaultLauncherStatus() },
    )

  BackHandler(onBack = onBack)

  LaunchedEffect(Unit) {
    viewModel.refreshDefaultLauncherStatus()
    viewModel.messages.collect { msg -> snackbarHostState.showSnackbar(msg) }
  }

  val settings = state.settings

  Box(
    modifier =
      Modifier.fillMaxSize()
        .swipeBackFromSides(edgeOnly = false, onBack = onBack)
  ) {
    Scaffold(
      topBar = {
        TopAppBar(
          title = { Text(stringResource(R.string.settings_title)) },
          navigationIcon = {
            IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
              Icon(
                Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
              )
            }
          },
        )
      },
      snackbarHost = { SnackbarHost(snackbarHostState) },
      bottomBar = {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .navigationBarsPadding()
              .height(22.dp)
              .swipeUpToGoHome(onGoHome = onGoHome)
        )
      },
    ) { innerPadding ->
      LazyColumn(
        modifier =
          Modifier.fillMaxSize()
            .padding(innerPadding)
            .widthIn(max = 800.dp)
            .testTag("settings_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Wallpaper & Style shortcut
        item(key = "wallpaper_style_shortcut") {
          Card(
            colors =
              CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
              ),
            shape = RoundedCornerShape(24.dp),
            modifier =
              Modifier.fillMaxWidth()
                .clickable(onClick = onOpenWallpaperStyle)
                .testTag("settings_open_wallpaper_style"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(18.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp),
              ) {
                Icon(
                  Icons.Rounded.Palette,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onPrimary,
                  modifier = Modifier.padding(10.dp),
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Wallpaper & style",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                  text = "Wallpapers, wallpaper colors, themed icons, shapes & grid",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f),
                )
              }
              Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }
          }
        }

        // 1. Home Screen
        item(key = "section_home") {
          SettingsSectionCard(title = "Home screen") {
            SwitchSettingRow(
              title = "At a Glance",
              subtitle = "Date, upcoming calendar events, alarms & battery",
              checked = settings.showDateHeader,
              onCheckedChange = viewModel::updateShowDateHeader,
              testTag = "switch_date_header",
            )
            if (settings.showDateHeader) {
              SwitchSettingRow(
                title = "Calendar events in At a Glance",
                subtitle =
                  if (state.isCalendarPermissionGranted) "Upcoming events appear below today's date"
                  else "Allow Calendar permission to show your next event",
                checked = state.isCalendarPermissionGranted,
                onCheckedChange = { enable ->
                  if (enable && !state.isCalendarPermissionGranted) {
                    calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                  } else {
                    viewModel.refreshDefaultLauncherStatus()
                  }
                },
                testTag = "switch_at_a_glance_calendar",
              )
            }
            SwitchSettingRow(
              title = "Dock",
              subtitle = "Keep favorite apps anchored at the bottom (off by default)",
              checked = settings.showDock,
              onCheckedChange = viewModel::updateShowDock,
              testTag = "switch_show_dock",
            )
            SwitchSettingRow(
              title = "Home-screen icon labels",
              subtitle = "Show app and folder names under home screen icons",
              checked = settings.showHomeLabels,
              onCheckedChange = viewModel::updateShowHomeLabels,
              testTag = "switch_home_labels",
            )
            SwitchSettingRow(
              title = "Notification dots",
              subtitle =
                if (state.isNotificationAccessGranted) "Show dots on icons with active notifications"
                else "Tap to allow Notification Access in system settings",
              checked = settings.showNotificationDots && state.isNotificationAccessGranted,
              onCheckedChange = { enabled ->
                if (enabled && !state.isNotificationAccessGranted) {
                  viewModel.updateShowNotificationDots(true)
                  runCatching { context.startActivity(viewModel.createNotificationAccessIntent()) }
                } else {
                  viewModel.updateShowNotificationDots(enabled)
                }
              },
              testTag = "switch_notification_dots",
            )
            SwitchSettingRow(
              title = "Page indicators",
              subtitle = "Show dots across multiple home pages",
              checked = settings.showPageIndicators,
              onCheckedChange = viewModel::updateShowPageIndicators,
              testTag = "switch_page_indicators",
            )
            SwitchSettingRow(
              title = "Voice button on search pill",
              subtitle = "Show microphone action inside the search pill",
              checked = settings.showSearchMicAction,
              onCheckedChange = viewModel::updateShowSearchMicAction,
              testTag = "switch_search_mic",
            )
            ChipGroupSetting(
              title = "Search bar placement",
              options = SearchPillPlacement.entries,
              selected = settings.searchPillPlacement,
              labelOf = { it.label },
              onSelect = viewModel::updateSearchPillPlacement,
              tagPrefix = "chip_search_pill",
            )
            SliderSettingRow(
              title = "Icon size",
              valueLabel = "${settings.iconSizeDp} dp",
              value = settings.iconSizeDp.toFloat(),
              valueRange =
                LauncherConstants.MIN_ICON_SIZE_DP.toFloat()..LauncherConstants.MAX_ICON_SIZE_DP.toFloat(),
              steps = 6,
              onValueChange = { viewModel.updateIconSizeDp(it.roundToInt()) },
              testTag = "slider_icon_size",
            )
            SliderSettingRow(
              title = "Edge spacing",
              valueLabel = "${settings.horizontalPaddingDp} dp",
              value = settings.horizontalPaddingDp.toFloat(),
              valueRange = 8f..28f,
              steps = 4,
              onValueChange = { viewModel.updateHorizontalPaddingDp(it.roundToInt()) },
              testTag = "slider_horizontal_padding",
            )
          }
        }

        // 2. App Drawer
        item(key = "section_drawer") {
          SettingsSectionCard(title = "App drawer") {
            SwitchSettingRow(
              title = "Blur background",
              subtitle = "Frosted Material You blur behind the app drawer",
              checked = settings.useDrawerBlur,
              onCheckedChange = viewModel::updateUseDrawerBlur,
              testTag = "switch_drawer_blur",
            )
            SwitchSettingRow(
              title = "Alphabetical A–Z sorting",
              subtitle = "Sort installed apps alphabetically",
              checked = settings.drawerAlphabeticalSort,
              onCheckedChange = viewModel::updateDrawerAlphabeticalSort,
              testTag = "switch_drawer_az",
            )
            SwitchSettingRow(
              title = "App labels",
              subtitle = "Display app titles underneath drawer icons",
              checked = settings.drawerShowLabels,
              onCheckedChange = viewModel::updateDrawerShowLabels,
              testTag = "switch_drawer_labels",
            )
            SwitchSettingRow(
              title = "Auto-focus search",
              subtitle = "Open keyboard immediately when opening the drawer",
              checked = settings.drawerAutoFocusSearch,
              onCheckedChange = viewModel::updateDrawerAutoFocusSearch,
              testTag = "switch_drawer_autofocus",
            )
          }
        }

        // 3. Gestures
        item(key = "section_gestures") {
          SettingsSectionCard(title = "Gestures") {
            ChipGroupSetting(
              title = "Swipe up on home",
              options = SwipeAction.entries,
              selected = settings.swipeUpAction,
              labelOf = { it.label },
              onSelect = viewModel::updateSwipeUpAction,
              tagPrefix = "chip_swipe_up",
            )
            ChipGroupSetting(
              title = "Swipe down on home",
              options = SwipeAction.entries,
              selected = settings.swipeDownAction,
              labelOf = { it.label },
              onSelect = viewModel::updateSwipeDownAction,
              tagPrefix = "chip_swipe_down",
            )
            ChipGroupSetting(
              title = "Double-tap empty space",
              options = SwipeAction.entries,
              selected = settings.doubleTapAction,
              labelOf = { it.label },
              onSelect = viewModel::updateDoubleTapAction,
              tagPrefix = "chip_double_tap",
            )
          }
        }

        // 4. Widgets
        item(key = "section_widgets") {
          SettingsSectionCard(title = "Widgets") {
            ListItem(
              headlineContent = { Text("Add widget") },
              supportingContent = { Text("Browse installed Android app widgets") },
              leadingContent = { Icon(Icons.Rounded.Widgets, contentDescription = null) },
              modifier =
                Modifier.clickable(onClick = onOpenWidgets).testTag("settings_open_widgets"),
            )
            if (state.placedWidgets.isNotEmpty()) {
              HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
              state.placedWidgets.forEach { widget ->
                ListItem(
                  headlineContent = { Text(widget.label) },
                  supportingContent = {
                    Text("Page ${widget.page + 1} • ${widget.colSpan}×${widget.rowSpan}")
                  },
                  trailingContent = {
                    IconButton(onClick = { viewModel.removeWidget(widget.appWidgetId) }) {
                      Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove widget")
                    }
                  },
                )
              }
            }
          }
        }

        // 5. General
        item(key = "section_general") {
          SettingsSectionCard(title = "General") {
            ListItem(
              headlineContent = { Text(stringResource(R.string.set_as_default_launcher)) },
              supportingContent = {
                Text(
                  if (state.isDefaultLauncher) stringResource(R.string.default_launcher_set)
                  else stringResource(R.string.default_launcher_not_set)
                )
              },
              leadingContent = { Icon(Icons.Rounded.Home, contentDescription = null) },
              modifier =
                Modifier.clickable(onClick = onRequestDefaultLauncher)
                  .testTag("settings_default_launcher"),
            )
            ListItem(
              headlineContent = { Text("Reset settings") },
              supportingContent = { Text("Restore launcher preferences to defaults") },
              leadingContent = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
              modifier =
                Modifier.clickable(onClick = viewModel::resetSettings)
                  .testTag("settings_reset_defaults"),
            )
            ListItem(
              headlineContent = { Text("Restore default home layout") },
              supportingContent = { Text("Repopulate home screen pages and clear placed widgets") },
              leadingContent = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
              modifier =
                Modifier.clickable(onClick = viewModel::resetHomeLayout)
                  .testTag("settings_reset_layout"),
            )
            ListItem(
              headlineContent = { Text("About M3 Launcher") },
              supportingContent = { Text("Material 3 launcher • Public Android APIs") },
              leadingContent = { Icon(Icons.Rounded.Info, contentDescription = null) },
              modifier =
                Modifier.clickable { showAboutDialog = true }.testTag("settings_about"),
            )
          }
        }
      }
    }
  }

  if (showAboutDialog) {
    AlertDialog(
      onDismissRequest = { showAboutDialog = false },
      title = { Text("M3 Launcher") },
      text = {
        Text(
          "A Pixel-inspired Material 3 Android home-screen launcher using public Android " +
            "PackageManager, AppWidgetHost, RoleManager, Photo Picker, and Jetpack DataStore APIs."
        )
      },
      confirmButton = {
        TextButton(onClick = { showAboutDialog = false }) { Text("OK") }
      },
    )
  }
}

@Composable
private fun SettingsSectionCard(
  title: String,
  content: @Composable () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    shape = RoundedCornerShape(24.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 14.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
      )
      Spacer(Modifier.height(4.dp))
      content()
    }
  }
}

@Composable
private fun SwitchSettingRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
  enabled: Boolean = true,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clickable(enabled = enabled) { onCheckedChange(!checked) }
        .padding(horizontal = 4.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(title, style = MaterialTheme.typography.bodyLarge)
      Text(
        subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      enabled = enabled,
      modifier = Modifier.testTag(testTag),
    )
  }
}

@Composable
private fun SliderSettingRow(
  title: String,
  valueLabel: String,
  value: Float,
  valueRange: ClosedFloatingPointRange<Float>,
  steps: Int,
  onValueChange: (Float) -> Unit,
  testTag: String,
) {
  Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp)) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      Text(title, style = MaterialTheme.typography.bodyLarge)
      Text(
        valueLabel,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
      )
    }
    Slider(
      value = value,
      onValueChange = onValueChange,
      valueRange = valueRange,
      steps = steps.coerceAtLeast(0),
      modifier = Modifier.testTag(testTag),
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChipGroupSetting(
  title: String,
  options: List<T>,
  selected: T,
  labelOf: (T) -> String,
  onSelect: (T) -> Unit,
  tagPrefix: String,
) {
  Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp)) {
    Text(title, style = MaterialTheme.typography.bodyLarge)
    Spacer(Modifier.height(6.dp))
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      options.forEach { option ->
        FilterChip(
          selected = option == selected,
          onClick = { onSelect(option) },
          label = { Text(labelOf(option)) },
          modifier = Modifier.testTag("${tagPrefix}_${option.toString()}"),
        )
      }
    }
  }
}
