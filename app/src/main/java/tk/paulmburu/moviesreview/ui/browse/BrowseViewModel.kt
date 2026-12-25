package tk.paulmburu.moviesreview.ui.browse

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import tk.paulmburu.moviesreview.data.MoviesRepository
import tk.paulmburu.moviesreview.model.Movie
import tk.paulmburu.moviesreview.model.MovieList
import tk.paulmburu.moviesreview.ui.common.Refresher
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class BrowseViewModel @Inject constructor(
    private val repository: MoviesRepository,
    private val state: SavedStateHandle,
) : ViewModel() {
    val selected: StateFlow<MovieList> = state.getStateFlow("list", MovieList.POPULAR)
    val trendingList: StateFlow<MovieList> = state.getStateFlow("trending", MovieList.TRENDING_WEEK)

    // One pager per list, kept so that going back to a list keeps the pages already loaded.
    private val pagers = mutableMapOf<MovieList, Flow<PagingData<Movie>>>()
    val films: Flow<PagingData<Movie>> = selected.flatMapLatest { list ->
        pagers.getOrPut(list) { repository.pagedList(list).cachedIn(viewModelScope) }
    }

    val trending: StateFlow<List<Movie>> = trendingList.flatMapLatest { repository.list(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val savedAt: StateFlow<Long?> = selected.flatMapLatest { repository.fetchedAt(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    // A failure is not shown: the film list below reports the same problem.
    private val trendingRefresher = Refresher(viewModelScope) { force ->
        repository.refreshList(MovieList.TRENDING_WEEK, force)
        repository.refreshList(MovieList.TRENDING_DAY, force)
    }

    fun select(list: MovieList) { state["list"] = list }
    fun selectTrending(list: MovieList) { state["trending"] = list }
    fun refreshTrending() = trendingRefresher.start()
}
