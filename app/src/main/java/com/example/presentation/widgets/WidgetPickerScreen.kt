package com.example.presentation.widgets

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.WidgetProviderSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class AppWidgetGroup(
  val packageName: String,
  val appName: String,
  val providers: List<WidgetProviderSummary>,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetPickerBottomSheet(
  viewModel: WidgetViewModel,
  targetPage: Int,
  onLaunchWidgetConfigure: (appWidgetId: Int) -> Unit,
  onDismiss: () -> Unit,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
  val snackbarHostState = remember { SnackbarHostState() }
  var expandedPackage by remember { mutableStateOf<String?>(null) }

  val bindPermissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
      viewModel.onBindPermissionResult(result.resultCode == Activity.RESULT_OK)
    }

  LaunchedEffect(Unit) {
    viewModel.refresh()
    viewModel.events.collect { event ->
      when (event) {
        is WidgetPickerEvent.RequestBindPermission ->
          bindPermissionLauncher.launch(event.bindIntent)
        is WidgetPickerEvent.LaunchConfiguration ->
          onLaunchWidgetConfigure(event.appWidgetId)
        is WidgetPickerEvent.ShowMessage ->
          snackbarHostState.showSnackbar(event.message)
        is WidgetPickerEvent.WidgetPlacedAndClose -> onDismiss()
      }
    }
  }

  val groupedProviders =
    remember(state.providers) {
      state.providers
        .groupBy { it.providerPackage }
        .map { (pkg, list) ->
          AppWidgetGroup(
            packageName = pkg,
            appName = list.firstOrNull()?.appName ?: pkg,
            providers = list,
          )
        }
        .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.appName })
    }

  val recommendedProviders =
    remember(groupedProviders) {
      val keywords = listOf("clock", "calendar", "weather", "music", "media", "notes")
      val prioritized =
        groupedProviders
          .flatMap { it.providers }
          .sortedBy { p ->
            val idx = keywords.indexOfFirst { k ->
              p.label.contains(k, ignoreCase = true) || p.appName.contains(k, ignoreCase = true)
            }
            if (idx == -1) Int.MAX_VALUE else idx
          }
          .distinctBy { it.providerPackage }
          .take(6)
      prioritized
    }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    modifier = Modifier.testTag("widget_picker_screen"),
  ) {
    Box(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
      Column(modifier = Modifier.fillMaxWidth()) {
        // Header + full-width Search widgets bar
        Text(
          text = stringResource(R.string.widgets_title),
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.padding(horizontal = 20.dp),
        )
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
          value = state.searchQuery,
          onValueChange = viewModel::updateSearchQuery,
          placeholder = { Text("Search widgets") },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
          trailingIcon = {
            if (state.searchQuery.isNotEmpty()) {
              IconButton(onClick = { viewModel.updateSearchQuery("") }) {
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
              focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
              unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
              focusedBorderColor = Color.Transparent,
              unfocusedBorderColor = Color.Transparent,
            ),
          modifier =
            Modifier.fillMaxWidth()
              .padding(horizontal = 16.dp)
              .testTag("widgets_search_input"),
        )

        Spacer(Modifier.height(10.dp))

        if (state.packageFilter != null) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FilterChip(
              selected = true,
              onClick = { viewModel.setPackageFilter(null) },
              label = {
                Text(
                  state.packageFilterAppName?.let { "$it widgets • Show all" }
                    ?: "Showing all widgets (none from app)"
                )
              },
              trailingIcon = {
                Icon(Icons.Rounded.Close, contentDescription = "Clear filter", modifier = Modifier.size(16.dp))
              },
              modifier = Modifier.testTag("widget_filter_chip"),
            )
          }
        }

        LazyColumn(
          contentPadding = PaddingValues(bottom = 28.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          if (state.searchQuery.isBlank() && state.packageFilter == null && recommendedProviders.isNotEmpty()) {
            item(key = "recommended_widgets_section") {
              Column(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                Text(
                  text = "Recommendations",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                )
                LazyRow(
                  contentPadding = PaddingValues(horizontal = 16.dp),
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  items(recommendedProviders, key = { "rec_${it.providerComponent}" }) { provider ->
                    RecommendedWidgetTile(
                      provider = provider,
                      loadAppIcon = { viewModel.loadAppIcon(provider.providerPackage) },
                      loadPreview = { viewModel.loadProviderPreview(provider) },
                      onClick = { viewModel.selectProviderToPlace(provider, targetPage) },
                    )
                  }
                }
              }
              HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
              )
            }
          }

          if (groupedProviders.isEmpty()) {
            item(key = "empty_widgets") {
              Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = stringResource(R.string.widgets_empty),
                  style = MaterialTheme.typography.bodyLarge,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          } else {
            items(groupedProviders, key = { it.packageName }) { group ->
              val isExpanded =
                state.searchQuery.isNotBlank() ||
                  (state.packageFilter != null && state.packageFilter == group.packageName) ||
                  expandedPackage == group.packageName
              ExpandableAppWidgetRow(
                group = group,
                expanded = isExpanded,
                onToggleExpand = {
                  expandedPackage =
                    if (expandedPackage == group.packageName) null else group.packageName
                },
                loadAppIcon = { viewModel.loadAppIcon(group.packageName) },
                loadPreview = { provider -> viewModel.loadProviderPreview(provider) },
                onAddWidget = { provider -> viewModel.selectProviderToPlace(provider, targetPage) },
              )
            }
          }
        }
      }

      SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp),
      )
    }
  }
}

