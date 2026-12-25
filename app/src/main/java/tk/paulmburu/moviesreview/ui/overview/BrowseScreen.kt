package tk.paulmburu.moviesreview.ui.overview

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import tk.paulmburu.moviesreview.domain.Movie
import tk.paulmburu.moviesreview.ui.ratingLabel
import tk.paulmburu.moviesreview.ui.theme.MoviesTheme

@Composable
fun BrowseScreen(
    viewModel: OverviewViewModel,
    onMovieClick: (Movie) -> Unit,
    modifier: Modifier = Modifier,
    onSearch: () -> Unit = {},
    onWatchlist: () -> Unit = {},
    onAbout: () -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    BrowseContent(state, viewModel::select, viewModel::refresh, viewModel::retry, onMovieClick,
        modifier = modifier, onSearch = onSearch, onWatchlist = onWatchlist, onAbout = onAbout)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BrowseContent(
    state: BrowseState,
    onCategory: (MovieCategory) -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onMovieClick: (Movie) -> Unit,
    modifier: Modifier = Modifier,
    onSearch: () -> Unit = {},
    onWatchlist: () -> Unit = {},
    onAbout: () -> Unit = {}
) {
    val scrollStates = rememberSaveableStateHolder()
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Movies", style = MaterialTheme.typography.titleLarge, maxLines = 1) },
                actions = {
                    IconButton(onClick = onSearch) { Icon(Icons.Default.Search, contentDescription = "Search movies") }
                    IconButton(onClick = onWatchlist) { Icon(Icons.Default.Bookmarks, contentDescription = "My watchlist") }
                    IconButton(onClick = onRefresh, enabled = !state.refreshing && !state.loading) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh movies")
                    }
                    IconButton(onClick = onAbout) { Icon(Icons.Default.Info, contentDescription = "About") }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            FlowRow(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = state.category == MovieCategory.POPULAR,
                    onClick = { onCategory(MovieCategory.POPULAR) },
                    label = { Text("Popular", maxLines = 1) }
                )
                FilterChip(
                    selected = state.category == MovieCategory.UPCOMING,
                    onClick = { onCategory(MovieCategory.UPCOMING) },
                    label = { Text("Upcoming", maxLines = 1) }
                )
            }
            if (state.error != null && state.movies.isNotEmpty()) {
                Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Refresh failed. Showing saved movies.", Modifier.weight(1f))
                        TextButton(onClick = onRetry) {
                            Icon(Icons.Default.Replay, contentDescription = null)
                            Text("Retry")
                        }
                    }
                }
            }
            PullToRefreshBox(
                isRefreshing = state.refreshing,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize()
            ) {
                when {
                    state.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center).testTag("loading"))
                    state.error != null && state.movies.isEmpty() -> MessageState(
                        "Could not load movies", "Check your connection and try again.", onRetry
                    )
                    state.movies.isEmpty() -> MessageState("No movies yet", "Pull down to refresh.", onRetry)
                    else -> scrollStates.SaveableStateProvider("${state.category.name}_${LocalConfiguration.current.orientation}") {
                        val gridState = rememberLazyGridState()
                        LazyVerticalGrid(
                            columns = if (LocalConfiguration.current.fontScale >= 1.3f) GridCells.Fixed(1)
                                else GridCells.Adaptive(minSize = 100.dp),
                            state = gridState,
                            modifier = Modifier.fillMaxSize().testTag("movie_grid"),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(state.movies, key = { it.tmdb_id ?: "${it.title}:${it.release_date}" }) { movie ->
                                MovieCard(movie) { onMovieClick(movie) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageState(title: String, subtitle: String, onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onRetry) {
            Icon(Icons.Default.Replay, contentDescription = null)
            Text("Retry")
        }
    }
}

@Composable
private fun MovieCard(movie: Movie, onClick: () -> Unit) {
    val largeText = LocalConfiguration.current.fontScale >= 1.3f
    Card(
        Modifier.fillMaxWidth().clickable(onClick = onClick).testTag("movie_${movie.title}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        if (largeText) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Poster(movie, Modifier.width(80.dp).height(120.dp))
                Column(Modifier.weight(1f).padding(12.dp)) {
                    Text(movie.title, style = MaterialTheme.typography.titleMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(8.dp))
                    Text(movie.ratingLabel(), style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else {
            Column {
                Poster(movie, Modifier.fillMaxWidth().aspectRatio(2f / 3f))
                Text(movie.title, Modifier.padding(start = 12.dp, end = 12.dp, top = 10.dp), style = MaterialTheme.typography.titleMedium, maxLines = 2)
                Text(movie.ratingLabel(), Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun Poster(movie: Movie, modifier: Modifier) {
    var posterFailed by remember(movie.poster_path) { mutableStateOf(false) }
    Box(modifier, contentAlignment = Alignment.Center) {
        if (movie.poster_path.isNullOrBlank()) {
            Text("No poster", style = MaterialTheme.typography.bodySmall)
        } else {
            AsyncImage(
                model = "https://image.tmdb.org/t/p/w342${movie.poster_path}",
                contentDescription = "Poster for ${movie.title}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                onError = { posterFailed = true },
                onSuccess = { posterFailed = false }
            )
            if (posterFailed) Text("Poster unavailable", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun BrowsePreview() {
    MoviesTheme {
        BrowseContent(
            BrowseState(movies = listOf(Movie("A quiet evening", "A short synopsis", "2026-01-01", "7.8", null, "en")), loading = false),
            {}, {}, {}, {}
        )
    }
}
