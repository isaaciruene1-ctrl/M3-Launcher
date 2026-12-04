package com.example

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.presentation.drawer.AppDrawerSheet
import com.example.presentation.drawer.DrawerViewModel
import com.example.presentation.home.HomeScreen
import com.example.presentation.home.HomeViewModel
import com.example.presentation.search.SearchOverlay
import com.example.presentation.search.SearchViewModel
import com.example.presentation.settings.SettingsScreen
import com.example.presentation.settings.SettingsViewModel
import com.example.presentation.style.WallpaperStyleScreen
import com.example.presentation.style.WallpaperStyleViewModel
import com.example.presentation.widgets.WidgetPickerBottomSheet
import com.example.presentation.widgets.WidgetViewModel
import com.example.system.packages.PackageChangeReceiver
import com.example.ui.theme.M3LauncherTheme
import kotlinx.coroutines.launch

sealed class LauncherRoute(val route: String) {
  data object Home : LauncherRoute("home")
  data object WallpaperStyle : LauncherRoute("wallpaper_style")
  data object Settings : LauncherRoute("settings")
}

class MainActivity : ComponentActivity() {

  private val container by lazy { (application as M3LauncherApp).container }

  private val homeViewModel: HomeViewModel by viewModels { HomeViewModel.Factory(container) }
  private val drawerViewModel: DrawerViewModel by viewModels { DrawerViewModel.Factory(container) }
  private val searchViewModel: SearchViewModel by viewModels { SearchViewModel.Factory(container) }
  private val widgetViewModel: WidgetViewModel by viewModels { WidgetViewModel.Factory(container) }
  private val settingsViewModel: SettingsViewModel by viewModels {
    SettingsViewModel.Factory(container)
  }
  private val wallpaperStyleViewModel: WallpaperStyleViewModel by viewModels {
    WallpaperStyleViewModel.Factory(container)
  }

  private var packageChangeReceiver: PackageChangeReceiver? = null
  private var isDrawerOpen by mutableStateOf(false)
  private var isSearchOpen by mutableStateOf(false)
  private var isWidgetsSheetOpen by mutableStateOf(false)
  private var widgetTargetPage by mutableIntStateOf(0)

