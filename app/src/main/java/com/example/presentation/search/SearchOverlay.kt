package com.example.presentation.search

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.AppInfo
import com.example.domain.model.IconShapeOption
import com.example.domain.model.SearchResult
import com.example.presentation.components.AppIconTile
import com.example.presentation.components.rememberLoadedAppIcon
import com.example.presentation.components.rememberThemedGlyphBitmap
import com.example.presentation.components.themedIconColors
import com.example.util.createThemedGlyphTintFilter
import com.example.util.monogramForLabel
import com.example.util.swipeBackFromSides
import com.example.util.swipeUpToGoHome
import com.example.util.toComposeShape

@Composable
fun SearchOverlay(
  viewModel: SearchViewModel,
  recommendedApps: List<AppInfo>,
  iconShape: IconShapeOption,
  useThemedIcons: Boolean,
  onClose: () -> Unit,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  val focusRequester = remember { FocusRequester() }
  val context = LocalContext.current

  BackHandler(onBack = onClose)

  LaunchedEffect(Unit) {
    runCatching { focusRequester.requestFocus() }
    viewModel.events.collect { event ->
      when (event) {
        is SearchEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
        is SearchEvent.CloseSearch -> onClose()
      }
    }
  }

  val (themedCircleBg, themedGlyphTint) = themedIconColors()

  Surface(
    modifier =
      Modifier.fillMaxSize()
        .swipeBackFromSides(edgeOnly = false, onBack = onClose)
        .testTag("search_overlay"),
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
  ) {
    Scaffold(
      containerColor = Color.Transparent,
      snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { _ ->
      Column(
        modifier =
          Modifier.fillMaxSize()
            .widthIn(max = 760.dp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 16.dp),
      ) {
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
          value = state.query,
          onValueChange = viewModel::updateQuery,
          placeholder = { Text("Search apps, shortcuts & web") },
          leadingIcon = {
            IconButton(onClick = onClose, modifier = Modifier.testTag("search_back_button")) {
              Icon(
                Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
              )
            }
          },
          trailingIcon = {
            if (state.query.isNotEmpty()) {
              IconButton(
                onClick = viewModel::clearQuery,
                modifier = Modifier.testTag("search_clear_button"),
              ) {
                Icon(
                  Icons.Rounded.Close,
                  contentDescription = stringResource(R.string.cd_clear_search),
                )
              }
            } else {
              Icon(Icons.Rounded.Search, contentDescription = null)
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(28.dp),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
              unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
              focusedBorderColor = MaterialTheme.colorScheme.primary,
              unfocusedBorderColor = Color.Transparent,
            ),
          modifier =
            Modifier.fillMaxWidth()
              .focusRequester(focusRequester)
              .testTag("search_overlay_input"),
        )

        Spacer(Modifier.height(16.dp))

        LazyColumn(
          modifier = Modifier.weight(1f).fillMaxWidth().testTag("search_results_list"),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (state.query.isBlank()) {
            // Only show Recommended apps when search is opened before typing
            if (recommendedApps.isNotEmpty()) {
              item(key = "recommended_apps_header") {
                Text(
                  text = "Recommended apps",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                )
              }
              item(key = "recommended_apps_row") {
                Surface(
                  shape = RoundedCornerShape(24.dp),
                  color = MaterialTheme.colorScheme.surfaceContainerLow,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                  ) {
                    recommendedApps.take(4).forEach { app ->
                      AppIconTile(
                        label = app.label,
                        componentKey = app.componentKey,
                        iconSize = 52.dp,
                        iconShape = iconShape,
                        showLabel = true,
                        useThemedIcons = useThemedIcons,
                        loadIcon = viewModel::loadIcon,
                        loadThemedGlyph = viewModel::loadThemedGlyph,
                        onClick = { viewModel.launchApp(app) },
                        onLongClick = {},
                        modifier = Modifier.weight(1f),
                      )
                    }
                  }
                }
              }
            }
          } else {
            // Only matching apps, shortcuts, matching websites, and web search
            items(state.results, key = { it.stableKey }) { result ->
              when (result) {
                is SearchResult.AppMatch -> {
                  val glyph =
                    rememberThemedGlyphBitmap(
                      componentKey = result.app.componentKey,
                      enabled = useThemedIcons,
                      loadThemedGlyph = viewModel::loadThemedGlyph,
                    )
                  val useNativeMonochrome = useThemedIcons && glyph != null
                  val bmp =
                    if (useNativeMonochrome) null
                    else rememberLoadedAppIcon(
                      componentKey = result.app.componentKey,
                      loadIcon = viewModel::loadIcon,
                    )
                  ListItem(
                    colors =
                      ListItemDefaults.colors(containerColor = Color.Transparent),
                    headlineContent = { Text(result.title) },
                    supportingContent = result.subtitle?.let { sub -> { Text(sub) } },
                    leadingContent = {
                      Box(
                        modifier =
                          Modifier.size(44.dp)
                            .clip(iconShape.toComposeShape())
                            .background(
                              if (useNativeMonochrome) themedCircleBg
                              else MaterialTheme.colorScheme.surfaceContainerHigh
                            ),
                        contentAlignment = Alignment.Center,
                      ) {
                        when {
                          useNativeMonochrome -> {
                            Image(
                              bitmap = glyph!!.asImageBitmap(),
                              contentDescription = null,
                              contentScale = ContentScale.Fit,
                              colorFilter = createThemedGlyphTintFilter(themedGlyphTint),
                              modifier = Modifier.fillMaxSize().padding(9.dp),
                            )
                          }
                          bmp != null -> {
                            Image(
                              bitmap = bmp.asImageBitmap(),
                              contentDescription = null,
                              contentScale = ContentScale.Crop,
                              modifier = Modifier.fillMaxSize(),
                            )
                          }
                          else -> {
                            Text(
                              text = monogramForLabel(result.title),
                              color = if (useThemedIcons) themedGlyphTint else MaterialTheme.colorScheme.primary,
                            )
                          }
                        }
                      }
                    },
                    modifier =
                      Modifier.clip(RoundedCornerShape(18.dp))
                        .clickable { viewModel.launchApp(result.app) }
                        .testTag("search_result_${result.app.componentKey}"),
                  )
                }
                is SearchResult.ShortcutMatch -> {
                  ListItem(
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    headlineContent = { Text(result.title) },
                    supportingContent = { Text("Shortcut • ${result.ownerAppLabel}") },
                    leadingContent = { Icon(Icons.Rounded.Bolt, contentDescription = null) },
                    modifier =
                      Modifier.clip(RoundedCornerShape(18.dp))
                        .clickable { viewModel.launchShortcut(result.shortcut) },
                  )
                }
                is SearchResult.WebsiteMatch -> {
                  ListItem(
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    headlineContent = { Text(result.title) },
                    supportingContent = { Text(result.subtitle) },
                    leadingContent = { Icon(Icons.Rounded.Language, contentDescription = null) },
                    modifier =
                      Modifier.clip(RoundedCornerShape(18.dp))
                        .clickable {
                          runCatching {
                            context.startActivity(
                              Intent(Intent.ACTION_VIEW, Uri.parse(result.url))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                          }
                          onClose()
                        }
                        .testTag("search_website_action"),
                  )
                }
              }
            }

            item(key = "web_search_action") {
              val trimmed = state.query.trim()
              ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                headlineContent = { Text("Search the web for \"$trimmed\"") },
                supportingContent = { Text("Opens default search / browser") },
                leadingContent = { Icon(Icons.Rounded.Public, contentDescription = null) },
                modifier =
                  Modifier.clip(RoundedCornerShape(18.dp))
                    .clickable {
                      val webIntent =
                        Intent(Intent.ACTION_WEB_SEARCH).apply {
                          putExtra(android.app.SearchManager.QUERY, trimmed)
                          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                      runCatching { context.startActivity(webIntent) }
                        .recoverCatching {
                          val browserIntent =
                            Intent(
                              Intent.ACTION_VIEW,
                              Uri.parse("https://www.google.com/search?q=${Uri.encode(trimmed)}"),
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                          context.startActivity(browserIntent)
                        }
                      onClose()
                    }
                    .testTag("search_web_action"),
              )
            }
          }
        }

        // Invisible bottom swipe-up-to-go-home gesture zone (no overlapping pill bar)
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
