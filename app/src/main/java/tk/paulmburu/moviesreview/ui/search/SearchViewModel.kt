package tk.paulmburu.moviesreview.ui.search

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import androidx.paging.PagingData
import androidx.paging.cachedIn
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.json.Json
import tk.paulmburu.moviesreview.data.MoviesRepository
import tk.paulmburu.moviesreview.model.Filters
import tk.paulmburu.moviesreview.model.Genre
import tk.paulmburu.moviesreview.model.SearchHit
import tk.paulmburu.moviesreview.model.WatchProvider
import tk.paulmburu.moviesreview.ui.Search
import tk.paulmburu.moviesreview.ui.common.Refresher
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val state: SavedStateHandle,
    repository: MoviesRepository,
) : ViewModel() {
    private val route: Search = state.toRoute()

    // Compose state rather than a flow: a text field needs its new value in the same frame.
    var query by mutableStateOf(state["text"] ?: route.query)
        private set

    val filters: StateFlow<Filters> = state.getStateFlow<String?>("filters", null).map { decode(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, decode(state["filters"]))

    val results: Flow<PagingData<SearchHit>> = combine(
        snapshotFlow { query.trim() }.debounce { if (it.isEmpty()) 0 else 350 }.distinctUntilChanged(),
        filters,
        ::Pair,
    ).flatMapLatest { (text, filters) -> repository.search(text, filters) }.cachedIn(viewModelScope)

    val genres: StateFlow<List<Genre>> = repository.genres().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val providers: StateFlow<List<WatchProvider>> =
        repository.providers().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Without these the sheet simply has no genre or service choices; the results report the failure.
    private val options = Refresher(viewModelScope) { repository.refreshFilterOptions() }

    fun search(text: String) {
        query = text
        state["text"] = text
    }

    fun setFilters(filters: Filters) { state["filters"] = Json.encodeToString(filters) }

    fun loadOptions() = options.start()

    private fun decode(saved: String?): Filters =
        saved?.let { Json.decodeFromString(it) } ?: Filters(genreIds = setOfNotNull(route.genreId))
}
