package com.example.domain.model

sealed interface SearchResult {
  val stableKey: String
  val title: String
  val subtitle: String?

  data class AppMatch(
    val app: AppInfo,
    val score: Int,
  ) : SearchResult {
    override val stableKey: String = "app:${app.componentKey}"
    override val title: String = app.label
    override val subtitle: String? = app.category.takeIf { it != AppCategory.OTHER }?.displayName
  }

  data class ShortcutMatch(
    val shortcut: AppShortcutAction,
    val ownerAppLabel: String,
  ) : SearchResult {
    override val stableKey: String = "shortcut:${shortcut.packageName}:${shortcut.id}"
    override val title: String = shortcut.shortLabel
    override val subtitle: String = ownerAppLabel
  }

  data class WebsiteMatch(
    val url: String,
    override val title: String,
    override val subtitle: String = "Open website",
  ) : SearchResult {
    override val stableKey: String = "web:$url"
  }
}

interface SearchActionProvider {
  val providerId: String
  suspend fun search(query: String): List<SearchResult>
}
