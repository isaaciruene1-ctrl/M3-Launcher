package com.example.presentation.style

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.LauncherContainer
import com.example.core.LauncherResult
import com.example.domain.model.AccentPreset
import com.example.domain.model.AppInfo
import com.example.domain.model.HomeItem
import com.example.domain.model.IconShapeOption
import com.example.domain.model.LauncherSettings
import com.example.domain.model.ThemeMode
import com.example.domain.repository.AppRepository
import com.example.domain.repository.HomeRepository
import com.example.domain.repository.SettingsRepository
import com.example.system.wallpaper.CuratedWallpaper
import com.example.system.wallpaper.WallpaperManagerHelper
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface WallpaperCropCandidate {
  val sourceBitmap: Bitmap
  val title: String

  data class Preset(
    val preset: CuratedWallpaper,
    override val sourceBitmap: Bitmap,
  ) : WallpaperCropCandidate {
    override val title: String get() = preset.title
  }

  data class Photo(
    override val sourceBitmap: Bitmap,
  ) : WallpaperCropCandidate {
    override val title: String get() = "Selected photo"
  }
}

data class WallpaperStyleUiState(
  val settings: LauncherSettings = LauncherSettings(),
  val previewApps: List<AppInfo> = emptyList(),
  val previewHomeItems: List<HomeItem> = emptyList(),
  val previewDockItems: List<HomeItem> = emptyList(),
  val curatedWallpapers: List<CuratedWallpaper> = emptyList(),
  val wallpaperColorPalette: List<Long> = emptyList(),
  val activeWallpaperBitmap: Bitmap? = null,
  val stagedCrop: WallpaperCropCandidate? = null,
  val isApplyingWallpaper: Boolean = false,
)

