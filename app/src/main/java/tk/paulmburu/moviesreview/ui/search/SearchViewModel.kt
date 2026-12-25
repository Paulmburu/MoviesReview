package tk.paulmburu.moviesreview.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import tk.paulmburu.moviesreview.database.watchlistKey
import tk.paulmburu.moviesreview.domain.Movie
import tk.paulmburu.moviesreview.network.MovieGenre
import tk.paulmburu.moviesreview.repository.MoviesRepository
import tk.paulmburu.moviesreview.utils.Error
import tk.paulmburu.moviesreview.utils.Success
import javax.inject.Inject

data class SearchState(
    val query: String = "",
    val genre: MovieGenre? = null,
    val genres: List<MovieGenre> = emptyList(),
    val year: String = "",
    val rating: Int? = null,
    val movies: List<Movie> = emptyList(),
    val page: Int = 0,
    val totalPages: Int = 1,
    val loading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class SearchViewModel @Inject constructor(private val repository: MoviesRepository) : ViewModel() {
    private val _state = MutableStateFlow(SearchState())
    val state = _state.asStateFlow()
    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            val genres = repository.genres()
            if (genres is Success) _state.value = _state.value.copy(genres = genres.data)
        }
        search()
    }

    fun query(value: String) = update { it.copy(query = value) }
    fun genre(value: MovieGenre?) = update { it.copy(genre = value) }
    fun year(value: String) = update { it.copy(year = value.filter(Char::isDigit).take(4)) }
    fun rating(value: Int?) = update { it.copy(rating = value) }
    fun clear() = update { it.copy(genre = null, year = "", rating = null) }
    fun retry() = if (_state.value.page > 0) loadMore() else search()

    private fun update(change: (SearchState) -> SearchState) {
        _state.value = change(_state.value)
        search()
    }

    private fun search() {
        searchJob?.cancel()
        _state.value = _state.value.copy(movies = emptyList(), page = 0, loading = true, error = null)
        searchJob = viewModelScope.launch {
            delay(350)
            load(1)
        }
    }

    fun loadMore() {
        val current = _state.value
        if (current.loading || current.page >= current.totalPages) return
        searchJob = viewModelScope.launch { load(current.page + 1) }
    }

    private suspend fun load(page: Int) {
        val current = _state.value
        if (current.year.isNotEmpty() && current.year.length != 4) {
            _state.value = current.copy(loading = false, error = "Enter a 4-digit year")
            return
        }
        _state.value = current.copy(loading = true, error = null)
        when (val result = repository.search(current.query.trim(), current.genre?.id, current.year.toIntOrNull(), current.rating, page)) {
            is Success -> _state.value = _state.value.copy(
                // TMDB repeats films across pages, and duplicate list keys crash the screen.
                movies = (current.movies + result.data.movies).distinctBy { it.watchlistKey() },
                page = page,
                totalPages = result.data.totalPages,
                loading = false
            )
            is Error -> _state.value = _state.value.copy(loading = false, error = result.e.message ?: "Could not find movies")
            else -> _state.value = _state.value.copy(loading = false)
        }
    }
}
