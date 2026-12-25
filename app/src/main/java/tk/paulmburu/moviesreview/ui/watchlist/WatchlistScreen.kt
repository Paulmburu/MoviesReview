package tk.paulmburu.moviesreview.ui.watchlist

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxDefaults
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import tk.paulmburu.moviesreview.R
import tk.paulmburu.moviesreview.data.MoviesRepository
import tk.paulmburu.moviesreview.model.SavedMovie
import tk.paulmburu.moviesreview.model.WatchState
import tk.paulmburu.moviesreview.ui.common.ChoiceButtons
import tk.paulmburu.moviesreview.ui.common.Message
import tk.paulmburu.moviesreview.ui.common.PosterImage
import tk.paulmburu.moviesreview.ui.common.PosterShape
import tk.paulmburu.moviesreview.ui.common.Rating
import tk.paulmburu.moviesreview.ui.common.sharedPoster
import javax.inject.Inject

@HiltViewModel
class WatchlistViewModel @Inject constructor(private val repository: MoviesRepository) : ViewModel() {
    /** Null until the database has answered. */
    val films: StateFlow<List<SavedMovie>?> =
        repository.watchlist.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setState(film: SavedMovie, state: WatchState) { viewModelScope.launch { repository.setState(film.key, state) } }
    fun remove(film: SavedMovie) { viewModelScope.launch { repository.remove(film.key) } }
    fun restore(film: SavedMovie) { viewModelScope.launch { repository.restore(film) } }
}

@Composable
fun WatchlistScreen(
    contentPadding: PaddingValues,
    onOpen: (SavedMovie, String) -> Unit,
    onBrowse: () -> Unit,
    viewModel: WatchlistViewModel = hiltViewModel(),
) {
    val films by viewModel.films.collectAsStateWithLifecycle()
    films?.let {
        WatchlistContent(it, contentPadding, onOpen, onBrowse, viewModel::setState, viewModel::remove, viewModel::restore)
    }
}

@Composable
fun WatchlistContent(
    films: List<SavedMovie>,
    contentPadding: PaddingValues,
    onOpen: (SavedMovie, String) -> Unit,
    onBrowse: () -> Unit,
    onState: (SavedMovie, WatchState) -> Unit,
    onRemove: (SavedMovie) -> Unit,
    onRestore: (SavedMovie) -> Unit,
) {
    var shown by rememberSaveable { mutableStateOf(WatchState.WANT) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current
    val remove: (SavedMovie) -> Unit = { film ->
        onRemove(film)
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(
                resources.getString(R.string.removed, film.title), resources.getString(R.string.undo), duration = SnackbarDuration.Long,
            )
            if (result == SnackbarResult.ActionPerformed) onRestore(film)
        }
    }
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize().testTag("watchlist"),
            contentPadding = PaddingValues(
                16.dp, contentPadding.calculateTopPadding() + 16.dp, 16.dp, contentPadding.calculateBottomPadding() + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item("title") {
                Text(stringResource(R.string.watchlist), Modifier.semantics { heading() }, style = MaterialTheme.typography.displayMedium)
            }
            if (films.isEmpty()) {
                item("empty") {
                    Message(
                        Icons.Rounded.BookmarkBorder, stringResource(R.string.no_saved), stringResource(R.string.no_saved_body),
                        stringResource(R.string.browse_films), onBrowse, Modifier.animateItem(),
                    )
                }
                return@LazyColumn
            }
            item("choice") {
                ChoiceButtons(
                    listOf(WatchState.WANT to stringResource(R.string.to_watch), WatchState.WATCHED to stringResource(R.string.watched)),
                    shown, { shown = it },
                )
            }
            val visible = films.filter { it.state == shown }
            if (visible.isEmpty()) item("none") {
                if (shown == WatchState.WATCHED) Message(
                    Icons.Rounded.Check, stringResource(R.string.no_watched), stringResource(R.string.no_watched_body), null, {},
                ) else Message(
                    Icons.Rounded.BookmarkBorder, stringResource(R.string.all_watched), null, stringResource(R.string.browse_films), onBrowse,
                )
            }
            items(visible, key = { it.key }) { film ->
                SavedRow(film, onOpen, onState, remove, Modifier.animateItem())
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = contentPadding.calculateBottomPadding()))
    }
}

@Composable
private fun SavedRow(
    film: SavedMovie, onOpen: (SavedMovie, String) -> Unit, onState: (SavedMovie, WatchState) -> Unit,
    onRemove: (SavedMovie) -> Unit, modifier: Modifier,
) {
    // Not rememberSwipeToDismissBoxState: it saves "swiped away" under the film's key, so a film brought back by Undo
    // would dismiss itself again.
    val threshold = SwipeToDismissBoxDefaults.positionalThreshold
    val swipe = remember { SwipeToDismissBoxState(SwipeToDismissBoxValue.Settled, threshold) }
    val shape = RoundedCornerShape(24.dp)
    SwipeToDismissBox(
        state = swipe,
        modifier = modifier.testTag("saved_${film.key}"),
        onDismiss = { onRemove(film) },
        backgroundContent = {
            Box(
                Modifier.fillMaxSize().clip(shape).background(MaterialTheme.colorScheme.errorContainer).padding(horizontal = 24.dp),
                contentAlignment = if (swipe.dismissDirection == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart else Alignment.CenterEnd,
            ) { Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.onErrorContainer) }
        },
    ) {
        val key = "saved-${film.key}"
        Row(
            Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surfaceContainer)
                .clickable { onOpen(film, key) }.padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            PosterImage(film.posterPath, Modifier.size(64.dp, 96.dp).sharedPoster(key, PosterShape).clip(PosterShape))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(film.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(film.releaseDate.take(4), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Rating(film.rating)
            }
            val watched = film.state == WatchState.WATCHED
            IconToggleButton(watched, { onState(film, if (it) WatchState.WATCHED else WatchState.WANT) }) {
                Icon(Icons.Rounded.Check, stringResource(if (watched) R.string.mark_unwatched else R.string.mark_watched, film.title))
            }
            IconButton({ onRemove(film) }) { Icon(Icons.Rounded.Delete, stringResource(R.string.remove, film.title)) }
        }
    }
}
