package com.example.domain.usecase

import com.example.domain.model.AppInfo
import com.example.domain.model.SearchActionProvider
import com.example.domain.model.SearchResult

class SearchAppsUseCase(
  private val externalProviders: List<SearchActionProvider> = emptyList(),
) {

  suspend operator fun invoke(
    query: String,
    installedApps: List<AppInfo>,
  ): List<SearchResult> {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return emptyList()

    val lower = trimmed.lowercase()
    val results = mutableListOf<SearchResult>()

    // 1. Installed app matches (exact/prefix first, then word-boundary, substring, package)
    val appMatches =
      installedApps
        .mapNotNull { app ->
          val labelLower = app.label.lowercase()
          val pkgLower = app.packageName.lowercase()
          val score =
            when {
              labelLower == lower -> 100
              labelLower.startsWith(lower) -> 80
              labelLower.contains(" $lower") -> 65
              labelLower.contains(lower) -> 50
              pkgLower.contains(lower) -> 25
              else -> 0
            }
          if (score > 0) SearchResult.AppMatch(app = app, score = score) else null
        }
        .sortedWith(
          compareByDescending<SearchResult.AppMatch> { it.score }
            .thenBy(String.CASE_INSENSITIVE_ORDER) { it.app.label }
        )
    results.addAll(appMatches)

    // 2. App shortcut matches
    installedApps.forEach { app ->
      app.shortcuts.forEach { shortcut ->
        if (
          shortcut.shortLabel.contains(lower, ignoreCase = true) ||
            shortcut.longLabel.contains(lower, ignoreCase = true)
        ) {
          results.add(
            SearchResult.ShortcutMatch(shortcut = shortcut, ownerAppLabel = app.label)
          )
        }
      }
    }

    // 3. Direct website URL match when query looks like a domain or URL
    detectWebsiteUrl(trimmed)?.let { normalizedUrl ->
      results.add(
        SearchResult.WebsiteMatch(
          url = normalizedUrl,
          title = normalizedUrl.removePrefix("https://").removePrefix("http://"),
          subtitle = "Open website in browser",
        )
      )
    }

    // 4. Optional extensible search providers
    externalProviders.forEach { provider ->
      runCatching { provider.search(trimmed) }.getOrNull()?.let(results::addAll)
    }

    return results.distinctBy { it.stableKey }
  }

  private fun detectWebsiteUrl(input: String): String? {
    if (input.contains(' ')) return null
    val lower = input.lowercase()
    return when {
      lower.startsWith("https://") || lower.startsWith("http://") -> input
      DOMAIN_REGEX.matches(lower) -> "https://$input"
      else -> null
    }
  }

  private companion object {
    val DOMAIN_REGEX = Regex("^[a-z0-9-]+(\\.[a-z0-9-]+)+(/\\S*)?$")
  }
}
