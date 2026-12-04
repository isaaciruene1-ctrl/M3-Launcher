package com.example.presentation.style

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.LauncherConstants
import com.example.domain.model.AccentPreset
import com.example.domain.model.HomeItem
import com.example.domain.model.IconShapeOption
import com.example.domain.model.ThemeMode
import com.example.presentation.components.AppIconVisual
import com.example.system.wallpaper.CuratedWallpaper
import com.example.ui.theme.buildTonalColorScheme
import com.example.util.swipeBackFromSides
import com.example.util.swipeUpToGoHome
import com.example.util.toComposeShape
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WallpaperStyleScreen(
  viewModel: WallpaperStyleViewModel,
  onBack: () -> Unit,
  onGoHome: () -> Unit = onBack,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  val context = LocalContext.current
  val settings = state.settings

  var colorTabIndex by remember(settings.useDynamicColors) {
    mutableIntStateOf(if (settings.useDynamicColors) 0 else 1)
  }
  var showWallpaperPickerSheet by remember { mutableStateOf(false) }

  val photoPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia(),
      onResult = { uri ->
        if (uri != null) {
          showWallpaperPickerSheet = false
          viewModel.beginPickedPhotoCrop(uri)
        }
      },
    )

  BackHandler {
    if (state.stagedCrop != null) {
      viewModel.dismissCrop()
    } else {
      onBack()
    }
  }

  LaunchedEffect(Unit) {
    viewModel.messages.collect { msg -> snackbarHostState.showSnackbar(msg) }
  }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .swipeBackFromSides(edgeOnly = false, onBack = onBack)
  ) {
    Scaffold(
      containerColor = MaterialTheme.colorScheme.surface,
      topBar = {
        TopAppBar(
          title = {
            Text(
              text = stringResource(R.string.wallpaper_style_title),
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Medium,
            )
          },
          navigationIcon = {
            IconButton(onClick = onBack, modifier = Modifier.testTag("wallpaper_style_back")) {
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
              .height(20.dp)
              .swipeUpToGoHome(onGoHome = onGoHome)
        )
      },
    ) { innerPadding ->
      LazyColumn(
        modifier =
          Modifier.fillMaxSize()
            .padding(innerPadding)
            .widthIn(max = 760.dp)
            .testTag("wallpaper_style_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
      ) {
        // 1. Centered Home-screen-only header + large live Home screen preview card
        item(key = "home_preview_card") {
          Column(
            modifier = Modifier.fillMaxWidth().testTag("wallpaper_live_preview"),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = "Home screen",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Medium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(bottom = 12.dp),
            )

            Surface(
              shape = RoundedCornerShape(28.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              tonalElevation = 2.dp,
              modifier = Modifier.widthIn(max = 304.dp).fillMaxWidth(0.76f),
            ) {
              HomeScreenMiniPreview(
                state = state,
                loadIcon = viewModel::loadIcon,
                loadThemedGlyph = viewModel::loadThemedGlyph,
                modifier = Modifier.fillMaxWidth().aspectRatio(0.55f),
              )
            }
          }
        }

        if (state.isApplyingWallpaper) {
          item(key = "applying_indicator") {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
          }
        }

        // 2. Horizontal photographic wallpaper preset strip + "More wallpapers"
        item(key = "wallpaper_strip_card") {
          Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                items(state.curatedWallpapers, key = { it.id }) { preset ->
                  CuratedStripThumbnail(
                    preset = preset,
                    selected =
                      settings.wallpaperPresetId == preset.id &&
                        settings.customWallpaperPath == null,
                    viewModel = viewModel,
                    onClick = { viewModel.beginPresetCrop(preset) },
                  )
                }
              }

              Row(
                modifier =
                  Modifier.clip(RoundedCornerShape(20.dp))
                    .clickable { showWallpaperPickerSheet = true }
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .testTag("change_wallpaper_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.PhotoLibrary,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = "More wallpapers",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Medium,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        }

        // 3. Pixel Segmented Pills: "Wallpaper colors" | "Basic colors" + Rounded-Square Split Color Tiles
        item(key = "colors_section") {
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              ColorModePillTab(
                label = "Wallpaper colors",
                selected = colorTabIndex == 0,
                onClick = {
                  colorTabIndex = 0
                  viewModel.setUseDynamicColors(true)
                },
                modifier = Modifier.weight(1f).testTag("style_tab_wallpaper_colors"),
              )
              ColorModePillTab(
                label = "Basic colors",
                selected = colorTabIndex == 1,
                onClick = {
                  colorTabIndex = 1
                  viewModel.setUseDynamicColors(false)
                },
                modifier = Modifier.weight(1f).testTag("style_tab_basic_colors"),
              )
            }

            if (colorTabIndex == 0) {
              val activeSeed =
                settings.wallpaperSeedColorHex ?: state.wallpaperColorPalette.firstOrNull()
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                state.wallpaperColorPalette.forEachIndexed { idx, seedHex ->
                  val isSelected = settings.useDynamicColors && activeSeed == seedHex
                  RoundedColorBubbleTile(
                    seedColor = Color(seedHex),
                    selected = isSelected,
                    contentDescription = "Wallpaper palette ${idx + 1}",
                    onClick = { viewModel.selectWallpaperColorBubble(seedHex) },
                    modifier = Modifier.weight(1f).testTag("wallpaper_color_bubble_$idx"),
                  )
                }
              }
            } else {
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                maxItemsInEachRow = 4,
                modifier = Modifier.fillMaxWidth(),
              ) {
                AccentPreset.entries.forEach { preset ->
                  val selected = !settings.useDynamicColors && settings.accentPreset == preset
                  RoundedColorBubbleTile(
                    seedColor = Color(preset.swatchHex),
                    isMonochrome = preset == AccentPreset.MONOCHROME,
                    selected = selected,
                    contentDescription = preset.label,
                    onClick = { viewModel.selectAccentPreset(preset) },
                    modifier = Modifier.weight(1f).testTag("accent_swatch_${preset.name}"),
                  )
                }
              }
            }
          }
        }

        // 4. Explicit 3-way Theme selector (Light / Dark / System default) & Themed icons toggle
        item(key = "theme_and_icons_toggles") {
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text(
                text = "Theme",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                ThemeMode.entries.forEach { mode ->
                  val label =
                    when (mode) {
                      ThemeMode.LIGHT -> "Light"
                      ThemeMode.DARK -> "Dark"
                      ThemeMode.SYSTEM -> "System default"
                    }
                  FilterChip(
                    selected = settings.themeMode == mode,
                    onClick = { viewModel.setThemeMode(mode) },
                    label = {
                      Text(
                        text = label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    },
                    modifier = Modifier.weight(1f).testTag("theme_mode_${mode.name}"),
                  )
                }
              }
            }

            HorizontalDivider(
              color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
            )

            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(16.dp))
                  .clickable { viewModel.setUseThemedIcons(!settings.useThemedIcons) }
                  .padding(horizontal = 4.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
                Text(
                  text = "Themed icons",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Medium,
                )
                Text(
                  text = "Applies to home screen icons",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = settings.useThemedIcons,
                onCheckedChange = viewModel::setUseThemedIcons,
                modifier = Modifier.testTag("style_switch_themed_icons"),
              )
            }
          }
        }

        // 5. Icon Shape & Dynamic Display-Aware App Grid
        item(key = "shape_and_grid") {
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(
                text = "Icon shape",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
              )
              LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(IconShapeOption.entries, key = { it.name }) { shapeOption ->
                  val selected = settings.iconShape == shapeOption
                  Surface(
                    shape = RoundedCornerShape(18.dp),
                    color =
                      if (selected) MaterialTheme.colorScheme.primaryContainer
                      else MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier =
                      Modifier.clip(RoundedCornerShape(18.dp))
                        .clickable { viewModel.setIconShape(shapeOption) }
                        .testTag("style_icon_shape_${shapeOption.name}"),
                  ) {
                    Column(
                      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                      verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Box(
                        modifier =
                          Modifier.size(28.dp)
                            .clip(shapeOption.toComposeShape())
                            .background(
                              if (selected) MaterialTheme.colorScheme.primary
                              else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            )
                      )
                      Text(
                        text = shapeOption.label,
                        style = MaterialTheme.typography.labelMedium,
                        color =
                          if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                          else MaterialTheme.colorScheme.onSurface,
                      )
                    }
                  }
                }
              }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text(
                text = "App grid",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
              )
              BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val widthDp = maxWidth.value
                val availablePresets =
                  remember(widthDp) {
                    LauncherConstants.VALID_GRID_PRESETS
                      .filter { (cols, _) -> widthDp >= cols * 56f }
                      .ifEmpty { listOf(4 to 5, 4 to 6) }
                  }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  availablePresets.forEach { (cols, rows) ->
                    val selected = settings.gridColumns == cols && settings.gridRows == rows
                    FilterChip(
                      selected = selected,
                      onClick = { viewModel.setAppGrid(cols, rows) },
                      label = { Text("${cols}×${rows}") },
                      modifier = Modifier.testTag("style_grid_${cols}x${rows}"),
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showWallpaperPickerSheet) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { showWallpaperPickerSheet = false },
      sheetState = sheetState,
      containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
      shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
      modifier = Modifier.testTag("change_wallpaper_sheet"),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Wallpapers",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
          )
          TextButton(
            onClick = {
              runCatching { context.startActivity(viewModel.systemWallpaperIntent()) }
            }
          ) {
            Text("Device wallpapers")
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
          }
        }

        Spacer(Modifier.height(10.dp))

        LazyVerticalGrid(
          columns = GridCells.Fixed(3),
          contentPadding = PaddingValues(bottom = 24.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxWidth().height(420.dp),
        ) {
          item(key = "my_photos") {
            Surface(
              shape = RoundedCornerShape(20.dp),
              color = MaterialTheme.colorScheme.primaryContainer,
              modifier =
                Modifier.aspectRatio(0.66f)
                  .clip(RoundedCornerShape(20.dp))
                  .clickable {
                    photoPickerLauncher.launch(
                      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                  }
                  .testTag("wallpaper_photo_picker_button"),
            ) {
              Column(
                modifier = Modifier.fillMaxSize().padding(10.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Icon(
                  Icons.Rounded.PhotoLibrary,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.size(28.dp),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                  text = "My photos",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }

          items(state.curatedWallpapers, key = { it.id }) { preset ->
            UnsplashWallpaperGridTile(
              preset = preset,
              selected =
                settings.wallpaperPresetId == preset.id && settings.customWallpaperPath == null,
              viewModel = viewModel,
              onSelect = {
                showWallpaperPickerSheet = false
                viewModel.beginPresetCrop(preset)
              },
            )
          }
        }
      }
    }
  }

  state.stagedCrop?.let { candidate ->
    WallpaperCropPreviewDialog(
      candidate = candidate,
      state = state,
      loadIcon = viewModel::loadIcon,
      loadThemedGlyph = viewModel::loadThemedGlyph,
      onCancel = viewModel::dismissCrop,
      onApply = { scale, offsetXFraction, offsetYFraction, viewportAspect ->
        viewModel.applyStagedCrop(scale, offsetXFraction, offsetYFraction, viewportAspect)
      },
    )
  }
}

@Composable
private fun CuratedStripThumbnail(
  preset: CuratedWallpaper,
  selected: Boolean,
  viewModel: WallpaperStyleViewModel,
  onClick: () -> Unit,
) {
  val thumb by
    produceState<Bitmap?>(
      initialValue = remember(preset.id) { viewModel.renderCuratedFallbackThumbnail(preset) },
      key1 = preset.id,
    ) {
      value = viewModel.loadCuratedThumbnailAsync(preset)
    }

  Box(
    modifier =
      Modifier.size(width = 76.dp, height = 112.dp)
        .clip(RoundedCornerShape(18.dp))
        .then(
          if (selected) {
            Modifier.border(
              width = 2.5.dp,
              color = MaterialTheme.colorScheme.primary,
              shape = RoundedCornerShape(18.dp),
            )
          } else {
            Modifier
          }
        )
        .clickable(onClick = onClick)
        .testTag("wallpaper_strip_${preset.id}")
  ) {
    thumb?.let { bmp ->
      Image(
        bitmap = bmp.asImageBitmap(),
        contentDescription = preset.title,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    }
    if (selected) {
      Surface(
        modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(20.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
      ) {
        Icon(
          Icons.Rounded.Check,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onPrimary,
          modifier = Modifier.padding(3.dp),
        )
      }
    }
  }
}

@Composable
private fun UnsplashWallpaperGridTile(
  preset: CuratedWallpaper,
  selected: Boolean,
  viewModel: WallpaperStyleViewModel,
  onSelect: () -> Unit,
) {
  val thumb by
    produceState<Bitmap?>(
      initialValue = remember(preset.id) { viewModel.renderCuratedFallbackThumbnail(preset) },
      key1 = preset.id,
    ) {
      value = viewModel.loadCuratedThumbnailAsync(preset)
    }

  Box(
    modifier =
      Modifier.aspectRatio(0.66f)
        .clip(RoundedCornerShape(20.dp))
        .then(
          if (selected) {
            Modifier.border(
              width = 3.dp,
              color = MaterialTheme.colorScheme.primary,
              shape = RoundedCornerShape(20.dp),
            )
          } else {
            Modifier
          }
        )
        .clickable(onClick = onSelect)
        .testTag("wallpaper_preset_${preset.id}")
  ) {
    thumb?.let { bmp ->
      Image(
        bitmap = bmp.asImageBitmap(),
        contentDescription = preset.title,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    }
    if (selected) {
      Surface(
        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(22.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
      ) {
        Icon(
          Icons.Rounded.Check,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onPrimary,
          modifier = Modifier.padding(3.dp),
        )
      }
    }
    Text(
      text = preset.title,
      style = MaterialTheme.typography.labelSmall,
      color = Color.White,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier =
        Modifier.align(Alignment.BottomStart)
          .fillMaxWidth()
          .background(Color.Black.copy(alpha = 0.40f))
          .padding(horizontal = 8.dp, vertical = 4.dp),
    )
  }
}

@Composable
private fun WallpaperCropPreviewDialog(
  candidate: WallpaperCropCandidate,
  state: WallpaperStyleUiState,
  loadIcon: suspend (String) -> Bitmap?,
  loadThemedGlyph: suspend (String) -> Bitmap?,
  onCancel: () -> Unit,
  onApply: (scale: Float, offsetXFraction: Float, offsetYFraction: Float, viewportAspect: Float) -> Unit,
) {
  val density = LocalDensity.current
  val viewportAspect = 0.56f
  var zoom by remember(candidate) { mutableFloatStateOf(1f) }
  var panX by remember(candidate) { mutableFloatStateOf(0f) }
  var panY by remember(candidate) { mutableFloatStateOf(0f) }
  val panBounds = remember(candidate) { FloatArray(2) }

  Dialog(
    onDismissRequest = onCancel,
    properties =
      DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
  ) {
    BackHandler(onBack = onCancel)
    Surface(
      color = MaterialTheme.colorScheme.surfaceContainerLowest,
      modifier = Modifier.fillMaxSize().testTag("wallpaper_crop_dialog"),
    ) {
      Column(
        modifier =
          Modifier.fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = "Home screen",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = "Pinch & drag to adjust wallpaper",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(top = 2.dp, bottom = 12.dp),
        )

        BoxWithConstraints(
          modifier = Modifier.weight(1f).fillMaxWidth(),
          contentAlignment = Alignment.Center,
        ) {
          val maxW = maxWidth
          val maxH = maxHeight
          val frameW = minOf(maxW, maxH * viewportAspect)
          val frameH = frameW / viewportAspect
          val vpWPx = with(density) { frameW.toPx() }
          val vpHPx = with(density) { frameH.toPx() }
          val srcAspect =
            candidate.sourceBitmap.width.toFloat().coerceAtLeast(1f) /
              candidate.sourceBitmap.height.toFloat().coerceAtLeast(1f)

          val baseW: Float
          val baseH: Float
          if (srcAspect > viewportAspect) {
            baseH = vpHPx
            baseW = vpHPx * srcAspect
          } else {
            baseW = vpWPx
            baseH = vpWPx / srcAspect
          }
          val computedMaxPanX = ((baseW * zoom - vpWPx) / 2f).coerceAtLeast(0f)
          val computedMaxPanY = ((baseH * zoom - vpHPx) / 2f).coerceAtLeast(0f)
          panBounds[0] = computedMaxPanX
          panBounds[1] = computedMaxPanY
          val clampedPanX = panX.coerceIn(-computedMaxPanX, computedMaxPanX)
          val clampedPanY = panY.coerceIn(-computedMaxPanY, computedMaxPanY)

          Box(
            modifier =
              Modifier.size(width = frameW, height = frameH)
                .clip(RoundedCornerShape(28.dp))
                .border(
                  width = 1.dp,
                  color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                  shape = RoundedCornerShape(28.dp),
                )
                .pointerInput(candidate, vpWPx, vpHPx) {
                  detectTransformGestures { _, pan, gestureZoom, _ ->
                    val newZoom = (zoom * gestureZoom).coerceIn(1f, 4f)
                    val curMaxX = ((baseW * newZoom - vpWPx) / 2f).coerceAtLeast(0f)
                    val curMaxY = ((baseH * newZoom - vpHPx) / 2f).coerceAtLeast(0f)
                    zoom = newZoom
                    panX = (panX + pan.x).coerceIn(-curMaxX, curMaxX)
                    panY = (panY + pan.y).coerceIn(-curMaxY, curMaxY)
                  }
                }
          ) {
            Image(
              bitmap = candidate.sourceBitmap.asImageBitmap(),
              contentDescription = candidate.title,
              contentScale = ContentScale.Crop,
              modifier =
                Modifier.fillMaxSize().graphicsLayer {
                  scaleX = zoom
                  scaleY = zoom
                  translationX = clampedPanX
                  translationY = clampedPanY
                },
            )
            // Non-interactive mini Home screen overlay
            HomeScreenMiniOverlay(
              state = state,
              loadIcon = loadIcon,
              loadThemedGlyph = loadThemedGlyph,
              modifier = Modifier.fillMaxSize(),
            )
          }
        }

        Spacer(Modifier.height(14.dp))

        Row(
          modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          OutlinedButton(
            onClick = onCancel,
            modifier = Modifier.weight(1f).testTag("wallpaper_crop_cancel"),
          ) {
            Text("Cancel")
          }
          Button(
            onClick = {
              val mX = panBounds[0]
              val mY = panBounds[1]
              val finalX = panX.coerceIn(-mX, mX)
              val finalY = panY.coerceIn(-mY, mY)
              val normX = if (mX > 0.5f) (finalX / mX).coerceIn(-1f, 1f) else 0f
              val normY = if (mY > 0.5f) (finalY / mY).coerceIn(-1f, 1f) else 0f
              onApply(zoom, normX, normY, viewportAspect)
            },
            modifier = Modifier.weight(1f).testTag("wallpaper_crop_apply"),
          ) {
            Text("Set Home screen")
          }
        }
      }
    }
  }
}

@Composable
private fun ColorModePillTab(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(28.dp),
    color =
      if (selected) MaterialTheme.colorScheme.primaryContainer
      else MaterialTheme.colorScheme.surfaceContainerLow,
    modifier =
      modifier.height(50.dp).clip(RoundedCornerShape(28.dp)).clickable(onClick = onClick),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Medium,
        color =
          if (selected) MaterialTheme.colorScheme.onPrimaryContainer
          else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun RoundedColorBubbleTile(
  seedColor: Color,
  selected: Boolean,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  isMonochrome: Boolean = false,
) {
  val previewScheme =
    remember(seedColor, isMonochrome) {
      buildTonalColorScheme(seedColor = seedColor, darkTheme = false, isMonochrome = isMonochrome)
    }
  Surface(
    shape = RoundedCornerShape(20.dp),
    color =
      if (selected) MaterialTheme.colorScheme.surfaceContainerHighest
      else MaterialTheme.colorScheme.surfaceContainerLow,
    modifier =
      modifier.aspectRatio(1f).clip(RoundedCornerShape(20.dp)).clickable(onClick = onClick),
  ) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      Box(modifier = Modifier.size(46.dp).clip(CircleShape), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          drawArc(
            color = previewScheme.primaryContainer,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset.Zero,
            size = Size(size.width, size.height),
          )
          drawArc(
            color = previewScheme.primary,
            startAngle = 90f,
            sweepAngle = 90f,
            useCenter = true,
            topLeft = Offset.Zero,
            size = Size(size.width, size.height),
          )
          drawArc(
            color = previewScheme.tertiary,
            startAngle = 0f,
            sweepAngle = 90f,
            useCenter = true,
            topLeft = Offset.Zero,
            size = Size(size.width, size.height),
          )
        }
        if (selected) {
          Surface(
            shape = CircleShape,
            color = previewScheme.primaryContainer,
            modifier = Modifier.size(20.dp),
          ) {
            Icon(
              Icons.Rounded.Check,
              contentDescription = contentDescription,
              tint = previewScheme.onPrimaryContainer,
              modifier = Modifier.padding(3.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun HomeScreenMiniPreview(
  state: WallpaperStyleUiState,
  loadIcon: suspend (String) -> Bitmap?,
  loadThemedGlyph: suspend (String) -> Bitmap?,
  modifier: Modifier = Modifier,
) {
  Box(modifier = modifier.clip(RoundedCornerShape(24.dp))) {
    PreviewWallpaperBackdrop(state = state)
    HomeScreenMiniOverlay(
      state = state,
      loadIcon = loadIcon,
      loadThemedGlyph = loadThemedGlyph,
      modifier = Modifier.fillMaxSize(),
    )
  }
}

@Composable
private fun HomeScreenMiniOverlay(
  state: WallpaperStyleUiState,
  loadIcon: suspend (String) -> Bitmap?,
  loadThemedGlyph: suspend (String) -> Bitmap?,
  modifier: Modifier = Modifier,
) {
  val settings = state.settings
  val dateLabel = remember { SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date()) }
  val cols = settings.gridColumns.coerceIn(4, 5)

  val homeShortcuts =
    remember(state.previewHomeItems) {
      state.previewHomeItems.filterIsInstance<HomeItem.AppShortcutItem>()
    }
  val dockShortcuts =
    remember(state.previewDockItems) {
      state.previewDockItems.filterIsInstance<HomeItem.AppShortcutItem>()
    }

  Column(
    modifier = modifier.background(Color.Black.copy(alpha = 0.14f)).padding(14.dp),
    verticalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = dateLabel,
        style = MaterialTheme.typography.labelMedium,
        fontSize = 11.sp,
        color = Color.White.copy(alpha = 0.94f),
      )
    }

    // Mini At-a-Glance / Pixel Clock balance spacer
    Box(
      modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
        modifier = Modifier.size(54.dp),
      ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
          val c = Offset(size.width / 2f, size.height / 2f)
          drawLine(
            color = Color(0xFF2B2B2B),
            start = c,
            end = Offset(size.width * 0.25f, size.height * 0.32f),
            strokeWidth = 4.5f,
          )
          drawLine(
            color = Color(0xFF2B2B2B),
            start = c,
            end = Offset(size.width * 0.82f, size.height * 0.62f),
            strokeWidth = 3.2f,
          )
        }
      }
    }

    // Lower home icon rows (real home icons when present, cleanly backed by installed apps)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
      ) {
        for (c in 0 until cols) {
          val shortcut = homeShortcuts.getOrNull(c)
          val fallback = state.previewApps.getOrNull(c)
          AppIconVisual(
            label = shortcut?.label ?: fallback?.label ?: "App",
            componentKey = shortcut?.componentKey ?: fallback?.componentKey ?: "preview/0/$c",
            iconSize = 26.dp,
            iconShape = settings.iconShape,
            showLabel = false,
            useThemedIcons = settings.useThemedIcons,
            loadIcon = loadIcon,
            loadThemedGlyph = loadThemedGlyph,
            modifier = Modifier.weight(1f),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
      ) {
        for (c in 0 until cols) {
          val dock = dockShortcuts.getOrNull(c)
          val fallback = state.previewApps.getOrNull(cols + c)
          AppIconVisual(
            label = dock?.label ?: fallback?.label ?: "App",
            componentKey = dock?.componentKey ?: fallback?.componentKey ?: "preview/1/$c",
            iconSize = 26.dp,
            iconShape = settings.iconShape,
            showLabel = false,
            useThemedIcons = settings.useThemedIcons,
            loadIcon = loadIcon,
            loadThemedGlyph = loadThemedGlyph,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    Surface(
      shape = RoundedCornerShape(16.dp),
      color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
      modifier = Modifier.fillMaxWidth().height(24.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          Icons.Rounded.Search,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(13.dp),
        )
      }
    }
  }
}

@Composable
private fun PreviewWallpaperBackdrop(state: WallpaperStyleUiState) {
  val activePreset =
    state.curatedWallpapers.firstOrNull { it.id == state.settings.wallpaperPresetId }
  when {
    state.activeWallpaperBitmap != null -> {
      Image(
        bitmap = state.activeWallpaperBitmap.asImageBitmap(),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    }
    activePreset != null -> {
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(
              Brush.verticalGradient(
                listOf(
                  Color(activePreset.topColor),
                  Color(activePreset.midColor),
                  Color(activePreset.bottomColor),
                )
              )
            )
      )
    }
    else -> {
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(
              Brush.verticalGradient(
                listOf(
                  MaterialTheme.colorScheme.primary.copy(alpha = 0.78f),
                  MaterialTheme.colorScheme.secondaryContainer,
                  MaterialTheme.colorScheme.tertiary.copy(alpha = 0.68f),
                )
              )
            )
      )
    }
  }
}
