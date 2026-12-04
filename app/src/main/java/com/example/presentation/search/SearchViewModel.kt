package com.example.presentation.search

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.LauncherContainer
import com.example.core.LauncherConstants
import com.example.core.LauncherResult
import com.example.domain.model.AppInfo
import com.example.domain.model.AppShortcutAction
import com.example.domain.model.SearchResult
import com.example.domain.repository.AppRepository
import com.example.domain.usecase.LaunchAppUseCase
import com.example.domain.usecase.SearchAppsUseCase
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SearchUiState(
  val query: String = "",
  val results: List<SearchResult> = emptyList(),
  val isLoading: Boolean = false,
)

sealed interface SearchEvent {
  data class ShowMessage(val message: String) : SearchEvent
  data object CloseSearch : SearchEvent
}

@OptIn(FlowPreview::class)
class SearchViewModel(
  private val appRepository: AppRepository,
  private val searchAppsUseCase: SearchAppsUseCase,
  private val launchAppUseCase: LaunchAppUseCase,
) : ViewModel() {

  private val rawQuery = MutableStateFlow("")
  private val debouncedQuery = rawQuery.debounce(LauncherConstants.SEARCH_DEBOUNCE_MS)

  private val _events = MutableSharedFlow<SearchEvent>()
  val events = _events.asSharedFlow()

  val uiState: StateFlow<SearchUiState> =
    combine(debouncedQuery, appRepository.appsState) { query, appsResult ->
        val apps: List<AppInfo> = (appsResult as? LauncherResult.Success)?.data.orEmpty()
        query to apps
      }
      .mapLatest { (query, apps) ->
        SearchUiState(
          query = rawQuery.value,
          results = searchAppsUseCase(query = query, installedApps = apps),
          isLoading = false,
        )
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SearchUiState())

  fun updateQuery(query: String) {
    rawQuery.value = query
  }

  fun clearQuery() {
    rawQuery.value = ""
  }

  suspend fun loadIcon(componentKey: String): Bitmap? = appRepository.getAppIcon(componentKey)

  suspend fun loadThemedGlyph(componentKey: String): Bitmap? =
    appRepository.getThemedGlyph(componentKey)

  fun launchApp(app: AppInfo) {
    viewModelScope.launch {
      launchAppUseCase
        .launchApp(app.componentKey)
        .onSuccess { _events.emit(SearchEvent.CloseSearch) }
        .onFailure {
          _events.emit(SearchEvent.ShowMessage(it.message ?: "Unable to launch ${app.label}"))
        }
    }
  }

  fun launchShortcut(shortcut: AppShortcutAction) {
    viewModelScope.launch {
      launchAppUseCase
        .launchShortcut(shortcut)
        .onSuccess { _events.emit(SearchEvent.CloseSearch) }
        .onFailure {
          _events.emit(SearchEvent.ShowMessage(it.message ?: "Unable to launch shortcut"))
        }
    }
  }

  class Factory(private val container: LauncherContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
      SearchViewModel(
        appRepository = container.appRepository,
        searchAppsUseCase = container.searchAppsUseCase,
        launchAppUseCase = container.launchAppUseCase,
      ) as T
  }
}