class WallpaperStyleViewModel(
  private val settingsRepository: SettingsRepository,
  private val appRepository: AppRepository,
  private val homeRepository: HomeRepository,
  private val wallpaperHelper: WallpaperManagerHelper,
) : ViewModel() {

  private val activeBitmap = MutableStateFlow<Bitmap?>(null)
  private val importedPalette = MutableStateFlow<List<Long>>(emptyList())
  private val systemPalette = MutableStateFlow<List<Long>>(emptyList())
  private val stagedCrop = MutableStateFlow<WallpaperCropCandidate?>(null)
  private val isApplying = MutableStateFlow(false)
  private val _messages = MutableSharedFlow<String>()
  val messages = _messages.asSharedFlow()

  private val fallbackPalette =
    listOf(0xFF3B6951L, 0xFF345CA8L, 0xFF6750A4L, 0xFF8F4B36L)

  val uiState: StateFlow<WallpaperStyleUiState> =
    combine(
      settingsRepository.settings,
      appRepository.appsState,
      homeRepository.homeLayout,
      activeBitmap,
      combine(importedPalette, systemPalette, stagedCrop, isApplying) { imp, sys, crop, app ->
        listOf(imp, sys, crop, app)
      },
    ) { settings, appsResult, homeLayout, activeBmp, meta ->
      @Suppress("UNCHECKED_CAST")
      val impPalette = meta[0] as List<Long>
      @Suppress("UNCHECKED_CAST")
      val sysPalette = meta[1] as List<Long>
      val cropCandidate = meta[2] as WallpaperCropCandidate?
      val applying = meta[3] as Boolean

      val apps = (appsResult as? LauncherResult.Success)?.data.orEmpty().take(10)
      val activePreset = wallpaperHelper.findCurated(settings.wallpaperPresetId)
      val rawPalette =
        when {
          impPalette.isNotEmpty() -> impPalette
          activePreset != null -> activePreset.extractedPalette
          sysPalette.isNotEmpty() -> sysPalette
          else -> fallbackPalette
        }
      val palette = (rawPalette + fallbackPalette).distinct().take(4)

      WallpaperStyleUiState(
        settings = settings,
        previewApps = apps,
        previewHomeItems = homeLayout.pages.firstOrNull()?.items.orEmpty(),
        previewDockItems = homeLayout.dockItems,
        curatedWallpapers = wallpaperHelper.curatedWallpapers,
        wallpaperColorPalette = palette,
        activeWallpaperBitmap = activeBmp,
        stagedCrop = cropCandidate,
        isApplyingWallpaper = applying,
      )
    }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WallpaperStyleUiState())

  init {
    systemPalette.value = wallpaperHelper.readSystemWallpaperPalette()
    viewModelScope.launch {
      settingsRepository.settings.collect { s ->
        val bmp =
          wallpaperHelper.loadActiveWallpaperBitmap(
            presetId = s.wallpaperPresetId,
            customPath = s.customWallpaperPath,
          )
        activeBitmap.value = bmp
        if (bmp != null && importedPalette.value.isEmpty() && s.customWallpaperPath != null) {
          importedPalette.value = wallpaperHelper.extractPaletteFromBitmap(bmp)
        }
      }
    }
  }

  suspend fun loadIcon(componentKey: String): Bitmap? = appRepository.getAppIcon(componentKey)

  suspend fun loadThemedGlyph(componentKey: String): Bitmap? =
    appRepository.getThemedGlyph(componentKey)

  suspend fun loadCuratedThumbnailAsync(preset: CuratedWallpaper): Bitmap =
    wallpaperHelper.loadPresetWallpaperBitmap(preset, thumbnailOnly = true)

  fun renderCuratedFallbackThumbnail(preset: CuratedWallpaper): Bitmap =
    wallpaperHelper.renderCuratedBitmap(preset, width = 220, height = 360)

  fun beginPresetCrop(preset: CuratedWallpaper) {
    viewModelScope.launch {
      isApplying.value = true
      val bmp = wallpaperHelper.loadPresetWallpaperBitmap(preset, thumbnailOnly = false)
      stagedCrop.value = WallpaperCropCandidate.Preset(preset = preset, sourceBitmap = bmp)
      isApplying.value = false
    }
  }

  fun beginPickedPhotoCrop(uri: Uri) {
    viewModelScope.launch {
      isApplying.value = true
      wallpaperHelper
        .stagePickedPhotoBitmap(uri)
        .onSuccess { bmp ->
          stagedCrop.value = WallpaperCropCandidate.Photo(sourceBitmap = bmp)
        }
        .onFailure { err ->
          _messages.emit(err.message ?: "Unable to open selected photo")
        }
      isApplying.value = false
    }
  }

  fun dismissCrop() {
    stagedCrop.value = null
  }

  fun applyStagedCrop(
    scale: Float,
    offsetXFraction: Float,
    offsetYFraction: Float,
    viewportAspect: Float,
  ) {
    val candidate = stagedCrop.value ?: return
    stagedCrop.value = null
    viewModelScope.launch {
      isApplying.value = true
      val isPhoto = candidate is WallpaperCropCandidate.Photo
      wallpaperHelper
        .cropAndApplyHomeWallpaper(
          sourceBitmap = candidate.sourceBitmap,
          scale = scale,
          offsetXFraction = offsetXFraction,
          offsetYFraction = offsetYFraction,
          viewportAspect = viewportAspect,
          saveToCustomFile = isPhoto,
        )
        .onSuccess { result ->
          val presetCandidate = candidate as? WallpaperCropCandidate.Preset
          val filePath = result?.filePath?.takeIf { it.isNotBlank() }
          val extracted =
            result?.palette?.ifEmpty {
              presetCandidate?.preset?.extractedPalette ?: fallbackPalette
            } ?: (presetCandidate?.preset?.extractedPalette ?: fallbackPalette)

          importedPalette.value = extracted
          settingsRepository.updateWallpaperSelection(
            presetId = presetCandidate?.preset?.id,
            customPath = filePath,
            seedColorHex = extracted.firstOrNull(),
          )
          settingsRepository.updateUseDynamicColors(true)
          if (presetCandidate != null) {
            settingsRepository.updateAccentPreset(presetCandidate.preset.suggestedAccent)
            _messages.emit("Applied ${presetCandidate.preset.title} to Home screen")
          } else {
            _messages.emit("Applied Home screen wallpaper")
          }
        }
        .onFailure { err ->
          _messages.emit(err.message ?: "Unable to apply wallpaper")
        }
      isApplying.value = false
    }
  }

  fun selectWallpaperColorBubble(colorHex: Long) {
    viewModelScope.launch {
      settingsRepository.updateUseDynamicColors(true)
      settingsRepository.updateWallpaperSeedColorHex(colorHex)
    }
  }

  fun selectAccentPreset(preset: AccentPreset) {
    viewModelScope.launch {
      settingsRepository.updateUseDynamicColors(false)
      settingsRepository.updateWallpaperSeedColorHex(null)
      settingsRepository.updateAccentPreset(preset)
    }
  }

  fun setUseDynamicColors(enabled: Boolean) {
    viewModelScope.launch {
      settingsRepository.updateUseDynamicColors(enabled)
      if (!enabled) {
        settingsRepository.updateWallpaperSeedColorHex(null)
      }
    }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { settingsRepository.updateThemeMode(mode) }
  }

  fun setUseThemedIcons(enabled: Boolean) {
    viewModelScope.launch { settingsRepository.updateUseThemedIcons(enabled) }
  }

  fun setIconShape(shape: IconShapeOption) {
    viewModelScope.launch { settingsRepository.updateIconShape(shape) }
  }

  fun setAppGrid(columns: Int, rows: Int) {
    viewModelScope.launch { settingsRepository.updateGridSize(columns, rows) }
  }

  fun systemWallpaperIntent(): Intent = wallpaperHelper.createSystemWallpaperPickerIntent()

  class Factory(private val container: LauncherContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
      WallpaperStyleViewModel(
        settingsRepository = container.settingsRepository,
        appRepository = container.appRepository,
        homeRepository = container.homeRepository,
        wallpaperHelper = container.wallpaperManagerHelper,
      ) as T
  }
}