  private val defaultHomeLauncher =
    registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
      homeViewModel.refreshDefaultLauncherStatus()
      settingsViewModel.refreshDefaultLauncherStatus()
    }

  private val voiceSearchLauncher =
    registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
      if (result.resultCode == Activity.RESULT_OK) {
        val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        val spoken = matches?.firstOrNull().orEmpty()
        if (spoken.isNotBlank()) {
          searchViewModel.updateQuery(spoken)
          isSearchOpen = true
        }
      }
    }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    packageChangeReceiver =
      PackageChangeReceiver { pkg, _ ->
          container.appRepository.onPackageBroadcast(pkg)
          homeViewModel.refreshAll(forceAppsReload = true)
        }
        .also { it.register(this) }

    setContent {
      val settings by
        container.settingsRepository.settings.collectAsStateWithLifecycle(
          initialValue = com.example.domain.model.LauncherSettings()
        )
      val navController = rememberNavController()

      M3LauncherTheme(
        themeMode = settings.themeMode,
        useDynamicColors = settings.useDynamicColors,
        accentPreset = settings.accentPreset,
        wallpaperSeedColorHex = settings.wallpaperSeedColorHex,
      ) {
        Box(modifier = Modifier.fillMaxSize()) {
          val navSpringSpec =
            spring<IntOffset>(
              dampingRatio = Spring.DampingRatioNoBouncy,
              stiffness = Spring.StiffnessMediumLow,
            )
          NavHost(
            navController = navController,
            startDestination = LauncherRoute.Home.route,
            enterTransition = {
              slideInHorizontally(animationSpec = navSpringSpec) { it / 5 } +
                fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMedium))
            },
            exitTransition = {
              slideOutHorizontally(animationSpec = navSpringSpec) { -it / 8 } +
                fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMedium))
            },
            popEnterTransition = {
              slideInHorizontally(animationSpec = navSpringSpec) { -it / 6 } +
                fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMedium))
            },
            popExitTransition = {
              slideOutHorizontally(animationSpec = navSpringSpec) { it / 5 } +
                fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMedium))
            },
          ) {
            composable(LauncherRoute.Home.route) {
              val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
              val density = LocalDensity.current
              var pagerProgress by remember { mutableFloatStateOf(0f) }
              var pagerPageCount by remember { mutableIntStateOf(1) }

              val shouldBlurBackdrop =
                (isDrawerOpen && settings.useDrawerBlur) || isWidgetsSheetOpen
              val homeBlurRadius by
                animateDpAsState(
                  targetValue = if (shouldBlurBackdrop) 28.dp else 0.dp,
                  animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                  label = "homeBackdropBlur",
                )
              val wallpaperZoom by
                animateFloatAsState(
                  targetValue = if (isDrawerOpen || isWidgetsSheetOpen) 1.07f else 1.0f,
                  animationSpec =
                    spring(
                      dampingRatio = Spring.DampingRatioNoBouncy,
                      stiffness = Spring.StiffnessMediumLow,
                    ),
                  label = "wallpaperZoom",
                )
              val homeScale by
                animateFloatAsState(
                  targetValue = if (isDrawerOpen) 0.95f else 1f,
                  animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                  label = "homeScale",
                )
              val homeAlpha by
                animateFloatAsState(
                  targetValue = if (isDrawerOpen) 0.30f else 1f,
                  animationSpec = spring(stiffness = Spring.StiffnessMedium),
                  label = "homeAlpha",
                )

              val closeAllOverlays = {
                isDrawerOpen = false
                isSearchOpen = false
                isWidgetsSheetOpen = false
              }

              val slideSpringSpec =
                spring<IntOffset>(
                  dampingRatio = Spring.DampingRatioNoBouncy,
                  stiffness = Spring.StiffnessMediumLow,
                )

              // Full-bleed edge-to-edge parallax & zoom wallpaper backdrop (never scaled below 1.0x)
              Box(
                modifier =
                  Modifier.fillMaxSize()
                    .then(
                      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && homeBlurRadius > 0.dp) {
                        Modifier.blur(homeBlurRadius)
                      } else {
                        Modifier
                      }
                    )
              ) {
                homeState.activeWallpaperBitmap?.let { bmp ->
                  val maxParallaxShiftPx = with(density) { 18.dp.toPx() }
                  val normalizedProgress =
                    if (pagerPageCount > 1) (pagerProgress / (pagerPageCount - 1)).coerceIn(0f, 1f)
                    else 0.5f
                  val parallaxTx = -((normalizedProgress - 0.5f) * 2f * maxParallaxShiftPx)
                  Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier =
                      Modifier.fillMaxSize().graphicsLayer {
                        val overscanScale = 1.12f * wallpaperZoom
                        scaleX = overscanScale
                        scaleY = overscanScale
                        translationX = parallaxTx
                      },
                  )
                }

                Box(
                  modifier =
                    Modifier.fillMaxSize()
                      .background(
                        Brush.verticalGradient(
                          colors =
                            listOf(
                              Color.Black.copy(alpha = 0.20f),
                              Color.Black.copy(alpha = 0.06f),
                              Color.Black.copy(alpha = 0.26f),
                            )
                        )
                      )
                )
              }

              // Foreground home icons & widgets scale softly when drawer opens
              Box(
                modifier =
                  Modifier.fillMaxSize()
                    .graphicsLayer {
                      scaleX = homeScale
                      scaleY = homeScale
                      alpha = homeAlpha
                    }
                    .then(
                      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && homeBlurRadius > 0.dp) {
                        Modifier.blur(homeBlurRadius)
                      } else {
                        Modifier
                      }
                    )
              ) {
                HomeScreen(
                  viewModel = homeViewModel,
                  widgetHost = container.widgetHost,
                  onOpenDrawer = {
                    isSearchOpen = false
                    isWidgetsSheetOpen = false
                    isDrawerOpen = true
                  },
                  onOpenSearch = {
                    isDrawerOpen = false
                    isWidgetsSheetOpen = false
                    isSearchOpen = true
                  },
                  onVoiceSearch = ::launchVoiceSearch,
                  onLensSearch = ::launchGoogleLens,
                  onOpenWallpaperStyle = {
                    closeAllOverlays()
                    navController.navigate(LauncherRoute.WallpaperStyle.route)
                  },
                  onOpenWidgets = { page, filterPackage ->
                    widgetTargetPage = page
                    widgetViewModel.setPackageFilter(filterPackage)
                    closeAllOverlays()
                    isWidgetsSheetOpen = true
                  },
                  onOpenSettings = {
                    closeAllOverlays()
                    navController.navigate(LauncherRoute.Settings.route)
                  },
                  onParallaxChanged = { progress, count ->
                    pagerProgress = progress
                    pagerPageCount = count
                  },
                )
              }

              AnimatedVisibility(
                visible = isDrawerOpen,
                enter =
                  slideInVertically(
                    animationSpec = slideSpringSpec,
                    initialOffsetY = { (it * 0.42f).toInt() },
                  ) + fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMedium)),
                exit =
                  slideOutVertically(
                    animationSpec = slideSpringSpec,
                    targetOffsetY = { (it * 0.42f).toInt() },
                  ) + fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMedium)),
              ) {
                AppDrawerSheet(
                  viewModel = drawerViewModel,
                  currentHomePage = homeState.currentPage,
                  onOpenWidgets = { filterPackage ->
                    widgetTargetPage = homeState.currentPage
                    widgetViewModel.setPackageFilter(filterPackage)
                    isDrawerOpen = false
                    isWidgetsSheetOpen = true
                  },
                  onClose = { isDrawerOpen = false },
                )
              }

              AnimatedVisibility(
                visible = isSearchOpen,
                enter = fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMedium)),
                exit = fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMedium)),
              ) {
                SearchOverlay(
                  viewModel = searchViewModel,
                  recommendedApps = homeState.installedApps.take(5),
                  iconShape = settings.iconShape,
                  useThemedIcons = false,
                  onClose = { isSearchOpen = false },
                )
              }

              if (isWidgetsSheetOpen) {
                WidgetPickerBottomSheet(
                  viewModel = widgetViewModel,
                  targetPage = widgetTargetPage,
                  onLaunchWidgetConfigure = { appWidgetId ->
                    widgetViewModel.startConfigureActivity(
                      activity = this@MainActivity,
                      appWidgetId = appWidgetId,
                      requestCode = REQUEST_CONFIGURE_WIDGET,
                    )
                  },
                  onDismiss = { isWidgetsSheetOpen = false },
                )
              }
            }

            composable(LauncherRoute.WallpaperStyle.route) {
              WallpaperStyleScreen(
                viewModel = wallpaperStyleViewModel,
                onBack = { navController.popBackStack() },
                onGoHome = {
                  navController.popBackStack(LauncherRoute.Home.route, inclusive = false)
                },
              )
            }

            composable(LauncherRoute.Settings.route) {
              SettingsScreen(
                viewModel = settingsViewModel,
                onOpenWallpaperStyle = {
                  navController.navigate(LauncherRoute.WallpaperStyle.route)
                },
                onOpenWidgets = {
                  widgetTargetPage = 0
                  widgetViewModel.setPackageFilter(null)
                  navController.popBackStack(LauncherRoute.Home.route, inclusive = false)
                  isWidgetsSheetOpen = true
                },
                onRequestDefaultLauncher = ::requestDefaultLauncherRole,
                onBack = { navController.popBackStack() },
                onGoHome = {
                  navController.popBackStack(LauncherRoute.Home.route, inclusive = false)
                },
              )
            }
          }
        }
      }
    }
  }

  override fun onStart() {
    super.onStart()
    container.widgetHost.startListening()
  }

  override fun onResume() {
    super.onResume()
    homeViewModel.refreshDefaultLauncherStatus()
    settingsViewModel.refreshDefaultLauncherStatus()
    lifecycleScope.launch {
      homeViewModel.refreshAll(forceAppsReload = true)
    }
  }

  override fun onStop() {
    super.onStop()
    container.widgetHost.stopListening()
  }

  override fun onDestroy() {
    packageChangeReceiver?.safeUnregister(this)
    packageChangeReceiver = null
    super.onDestroy()
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    if (Intent.ACTION_MAIN == intent.action && intent.hasCategory(Intent.CATEGORY_HOME)) {
      isDrawerOpen = false
      isSearchOpen = false
      isWidgetsSheetOpen = false
      homeViewModel.cancelMovingOrEditing()
      homeViewModel.closeFolder()
      homeViewModel.dismissAnchoredMenu()
    }
  }

  @Suppress("DEPRECATION")
  override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
    super.onActivityResult(requestCode, resultCode, data)
    if (requestCode == REQUEST_CONFIGURE_WIDGET) {
      widgetViewModel.onConfigurationResult(succeeded = resultCode == Activity.RESULT_OK)
    }
  }

  private fun requestDefaultLauncherRole() {
    val intent = container.defaultLauncherManager.createDefaultHomeRequestIntent()
    runCatching { defaultHomeLauncher.launch(intent) }
      .onFailure {
        Toast.makeText(this, "Unable to open default home settings", Toast.LENGTH_SHORT).show()
      }
  }

  private fun launchVoiceSearch() {
    val speechIntent =
      Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_PROMPT, "Search apps & web")
      }
    runCatching { voiceSearchLauncher.launch(speechIntent) }
      .onFailure {
        Toast.makeText(
          this,
          "Voice input unavailable on this device — opening search",
          Toast.LENGTH_SHORT,
        ).show()
        isSearchOpen = true
      }
  }

  private fun launchGoogleLens() {
    val candidates =
      listOf(
        Intent(Intent.ACTION_VIEW, Uri.parse("google://lens")),
        packageManager.getLaunchIntentForPackage("com.google.ar.lens"),
        Intent(Intent.ACTION_VIEW, Uri.parse("https://lens.google.com/")),
        Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
      ).filterNotNull()

    for (intent in candidates) {
      val resolved = intent.resolveActivity(packageManager)
      if (resolved != null) {
        val launched = runCatching { startActivity(intent) }.isSuccess
        if (launched) return
      }
    }
    Toast.makeText(this, "Visual search unavailable on this device", Toast.LENGTH_SHORT).show()
  }

  companion object {
    private const val REQUEST_CONFIGURE_WIDGET = 4091
  }
}
