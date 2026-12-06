package tk.paulmburu.moviesreview.ui.overview

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import tk.paulmburu.moviesreview.domain.Movie
import tk.paulmburu.moviesreview.interactors.GetAvailablePopularMoviesUseCase
import tk.paulmburu.moviesreview.interactors.GetAvailableUpcomingMoviesUseCase
import tk.paulmburu.moviesreview.utils.Error
import tk.paulmburu.moviesreview.utils.Success
import javax.inject.Inject

enum class MovieCategory { POPULAR, UPCOMING }

data class BrowseState(
    val category: MovieCategory = MovieCategory.POPULAR,
    val movies: List<Movie> = emptyList(),
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null
)

class OverviewViewModel @Inject constructor(
    private val popular: GetAvailablePopularMoviesUseCase,
    private val upcoming: GetAvailableUpcomingMoviesUseCase
) : ViewModel() {
    private val _state = MutableLiveData(BrowseState())
    val state: LiveData<BrowseState> = _state
    private var loadJob: Job? = null

    init { load() }

    fun select(category: MovieCategory) {
        if (_state.value?.category == category) return
        _state.value = BrowseState(category = category)
        load()
    }

    fun refresh() = load(refresh = true)

    fun retry() = load(refresh = true)

    private fun load(refresh: Boolean = false) {
        loadJob?.cancel()
        val current = _state.value ?: BrowseState()
        _state.value = current.copy(
            loading = current.movies.isEmpty(),
            refreshing = refresh && current.movies.isNotEmpty(),
            error = null
        )
        loadJob = viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                when (current.category) {
                    MovieCategory.POPULAR -> popular.invoke(refresh)
                    MovieCategory.UPCOMING -> upcoming.invoke(refresh)
                }
            }
            _state.value = when (result) {
                is Success -> current.copy(movies = result.data, loading = false)
                is Error -> current.copy(loading = false, error = result.e.message ?: "Could not load movies")
                else -> current.copy(loading = false)
            }
        }
    }
}
