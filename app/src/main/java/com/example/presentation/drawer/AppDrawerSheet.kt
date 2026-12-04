package com.example.presentation.drawer

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.presentation.components.AppIconTile
import com.example.presentation.components.PixelAppPopupMenu
import com.example.presentation.components.computeClampedPopupOffset
import com.example.util.swipeBackFromSides
import com.example.util.swipeUpToGoHome

@Composable
fun AppDrawerSheet(
  viewModel: DrawerViewModel,
  currentHomePage: Int,
  onOpenWidgets: (packageName: String) -> Unit,
  onClose: () -> Unit,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  val searchFocusRequester = remember { FocusRequester() }
  val gridState = rememberLazyGridState()
  val density = LocalDensity.current
  var drawerRootSize by remember { mutableStateOf(IntSize.Zero) }

  BackHandler {
    if (state.selectedAppMenu != null) {
      viewModel.dismissAppMenu()
    } else {
      onClose()
    }
  }

  LaunchedEffect(Unit) {
    viewModel.events.collect { event ->
      when (event) {
        is DrawerEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
        is DrawerEvent.CloseDrawer -> onClose()
      }
    }
  }

  LaunchedEffect(state.settings.drawerAutoFocusSearch) {
    if (state.settings.drawerAutoFocusSearch) {
      runCatching { searchFocusRequester.requestFocus() }
    }
  }

  // On Android 12+ real RenderEffect blur runs behind the drawer, so keep the drawer surface airy
  // and frosted so the blurred wallpaper colors glow naturally through.
  val frosted = state.settings.useDrawerBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
  val topScrim =
    MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = if (frosted) 0.44f else 0.94f)
  val bottomScrim =
    MaterialTheme.colorScheme.surfaceContainer.copy(alpha = if (frosted) 0.64f else 0.97f)

  Surface(
    modifier =
      Modifier.fillMaxSize()
        .onSizeChanged { drawerRootSize = it }
        .swipeBackFromSides(edgeOnly = false, onBack = onClose)
        .testTag("app_drawer_screen"),
    color = Color.Transparent,
  ) {
    Scaffold(
      containerColor = Color.Transparent,
      snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { _ ->
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(topScrim, bottomScrim)))
      ) {
        Column(
          modifier =
            Modifier.fillMaxSize()
              .widthIn(max = 840.dp)
              .align(Alignment.Center)
              .statusBarsPadding()
              .navigationBarsPadding()
              .imePadding()
              .padding(horizontal = 16.dp),
        ) {
          // Subtle top drag zone to pull drawer closed
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .pointerInput(Unit) {
                  var dy = 0f
                  detectVerticalDragGestures(
                    onDragStart = { dy = 0f },
                    onVerticalDrag = { _, delta ->
                      dy += delta
                      if (dy > 52f) onClose()
                    },
                  )
                }
                .padding(top = 8.dp, bottom = 8.dp),
            contentAlignment = Alignment.Center,
          ) {
            Surface(
              modifier = Modifier.size(width = 36.dp, height = 4.dp),
              shape = RoundedCornerShape(50),
              color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f),
            ) {}
          }

          // Full-width "Search your apps" bar across the entire top area
          OutlinedTextField(
            value = state.searchQuery,
            onValueChange = viewModel::updateSearchQuery,
            placeholder = { Text(stringResource(R.string.drawer_search_hint)) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
              if (state.searchQuery.isNotEmpty()) {
                IconButton(
                  onClick = { viewModel.updateSearchQuery("") },
                  modifier = Modifier.testTag("drawer_clear_search"),
                ) {
                  Icon(
                    Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_clear_search),
                  )
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(28.dp),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedContainerColor =
                  MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                unfocusedContainerColor =
                  MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.80f),
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = Color.Transparent,
              ),
            modifier =
              Modifier.fillMaxWidth()
                .focusRequester(searchFocusRequester)
                .testTag("drawer_search_input"),
          )

          Spacer(Modifier.height(12.dp))

          when {
            state.isLoading -> {
              Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
              ) {
                CircularProgressIndicator()
              }
            }
            state.errorMessage != null -> {
              Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
              ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text(state.errorMessage ?: "Failed to load apps")
                  Spacer(Modifier.height(8.dp))
                  TextButton(onClick = viewModel::refreshApps) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Text("Retry")
                  }
                }
              }
            }
            state.apps.isEmpty() -> {
              Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text =
                    if (state.allAppsCount == 0) stringResource(R.string.no_apps_found)
                    else stringResource(R.string.no_search_results),
                  style = MaterialTheme.typography.bodyLarge,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            else -> {
              LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(state.settings.gridColumns.coerceIn(3, 6)),
                contentPadding = PaddingValues(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier =
                  Modifier.weight(1f)
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                      var dragSum = 0f
                      detectVerticalDragGestures(
                        onDragStart = { dragSum = 0f },
                        onVerticalDrag = { _, delta ->
                          if (
                            gridState.firstVisibleItemIndex == 0 &&
                              gridState.firstVisibleItemScrollOffset == 0
                          ) {
                            dragSum += delta
                            if (dragSum > 76f) onClose()
                          } else {
                            dragSum = 0f
                          }
                        },
                      )
                    }
                    .testTag("drawer_apps_grid"),
              ) {
                if (state.searchQuery.isBlank() && state.suggestedApps.isNotEmpty()) {
                  item(
                    key = "drawer_suggested_row",
                    span = { GridItemSpan(maxLineSpan) },
                  ) {
                    Column(
                      modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                      verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                      Surface(
                        shape = RoundedCornerShape(26.dp),
                        color =
                          MaterialTheme.colorScheme.surfaceContainerHighest.copy(
                            alpha = if (frosted) 0.52f else 0.78f
                          ),
                        modifier = Modifier.fillMaxWidth().testTag("drawer_suggested_row"),
                      ) {
                        val cols = state.settings.gridColumns.coerceIn(3, 6)
                        Row(
                          modifier =
                            Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 12.dp),
                          horizontalArrangement = Arrangement.spacedBy(4.dp),
                          verticalAlignment = Alignment.Top,
                        ) {
                          for (i in 0 until cols) {
                            val app = state.suggestedApps.getOrNull(i)
                            if (app != null) {
                              AppIconTile(
                                label = app.label,
                                componentKey = app.componentKey,
                                iconSize = state.settings.iconSizeDp.dp,
                                iconShape = state.settings.iconShape,
                                showLabel = state.settings.drawerShowLabels,
                                useThemedIcons = false,
                                loadIcon = viewModel::loadIcon,
                                loadThemedGlyph = viewModel::loadThemedGlyph,
                                onClick = { viewModel.launchApp(app) },
                                onLongClick = {},
                                onLongClickWithAnchor = { anchor ->
                                  viewModel.showAppMenu(app, anchor)
                                },
                                modifier = Modifier.weight(1f),
                                testTag = "drawer_suggested_${app.componentKey}",
                              )
                            } else {
                              Spacer(Modifier.weight(1f))
                            }
                          }
                        }
                      }
                      HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
                      )
                    }
                  }
                }

                items(state.apps, key = { it.componentKey }) { app ->
                  AppIconTile(
                    label = app.label,
                    componentKey = app.componentKey,
                    iconSize = state.settings.iconSizeDp.dp,
                    iconShape = state.settings.iconShape,
                    showLabel = state.settings.drawerShowLabels,
                    useThemedIcons = false,
                    loadIcon = viewModel::loadIcon,
                    loadThemedGlyph = viewModel::loadThemedGlyph,
                    onClick = { viewModel.launchApp(app) },
                    onLongClick = {},
                    onLongClickWithAnchor = { anchor -> viewModel.showAppMenu(app, anchor) },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "drawer_app_${app.componentKey}",
                  )
                }
              }
            }
          }

          // Invisible bottom swipe-up-to-go-home gesture zone (no drawn overlapping pill)
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .height(22.dp)
                .swipeUpToGoHome(onGoHome = onClose)
          )
        }
      }
    }
  }

  state.selectedAppMenu?.let { selection ->
    val app = selection.app
    val widgetCount = viewModel.widgetCountForPackage(app.packageName)
    val popupWidthPx = with(density) { 248.dp.roundToPx() }
    val shortcutRows = app.shortcuts.take(4).size
    val actionRows = 3 + (if (widgetCount > 0) 1 else 0) + (if (!app.isSystemApp) 1 else 0)
    val estimatedHeightDp =
      (24 + actionRows * 48 + if (shortcutRows > 0) 18 + shortcutRows * 50 else 0).dp
    val popupHeightPx = with(density) { estimatedHeightDp.roundToPx() }
    val marginPx = with(density) { 14.dp.roundToPx() }
    val clampedOffset =
      computeClampedPopupOffset(
        anchorRoot = selection.anchorOffset,
        rootSize = drawerRootSize,
        popupWidthPx = popupWidthPx,
        popupHeightPx = popupHeightPx,
        edgeMarginPx = marginPx,
      )

    Popup(
      alignment = Alignment.TopStart,
      offset = clampedOffset,
      onDismissRequest = viewModel::dismissAppMenu,
      properties = PopupProperties(focusable = true),
    ) {
      PixelAppPopupMenu(
        appLabel = app.label,
        shortcuts = app.shortcuts,
        widgetCount = widgetCount,
        isSystemApp = app.isSystemApp,
        showBottomCaret = clampedOffset.y < selection.anchorOffset.y,
        onLaunchShortcut = { shortcut ->
          viewModel.dismissAppMenu()
          viewModel.launchShortcut(shortcut)
        },
        onOpenWidgets = {
          viewModel.dismissAppMenu()
          onOpenWidgets(app.packageName)
        },
        onAppInfo = { viewModel.openAppInfo(app) },
        onPinToHome = { viewModel.pinToHome(app, targetPage = currentHomePage, toDock = false) },
        onPinToDock = { viewModel.pinToHome(app, targetPage = 0, toDock = true) },
        onUninstall = { viewModel.requestUninstall(app) },
      )
    }
  }
}
