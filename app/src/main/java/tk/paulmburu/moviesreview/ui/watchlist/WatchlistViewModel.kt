package tk.paulmburu.moviesreview.ui.watchlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import tk.paulmburu.moviesreview.domain.Movie
import tk.paulmburu.moviesreview.repository.MoviesRepository
import javax.inject.Inject

enum class WatchStatus { WANT, WATCHED }

@HiltViewModel
class WatchlistViewModel @Inject constructor(private val repository: MoviesRepository) : ViewModel() {
    val movies = repository.watchlist

    fun save(movie: Movie, state: WatchStatus) = viewModelScope.launch { repository.save(movie, state.name) }

    fun remove(movie: Movie) = viewModelScope.launch { repository.remove(movie) }
}
