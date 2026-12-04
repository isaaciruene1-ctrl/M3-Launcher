package com.example.presentation.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.LauncherConstants
import com.example.domain.model.HomeItem
import com.example.domain.model.HomePage
import com.example.domain.model.SearchPillPlacement
import com.example.domain.model.SwipeAction
import com.example.presentation.components.AppIconVisual
import com.example.presentation.components.FolderContentsDialog
import com.example.presentation.components.FolderTileVisual
import com.example.presentation.components.HomeAppGrid
import com.example.presentation.components.LauncherBottomArea
import com.example.presentation.components.PageIndicator
import com.example.presentation.components.PixelAppPopupMenu
import com.example.presentation.components.PixelEmptySpacePopupMenu
import com.example.presentation.components.PixelPopupMenuRow
import com.example.presentation.components.SearchPill
import com.example.presentation.components.computeClampedPopupOffset
import com.example.presentation.widgets.HostedWidgetCard
import com.example.system.ataglance.AtAGlanceEventType
import com.example.system.widgets.LauncherWidgetHost
import com.example.util.homeVerticalGestures
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
  viewModel: HomeViewModel,
  widgetHost: LauncherWidgetHost,
  onOpenDrawer: () -> Unit,
  onOpenSearch: () -> Unit,
  onVoiceSearch: () -> Unit,
  onLensSearch: () -> Unit,
  onOpenWallpaperStyle: () -> Unit,
  onOpenWidgets: (currentPage: Int, filterPackage: String?) -> Unit,
  onOpenSettings: () -> Unit,
  onParallaxChanged: (pageProgress: Float, pageCount: Int) -> Unit = { _, _ -> },
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val haptic = LocalHapticFeedback.current
  val density = LocalDensity.current

  var rootTopLeft by remember { mutableStateOf(Offset.Zero) }
  var rootSize by remember { mutableStateOf(IntSize.Zero) }
  var gridBounds by remember { mutableStateOf(Rect.Zero) }
  var dockBounds by remember { mutableStateOf(Rect.Zero) }
  var removeZoneBounds by remember { mutableStateOf(Rect.Zero) }

  var dragPointerRoot by remember { mutableStateOf<Offset?>(null) }
  var hoveredGridCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
  var hoveredDockCol by remember { mutableStateOf<Int?>(null) }
  var hoveredMergeId by remember { mutableStateOf<String?>(null) }
  var isOverRemoveZone by remember { mutableStateOf(false) }

  val isActivelyDragging = state.draggingItemId != null || state.draggingShortcut != null

  BackHandler(
    enabled =
      state.anchoredMenu != null ||
        isActivelyDragging ||
        state.inlineResizeWidgetId != null
  ) {
    viewModel.cancelMovingOrEditing()
  }

  LaunchedEffect(Unit) {
    viewModel.events.collect { event ->
      when (event) {
        is HomeEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
      }
    }
  }

  val pages = state.layout.pages.ifEmpty { listOf(HomePage(0)) }
  val pagerState =
    rememberPagerState(
      initialPage = state.currentPage.coerceIn(0, pages.lastIndex),
      pageCount = { pages.size },
    )

  LaunchedEffect(pagerState.currentPage) { viewModel.setCurrentPage(pagerState.currentPage) }

  LaunchedEffect(pagerState, pages.size) {
    snapshotFlow { pagerState.currentPage + pagerState.currentPageOffsetFraction }
      .collect { progress -> onParallaxChanged(progress, pages.size) }
  }

  LaunchedEffect(state.currentPage, pages.size) {
    val target = state.currentPage.coerceIn(0, pages.lastIndex)
    if (pagerState.currentPage != target) {
      pagerState.animateScrollToPage(target)
    }
  }

  // Cross-page edge auto-paging while dragging icons, widgets, folders, or shortcuts
  val edgeZonePx = with(density) { 36.dp.toPx() }
  LaunchedEffect(isActivelyDragging, dragPointerRoot, gridBounds, pagerState.currentPage, pages.size) {
    val pointer = dragPointerRoot
    if (!isActivelyDragging || pointer == null || gridBounds == Rect.Zero) return@LaunchedEffect
    if (pointer.y !in gridBounds.top..gridBounds.bottom) return@LaunchedEffect

    val nearLeft = pointer.x <= gridBounds.left + edgeZonePx
    val nearRight = pointer.x >= gridBounds.right - edgeZonePx
    if (!nearLeft && !nearRight) return@LaunchedEffect

    delay(440L)
    if (nearLeft && pagerState.currentPage > 0) {
      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
      pagerState.animateScrollToPage(pagerState.currentPage - 1)
    } else if (nearRight) {
      if (pagerState.currentPage < pages.lastIndex) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        pagerState.animateScrollToPage(pagerState.currentPage + 1)
      } else if (state.draggingItemId != null && pages.size < LauncherConstants.MAX_HOME_PAGES) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        viewModel.addPage()
      }
    }
  }

  val handleGestureAction: (SwipeAction) -> Unit = { action ->
    when (action) {
      SwipeAction.OPEN_DRAWER -> onOpenDrawer()
      SwipeAction.OPEN_SEARCH -> onOpenSearch()
      SwipeAction.OPEN_SETTINGS -> onOpenSettings()
      SwipeAction.NONE -> Unit
    }
  }

  val updateDragHoverTargets: (Offset) -> Unit = { rootPos ->
    val prevCell = hoveredGridCell
    val prevDock = hoveredDockCol
    val prevMerge = hoveredMergeId
    dragPointerRoot = rootPos
    isOverRemoveZone =
      state.draggingItemId != null &&
        removeZoneBounds != Rect.Zero &&
        removeZoneBounds.contains(rootPos)

    val dragging = state.draggingItem
    val draggingShortcut = state.draggingShortcut
    if (isOverRemoveZone) {
      hoveredGridCell = null
      hoveredDockCol = null
      hoveredMergeId = null
    } else if (
      dragging != null &&
        dragging !is HomeItem.WidgetHomeItem &&
        state.settings.showDock &&
        dockBounds != Rect.Zero &&
        rootPos.y >= dockBounds.top - 14f &&
        rootPos.x in dockBounds.left..dockBounds.right
    ) {
      val colWidth =
        (dockBounds.width / state.settings.gridColumns.coerceAtLeast(1)).coerceAtLeast(1f)
      val col =
        ((rootPos.x - dockBounds.left) / colWidth)
          .toInt()
          .coerceIn(0, (state.settings.gridColumns - 1).coerceAtLeast(0))
      val existingDock =
        state.layout.dockItems.firstOrNull { it.col == col && it.id != state.draggingItemId }
      val dockCenter = Offset(dockBounds.left + (col + 0.5f) * colWidth, dockBounds.center.y)
      val mergeRadius = minOf(colWidth, dockBounds.height) * 0.38f
      val distToCenter = hypot(rootPos.x - dockCenter.x, rootPos.y - dockCenter.y)
      if (
        dragging is HomeItem.AppShortcutItem &&
          existingDock != null &&
          existingDock !is HomeItem.WidgetHomeItem &&
          distToCenter <= mergeRadius
      ) {
        hoveredMergeId = existingDock.id
        hoveredDockCol = null
      } else {
        hoveredMergeId = null
        hoveredDockCol = col
      }
      hoveredGridCell = null
    } else if (gridBounds != Rect.Zero && gridBounds.contains(rootPos)) {
      hoveredDockCol = null
      val cols = state.settings.gridColumns.coerceAtLeast(1)
      val rows = state.settings.gridRows.coerceAtLeast(1)
      val colW = (gridBounds.width / cols).coerceAtLeast(1f)
      val rowH = (gridBounds.height / rows).coerceAtLeast(1f)
      val rawCol = ((rootPos.x - gridBounds.left) / colW).toInt().coerceIn(0, cols - 1)
      val rawRow = ((rootPos.y - gridBounds.top) / rowH).toInt().coerceIn(0, rows - 1)

      if (dragging is HomeItem.WidgetHomeItem) {
        val targetRow =
          (rawRow - (dragging.rowSpan - 1) / 2).coerceIn(0, (rows - dragging.rowSpan).coerceAtLeast(0))
        val targetCol =
          (rawCol - (dragging.colSpan - 1) / 2).coerceIn(0, (cols - dragging.colSpan).coerceAtLeast(0))
        hoveredMergeId = null
        hoveredGridCell = targetRow to targetCol
      } else if (draggingShortcut != null) {
        hoveredMergeId = null
        hoveredGridCell = rawRow to rawCol
      } else {
        val pageItems = pages.getOrNull(pagerState.currentPage)?.items.orEmpty()
        val targetItem =
          pageItems.firstOrNull {
            it.id != state.draggingItemId &&
              rawRow in it.row until (it.row + it.rowSpan) &&
              rawCol in it.col until (it.col + it.colSpan)
          }
        if (
          dragging is HomeItem.AppShortcutItem &&
            targetItem != null &&
            targetItem !is HomeItem.WidgetHomeItem
        ) {
          val targetCenter =
            Offset(
              gridBounds.left + (targetItem.col + 0.5f) * colW,
              gridBounds.top + (targetItem.row + 0.42f) * rowH,
            )
          val mergeRadius = minOf(colW, rowH) * 0.38f
          val dist = hypot(rootPos.x - targetCenter.x, rootPos.y - targetCenter.y)
          if (dist <= mergeRadius) {
            hoveredMergeId = targetItem.id
            hoveredGridCell = null
          } else {
            hoveredMergeId = null
            hoveredGridCell = rawRow to rawCol
          }
        } else {
          hoveredMergeId = null
          hoveredGridCell = rawRow to rawCol
        }
      }
    } else {
      hoveredGridCell = null
      hoveredDockCol = null
      hoveredMergeId = null
    }

    if (
      hoveredGridCell != prevCell || hoveredDockCol != prevDock || hoveredMergeId != prevMerge
    ) {
      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
  }

  val finishDragSession: () -> Unit = {
    val dragged = state.draggingItem
    val draggedShortcut = state.draggingShortcut
    when {
      draggedShortcut != null -> {
        viewModel.pinDraggedShortcutToCell(
          page = pagerState.currentPage,
          row = hoveredGridCell?.first,
          col = hoveredGridCell?.second,
        )
      }
      dragged == null -> Unit
      isOverRemoveZone -> viewModel.removeItem(dragged)
      hoveredMergeId != null -> {
        val target =
          (state.layout.dockItems + pages.getOrNull(pagerState.currentPage)?.items.orEmpty())
            .firstOrNull { it.id == hoveredMergeId }
        if (target != null) viewModel.mergeDraggedItemInto(target) else viewModel.cancelDrag()
      }
      hoveredDockCol != null -> {
        viewModel.moveItemToCell(page = 0, row = 0, col = hoveredDockCol!!, toDock = true)
      }
      hoveredGridCell != null -> {
        val (r, c) = hoveredGridCell!!
        viewModel.moveItemToCell(page = pagerState.currentPage, row = r, col = c, toDock = false)
      }
      else -> viewModel.cancelDrag()
    }
    dragPointerRoot = null
    hoveredGridCell = null
    hoveredDockCol = null
    hoveredMergeId = null
    isOverRemoveZone = false
  }

  val cancelDragSession: () -> Unit = {
    viewModel.cancelDrag()
    dragPointerRoot = null
    hoveredGridCell = null
    hoveredDockCol = null
    hoveredMergeId = null
    isOverRemoveZone = false
  }

  val formattedDate = remember {
    SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date())
  }

  Scaffold(
    containerColor = Color.Transparent,
    snackbarHost = { SnackbarHost(snackbarHostState) },
  ) { _ ->
    Box(
      modifier =
        Modifier.fillMaxSize()
          .onGloballyPositioned { coords ->
            rootTopLeft = coords.positionInRoot()
            rootSize = coords.size
          }
          .pointerInput(
            state.anchoredMenu,
            state.inlineResizeWidgetId,
            state.settings.doubleTapAction,
          ) {
            detectTapGestures(
              onTap = {
                if (state.anchoredMenu != null || state.inlineResizeWidgetId != null) {
                  viewModel.cancelMovingOrEditing()
                }
              },
              onDoubleTap = { handleGestureAction(state.settings.doubleTapAction) },
              onLongPress = { localOffset ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                val rootPos = rootTopLeft + localOffset
                viewModel.showEmptySpacePopup(rootPos.x, rootPos.y)
              },
            )
          }
          .homeVerticalGestures(
            onSwipeUp = {
              if (!isActivelyDragging) {
                handleGestureAction(state.settings.swipeUpAction)
              }
            },
            onSwipeDown = {
              if (!isActivelyDragging) {
                handleGestureAction(state.settings.swipeDownAction)
              }
            },
          )
    ) {
      Column(
        modifier =
          Modifier.fillMaxSize()
            .widthIn(max = 760.dp)
            .align(Alignment.Center)
            .windowInsetsPadding(
              WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
            )
            .padding(horizontal = state.settings.horizontalPaddingDp.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        // Smart Pixel At a Glance header (date + next calendar event / next alarm / battery status)
        if (state.settings.showDateHeader) {
          val textShadow = Shadow(color = Color.Black.copy(alpha = 0.55f), offset = Offset(0f, 1.5f), blurRadius = 5f)
          Column(
            modifier =
              Modifier.fillMaxWidth()
                .padding(top = 18.dp, bottom = 10.dp, start = 6.dp, end = 6.dp)
                .pointerInput(Unit) {
                  detectTapGestures(
                    onTap = { viewModel.openAtAGlance() },
                    onLongPress = { offset ->
                      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                      viewModel.showEmptySpacePopup(offset.x, offset.y)
                    },
                  )
                }
                .testTag("home_date_header"),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = state.atAGlance.dateText.ifEmpty { formattedDate },
              style = MaterialTheme.typography.titleLarge.copy(shadow = textShadow),
              color = Color.White,
              fontWeight = FontWeight.Normal,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            val subtitle = state.atAGlance.subtitleText
            if (subtitle != null) {
              val eventIcon =
                when (state.atAGlance.eventType) {
                  AtAGlanceEventType.CALENDAR -> Icons.Rounded.CalendarToday
                  AtAGlanceEventType.ALARM -> Icons.Rounded.Alarm
                  AtAGlanceEventType.BATTERY -> Icons.Rounded.BatteryChargingFull
                  AtAGlanceEventType.NONE -> null
                }
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                if (eventIcon != null) {
                  Icon(
                    imageVector = eventIcon,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.size(15.dp),
                  )
                }
                Text(
                  text = subtitle,
                  style = MaterialTheme.typography.bodyMedium.copy(shadow = textShadow),
                  color = Color.White.copy(alpha = 0.94f),
                  fontWeight = FontWeight.Medium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        } else {
          Spacer(Modifier.height(14.dp))
        }

        if (state.settings.searchPillPlacement == SearchPillPlacement.TOP) {
          SearchPill(
            showMicAction = state.settings.showSearchMicAction,
            onSearchClick = onOpenSearch,
            onMicClick = onVoiceSearch,
            onLensClick = onLensSearch,
            modifier = Modifier.padding(vertical = 8.dp),
          )
        }

        // Main Home Grid Pager
        HorizontalPager(
          state = pagerState,
          userScrollEnabled = !isActivelyDragging,
          modifier = Modifier.weight(1f).fillMaxWidth().padding(top = 6.dp).testTag("home_pager"),
        ) { pageIdx ->
          val page = pages.getOrNull(pageIdx)
          val pageItems = page?.items.orEmpty()
          Box(modifier = Modifier.fillMaxSize()) {
            if (
              pageItems.isEmpty() &&
                state.layout.dockItems.isEmpty() &&
                !state.isAppsLoading &&
                pageIdx == 0
            ) {
              Surface(
                modifier = Modifier.align(Alignment.Center).padding(24.dp),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.9f),
              ) {
                Column(
                  modifier = Modifier.padding(20.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Text(
                    text = stringResource(R.string.home_empty_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Button(onClick = onOpenDrawer) {
                    Text(stringResource(R.string.drawer_open_button))
                  }
                }
              }
            } else {
              HomeAppGrid(
                items = pageItems,
                pageIndex = pageIdx,
                gridColumns = state.settings.gridColumns,
                gridRows = state.settings.gridRows,
                iconSizeDp = state.settings.iconSizeDp,
                iconShape = state.settings.iconShape,
                showLabels = state.settings.showHomeLabels,
                useThemedIcons = state.settings.useThemedIcons,
                notificationDotPackages = state.notificationDotPackages,
                draggingItem = state.draggingItem,
                isDraggingShortcut = state.draggingShortcut != null,
                hoveredGridCell = if (pageIdx == pagerState.currentPage) hoveredGridCell else null,
                hoveredMergeTargetId =
                  if (pageIdx == pagerState.currentPage) hoveredMergeId else null,
                loadIcon = viewModel::loadIcon,
                loadThemedGlyph = viewModel::loadThemedGlyph,
                onGridBoundsChanged = {
                  if (pageIdx == pagerState.currentPage) gridBounds = it
                },
                onLaunchApp = { viewModel.launchItem(it) },
                onOpenFolder = { viewModel.openFolder(it) },
                onItemLongPressPopup = { item, anchor ->
                  viewModel.showItemPopup(item, anchor.x, anchor.y)
                },
                onDragStartItem = { item, rootOffset ->
                  viewModel.beginDraggingItem(item.id)
                  updateDragHoverTargets(rootOffset)
                },
                onDragMove = updateDragHoverTargets,
                onDragEnd = finishDragSession,
                onDragCancel = cancelDragSession,
                renderWidget = { widgetItem, mod ->
                  HostedWidgetCard(
                    widgetItem = widgetItem,
                    widgetHost = widgetHost,
                    gridColumns = state.settings.gridColumns,
                    gridRows = state.settings.gridRows,
                    isInlineResizing = state.inlineResizeWidgetId == widgetItem.id,
                    onLongPressWidget = { viewModel.startInlineWidgetResize(it) },
                    onResizeSpan = { cols, rows ->
                      viewModel.applyWidgetSpan(widgetItem, cols, rows)
                    },
                    onDoneResizing = { viewModel.stopInlineWidgetResize() },
                    onDragWidgetStart = { w, rootOffset ->
                      viewModel.beginDraggingItem(w.id)
                      updateDragHoverTargets(rootOffset)
                    },
                    onDragMove = updateDragHoverTargets,
                    onDragEnd = finishDragSession,
                    onDragCancel = cancelDragSession,
                    onRemoveWidget = { viewModel.removeItem(it) },
                    modifier = mod,
                  )
                },
              )
            }
          }
        }

        if (state.settings.showPageIndicators) {
          PageIndicator(
            pageCount = pages.size,
            currentPage = pagerState.currentPage,
            onSelectPage = { idx -> scope.launch { pagerState.animateScrollToPage(idx) } },
          )
        }

        LauncherBottomArea(
          dockItems = state.layout.dockItems,
          gridColumns = state.settings.gridColumns,
          iconSizeDp = state.settings.iconSizeDp,
          iconShape = state.settings.iconShape,
          useThemedIcons = state.settings.useThemedIcons,
          showDock = state.settings.showDock,
          searchPillPlacement = state.settings.searchPillPlacement,
          showSearchMicAction = state.settings.showSearchMicAction,
          notificationDotPackages = state.notificationDotPackages,
          draggingItemId = state.draggingItemId,
          hoveredDockCol = hoveredDockCol,
          hoveredMergeTargetId = hoveredMergeId,
          loadIcon = viewModel::loadIcon,
          loadThemedGlyph = viewModel::loadThemedGlyph,
          onDockBoundsChanged = { dockBounds = it },
          onLaunchApp = { viewModel.launchItem(it) },
          onOpenFolder = { viewModel.openFolder(it) },
          onItemLongPressPopup = { item, anchor ->
            viewModel.showItemPopup(item, anchor.x, anchor.y)
          },
          onDragStartItem = { item, rootOffset ->
            viewModel.beginDraggingItem(item.id)
            updateDragHoverTargets(rootOffset)
          },
          onDragMove = updateDragHoverTargets,
          onDragEnd = finishDragSession,
          onDragCancel = cancelDragSession,
          onSearchClick = onOpenSearch,
          onMicClick = onVoiceSearch,
          onLensClick = onLensSearch,
          onOpenDrawerClick = onOpenDrawer,
        )
      }

      // Top "Remove" drop bar when actively dragging an item
      AnimatedVisibility(
        visible = state.draggingItemId != null,
        enter =
          slideInVertically(
            animationSpec = spring(stiffness = Spring.StiffnessMedium)
          ) { -it } + fadeIn(),
        exit =
          slideOutVertically(
            animationSpec = spring(stiffness = Spring.StiffnessMedium)
          ) { -it } + fadeOut(),
        modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 10.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(24.dp),
          color =
            if (isOverRemoveZone) MaterialTheme.colorScheme.errorContainer
            else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
          tonalElevation = 6.dp,
          modifier =
            Modifier.onGloballyPositioned { removeZoneBounds = it.boundsInRoot() }
              .testTag("drag_remove_zone"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              Icons.Rounded.RemoveCircleOutline,
              contentDescription = "Remove from home",
              tint =
                if (isOverRemoveZone) MaterialTheme.colorScheme.onErrorContainer
                else MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = "Remove",
              style = MaterialTheme.typography.labelLarge,
              color =
                if (isOverRemoveZone) MaterialTheme.colorScheme.onErrorContainer
                else MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }

      // Floating dragged icon/widget/shortcut ghost following the user's finger with spring lift
      val dragged = state.draggingItem
      val draggedShortcut = state.draggingShortcut
      val pointer = dragPointerRoot
      val dragGhostScale by
        animateFloatAsState(
          targetValue =
            if ((dragged != null || draggedShortcut != null) && pointer != null) 1.12f else 1f,
          animationSpec =
            spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
          label = "dragGhostScale",
        )
      if ((dragged != null || draggedShortcut != null) && pointer != null) {
        val iconPx = with(density) { state.settings.iconSizeDp.dp.toPx() }
        Box(
          modifier =
            Modifier.offset {
                IntOffset(
                  x = (pointer.x - rootTopLeft.x - iconPx * 0.55f).roundToInt(),
                  y = (pointer.y - rootTopLeft.y - iconPx * 0.72f).roundToInt(),
                )
              }
              .graphicsLayer {
                scaleX = dragGhostScale
                scaleY = dragGhostScale
                alpha = 0.92f
              }
        ) {
          when {
            draggedShortcut != null -> {
              Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
                tonalElevation = 8.dp,
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = draggedShortcut.shortcut.shortLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                }
              }
            }
            dragged is HomeItem.AppShortcutItem ->
              AppIconVisual(
                label = dragged.label,
                componentKey = dragged.componentKey,
                iconSize = state.settings.iconSizeDp.dp,
                iconShape = state.settings.iconShape,
                showLabel = false,
                useThemedIcons = state.settings.useThemedIcons,
                isPinnedShortcut = dragged.shortcutId != null,
                loadIcon = viewModel::loadIcon,
                loadThemedGlyph = viewModel::loadThemedGlyph,
              )
            dragged is HomeItem.FolderItem ->
              FolderTileVisual(
                folder = dragged,
                iconSize = state.settings.iconSizeDp.dp,
                iconShape = state.settings.iconShape,
                showLabel = false,
                useThemedIcons = state.settings.useThemedIcons,
                loadIcon = viewModel::loadIcon,
                loadThemedGlyph = viewModel::loadThemedGlyph,
              )
            dragged is HomeItem.WidgetHomeItem ->
              Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
                tonalElevation = 8.dp,
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    Icons.Rounded.Widgets,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = "${dragged.label} (${dragged.colSpan}×${dragged.rowSpan})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                }
              }
          }
        }
      }

      // Tap-outside dismiss scrim for non-focusable Pixel popups (does not block initial drag)
      if (state.anchoredMenu != null && !isActivelyDragging) {
        Box(
          modifier =
            Modifier.fillMaxSize()
              .pointerInput(state.anchoredMenu) {
                detectTapGestures(onTap = { viewModel.dismissAnchoredMenu() })
              }
        )
      }
    }
  }

  // Pixel-style anchored popup menu beside empty-space tap or beside app icon
  state.anchoredMenu?.let { menu ->
    val marginPx = with(density) { 14.dp.roundToPx() }
    val popupWidthPx = with(density) { 248.dp.roundToPx() }
    val estimatedHeightDp =
      when (menu) {
        is AnchoredMenuTarget.EmptySpace -> 168.dp
        is AnchoredMenuTarget.ItemOptions ->
          when (val item = menu.item) {
            is HomeItem.AppShortcutItem -> {
              val shortcutCount = viewModel.shortcutsForPackage(item.packageName).take(4).size
              val hasWidgets = viewModel.widgetCountForPackage(item.packageName) > 0
              val sysOffset = if (viewModel.isSystemApp(item.packageName)) 0 else 48
              val baseActionDp = 120 + (if (hasWidgets) 48 else 0) + sysOffset
              val shortcutsDp = if (shortcutCount > 0) 20 + shortcutCount * 48 else 0
              (baseActionDp + shortcutsDp).dp
            }
            is HomeItem.FolderItem -> 116.dp
            is HomeItem.WidgetHomeItem -> 156.dp
          }
      }
    val popupHeightPx = with(density) { estimatedHeightDp.roundToPx() }
    val clampedOffset =
      computeClampedPopupOffset(
        anchorRoot = Offset(menu.anchorX, menu.anchorY),
        rootSize = rootSize,
        popupWidthPx = popupWidthPx,
        popupHeightPx = popupHeightPx,
        edgeMarginPx = marginPx,
      )
    val popupRootOffset = Offset(clampedOffset.x.toFloat(), clampedOffset.y.toFloat())

    // Non-focusable popup ensures continuous long-press-to-drag finger movement is never stolen!
    Popup(
      alignment = Alignment.TopStart,
      offset = clampedOffset,
      onDismissRequest = viewModel::dismissAnchoredMenu,
      properties = PopupProperties(focusable = false),
    ) {
      when (menu) {
        is AnchoredMenuTarget.EmptySpace -> {
          PixelEmptySpacePopupMenu(
            onWallpaperStyle = {
              viewModel.dismissAnchoredMenu()
              onOpenWallpaperStyle()
            },
            onWidgets = {
              viewModel.dismissAnchoredMenu()
              onOpenWidgets(pagerState.currentPage, null)
            },
            onHomeSettings = {
              viewModel.dismissAnchoredMenu()
              onOpenSettings()
            },
          )
        }
        is AnchoredMenuTarget.ItemOptions -> {
          when (val item = menu.item) {
            is HomeItem.AppShortcutItem -> {
              val shortcuts = viewModel.shortcutsForPackage(item.packageName)
              val widgetCount = viewModel.widgetCountForPackage(item.packageName)
              val isSys = viewModel.isSystemApp(item.packageName)
              PixelAppPopupMenu(
                appLabel = item.label,
                shortcuts = shortcuts,
                widgetCount = widgetCount,
                isSystemApp = isSys,
                onLaunchShortcut = { shortcut ->
                  viewModel.dismissAnchoredMenu()
                  viewModel.launchShortcut(shortcut)
                },
                onOpenWidgets = {
                  viewModel.dismissAnchoredMenu()
                  onOpenWidgets(pagerState.currentPage, item.packageName)
                },
                onAppInfo = {
                  viewModel.dismissAnchoredMenu()
                  viewModel.openAppInfo(item.packageName)
                },
                onRemoveFromHome = { viewModel.removeItem(item) },
                onUninstall = {
                  viewModel.dismissAnchoredMenu()
                  viewModel.requestUninstall(item.packageName)
                },
                popupWindowOffset = popupRootOffset,
                onDragShortcutStart = { shortcut, rootPos ->
                  viewModel.beginDraggingShortcut(item.packageName, shortcut)
                  updateDragHoverTargets(rootPos)
                },
                onDragShortcutMove = updateDragHoverTargets,
                onDragShortcutEnd = finishDragSession,
                onDragShortcutCancel = cancelDragSession,
                showBottomCaret = clampedOffset.y < menu.anchorY,
              )
            }
            is HomeItem.FolderItem -> {
              Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 8.dp,
                shadowElevation = 10.dp,
                modifier = Modifier.widthIn(min = 196.dp, max = 240.dp).testTag("icon_anchored_popup"),
              ) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                  PixelPopupMenuRow(
                    icon = Icons.Rounded.FolderOpen,
                    label = "Open",
                    accentTint = MaterialTheme.colorScheme.primary,
                    onClick = {
                      viewModel.dismissAnchoredMenu()
                      viewModel.openFolder(item)
                    },
                  )
                  PixelPopupMenuRow(
                    icon = Icons.Rounded.RemoveCircleOutline,
                    label = "Remove",
                    onClick = { viewModel.removeItem(item) },
                  )
                }
              }
            }
            is HomeItem.WidgetHomeItem -> {
              Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 8.dp,
                shadowElevation = 10.dp,
                modifier = Modifier.widthIn(min = 200.dp, max = 244.dp).testTag("icon_anchored_popup"),
              ) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                  PixelPopupMenuRow(
                    icon = Icons.Rounded.AspectRatio,
                    label = "Resize",
                    accentTint = MaterialTheme.colorScheme.primary,
                    onClick = { viewModel.startInlineWidgetResize(item) },
                  )
                  if (viewModel.widgetCountForPackage(item.providerPackage) > 0) {
                    PixelPopupMenuRow(
                      icon = Icons.Rounded.Widgets,
                      label = "Widgets",
                      onClick = {
                        viewModel.dismissAnchoredMenu()
                        onOpenWidgets(pagerState.currentPage, item.providerPackage)
                      },
                    )
                  }
                  PixelPopupMenuRow(
                    icon = Icons.Rounded.RemoveCircleOutline,
                    label = "Remove",
                    onClick = { viewModel.removeItem(item) },
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  state.activeFolder?.let { folder ->
    FolderContentsDialog(
      folder = folder,
      iconShape = state.settings.iconShape,
      useThemedIcons = state.settings.useThemedIcons,
      loadIcon = viewModel::loadIcon,
      loadThemedGlyph = viewModel::loadThemedGlyph,
      activeNotificationPackages = state.notificationDotPackages,
      onDismiss = viewModel::closeFolder,
      onLaunchApp = { viewModel.launchItem(it) },
      onRenameFolder = { newName -> viewModel.renameFolder(folder.id, newName) },
      onRemoveAppFromFolder = { child -> viewModel.removeAppFromFolder(folder.id, child.id) },
    )
  }
}