@Composable
private fun RecommendedWidgetTile(
  provider: WidgetProviderSummary,
  loadAppIcon: () -> Drawable?,
  loadPreview: () -> Drawable?,
  onClick: () -> Unit,
) {
  val appIconBitmap by
    produceState<Bitmap?>(initialValue = null, key1 = provider.providerPackage) {
      value =
        withContext(Dispatchers.IO) {
          val drawable = loadAppIcon() ?: return@withContext null
          drawableToPreviewBitmap(drawable, maxPx = 96)
        }
    }
  val previewBitmap by
    produceState<Bitmap?>(initialValue = null, key1 = provider.providerComponent) {
      value =
        withContext(Dispatchers.IO) {
          val drawable = loadPreview() ?: return@withContext null
          drawableToPreviewBitmap(drawable, maxPx = 280)
        }
    }

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    modifier =
      Modifier.width(176.dp)
        .clip(RoundedCornerShape(22.dp))
        .clickable(onClick = onClick)
        .testTag("recommended_widget_${provider.providerComponent}"),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Box(
          modifier =
            Modifier.size(22.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.surfaceContainerHighest),
          contentAlignment = Alignment.Center,
        ) {
          if (appIconBitmap != null) {
            Image(
              bitmap = appIconBitmap!!.asImageBitmap(),
              contentDescription = null,
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
          } else {
            Icon(
              Icons.Rounded.Widgets,
              contentDescription = null,
              modifier = Modifier.size(14.dp),
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = provider.label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${provider.minColSpan}×${provider.minRowSpan}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(90.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.72f)),
        contentAlignment = Alignment.Center,
      ) {
        if (previewBitmap != null) {
          Image(
            bitmap = previewBitmap!!.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize().padding(8.dp),
          )
        } else {
          Icon(
            Icons.Rounded.Widgets,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(30.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun ExpandableAppWidgetRow(
  group: AppWidgetGroup,
  expanded: Boolean,
  onToggleExpand: () -> Unit,
  loadAppIcon: () -> Drawable?,
  loadPreview: (WidgetProviderSummary) -> Drawable?,
  onAddWidget: (WidgetProviderSummary) -> Unit,
) {
  val appIconBitmap by
    produceState<Bitmap?>(initialValue = null, key1 = group.packageName) {
      value =
        withContext(Dispatchers.IO) {
          val drawable = loadAppIcon() ?: return@withContext null
          drawableToPreviewBitmap(drawable, maxPx = 120)
        }
    }

  Column(
    modifier = Modifier.fillMaxWidth().testTag("widget_group_${group.packageName}")
  ) {
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .clickable(onClick = onToggleExpand)
          .padding(horizontal = 20.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Box(
        modifier =
          Modifier.size(40.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
      ) {
        if (appIconBitmap != null) {
          Image(
            bitmap = appIconBitmap!!.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          Icon(
            imageVector = Icons.Rounded.Widgets,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = group.appName,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Medium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text =
            if (group.providers.size == 1) "1 widget"
            else "${group.providers.size} widgets",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Icon(
        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
        contentDescription = if (expanded) "Collapse" else "Expand",
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    AnimatedVisibility(visible = expanded) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.55f))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        group.providers.forEach { provider ->
          PixelWidgetPreviewTile(
            provider = provider,
            loadPreview = { loadPreview(provider) },
            onAddClick = { onAddWidget(provider) },
          )
        }
      }
    }
  }
}

@Composable
private fun PixelWidgetPreviewTile(
  provider: WidgetProviderSummary,
  loadPreview: () -> Drawable?,
  onAddClick: () -> Unit,
) {
  val previewBitmap by
    produceState<Bitmap?>(initialValue = null, key1 = provider.providerComponent) {
      value =
        withContext(Dispatchers.IO) {
          val drawable = loadPreview() ?: return@withContext null
          drawableToPreviewBitmap(drawable, maxPx = 360)
        }
    }

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(22.dp))
        .clickable(onClick = onAddClick)
        .testTag("widget_provider_${provider.providerComponent}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
          Text(
            text = provider.label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text =
              "${provider.minColSpan}×${provider.minRowSpan}" +
                if (provider.hasConfigureActivity) " • Configurable" else "",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        FilledTonalButton(
          onClick = onAddClick,
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
          modifier = Modifier.testTag("add_widget_${provider.providerComponent}"),
        ) {
          Icon(
            Icons.Rounded.Add,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.size(4.dp))
          Text("Add")
        }
      }

      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(112.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.72f)),
        contentAlignment = Alignment.Center,
      ) {
        if (previewBitmap != null) {
          Image(
            bitmap = previewBitmap!!.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize().padding(10.dp),
          )
        } else {
          Icon(
            imageVector = Icons.Rounded.Widgets,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(36.dp),
          )
        }
      }
    }
  }
}

private fun drawableToPreviewBitmap(drawable: Drawable, maxPx: Int): Bitmap {
  if (drawable is BitmapDrawable && drawable.bitmap != null) {
    val src = drawable.bitmap
    val scale =
      minOf(
        maxPx.toFloat() / src.width.coerceAtLeast(1),
        maxPx.toFloat() / src.height.coerceAtLeast(1),
        1f,
      )
    val w = (src.width * scale).toInt().coerceAtLeast(1)
    val h = (src.height * scale).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(src, w, h, true)
  }
  val w = drawable.intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(maxPx) ?: maxPx
  val h = drawable.intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(maxPx) ?: maxPx
  val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
  val canvas = Canvas(bmp)
  drawable.setBounds(0, 0, canvas.width, canvas.height)
  drawable.draw(canvas)
  return bmp
}
