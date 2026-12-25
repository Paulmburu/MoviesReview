package tk.paulmburu.moviesreview.ui.film

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import tk.paulmburu.moviesreview.data.MoviesRepository
import tk.paulmburu.moviesreview.data.SettingsRepository
import tk.paulmburu.moviesreview.model.CollectionDetail
import tk.paulmburu.moviesreview.model.Movie
import tk.paulmburu.moviesreview.model.MovieDetail
import tk.paulmburu.moviesreview.model.PersonDetail
import tk.paulmburu.moviesreview.model.WatchState
import tk.paulmburu.moviesreview.ui.Collection
import tk.paulmburu.moviesreview.ui.Film
import tk.paulmburu.moviesreview.ui.Person
import tk.paulmburu.moviesreview.ui.common.Refresher
import javax.inject.Inject

private val whileShown = SharingStarted.WhileSubscribed(5_000)

@HiltViewModel
class FilmViewModel @Inject constructor(
    state: SavedStateHandle,
    private val repository: MoviesRepository,
    settings: SettingsRepository,
) : ViewModel() {
    val route: Film = state.toRoute()
    val film: StateFlow<MovieDetail?> = repository.movieDetail(route.id).stateIn(viewModelScope, whileShown, null)
    val region: StateFlow<String> = settings.region.stateIn(viewModelScope, whileShown, "")

    /** Null while the film is not on the watchlist. */
    val watchState: StateFlow<WatchState?> = repository.watchlist
        .map { saved -> saved.find { it.tmdbId == route.id }?.state }
        .stateIn(viewModelScope, whileShown, null)
    val refresher = Refresher(viewModelScope) { force -> repository.refreshMovieDetail(route.id, force) }

    fun setWatchState(movie: Movie, state: WatchState?) {
        viewModelScope.launch { if (state == null) repository.remove(movie) else repository.save(movie, state) }
    }
}

@HiltViewModel
class PersonViewModel @Inject constructor(state: SavedStateHandle, repository: MoviesRepository) : ViewModel() {
    private val id = state.toRoute<Person>().id
    val person: StateFlow<PersonDetail?> = repository.person(id).stateIn(viewModelScope, whileShown, null)
    val refresher = Refresher(viewModelScope) { force -> repository.refreshPerson(id, force) }
}

@HiltViewModel
class CollectionViewModel @Inject constructor(state: SavedStateHandle, repository: MoviesRepository) : ViewModel() {
    val route: Collection = state.toRoute()
    val collection: StateFlow<CollectionDetail?> = repository.collection(route.id).stateIn(viewModelScope, whileShown, null)
    val refresher = Refresher(viewModelScope) { force -> repository.refreshCollection(route.id, force) }
}
