package tk.paulmburu.moviesreview.ui.overview

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.asFlow
import coil.compose.AsyncImage
import tk.paulmburu.moviesreview.domain.Movie

@Composable
fun BrowseScreen(viewModel: OverviewViewModel, onMovieClick: (Movie) -> Unit) {
    val state by viewModel.state.asFlow().collectAsStateWithLifecycle(BrowseState())
    BrowseContent(state, viewModel::select, viewModel::refresh, viewModel::retry, onMovieClick)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowseContent(
    state: BrowseState,
    onCategory: (MovieCategory) -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onMovieClick: (Movie) -> Unit
) {
    val scrollStates = rememberSaveableStateHolder()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Movies Review") },
                actions = { TextButton(onClick = onRefresh) { Text("Refresh") } }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = state.category == MovieCategory.POPULAR,
                    onClick = { onCategory(MovieCategory.POPULAR) },
                    label = { Text("Popular") }
                )
                FilterChip(
                    selected = state.category == MovieCategory.UPCOMING,
                    onClick = { onCategory(MovieCategory.UPCOMING) },
                    label = { Text("Upcoming") }
                )
            }
            if (state.error != null && state.movies.isNotEmpty()) {
                Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Refresh failed. Showing saved movies.", Modifier.weight(1f))
                        TextButton(onClick = onRetry) { Text("Retry") }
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
                    else -> scrollStates.SaveableStateProvider(state.category.name) {
                        val gridState = rememberLazyGridState()
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 148.dp),
                            state = gridState,
                            modifier = Modifier.fillMaxSize().testTag("movie_grid"),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(state.movies, key = { it.title }) { movie ->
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
        Button(onClick = onRetry) { Text("Retry") }
    }
}

@Composable
private fun MovieCard(movie: Movie, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick).testTag("movie_${movie.title}")) {
        Column {
            Box(Modifier.fillMaxWidth().height(220.dp), contentAlignment = Alignment.Center) {
                if (movie.poster_path.isNullOrBlank()) {
                    Text("No poster", style = MaterialTheme.typography.bodySmall)
                } else {
                    AsyncImage(
                        model = "https://image.tmdb.org/t/p/w342${movie.poster_path}",
                        contentDescription = "Poster for ${movie.title}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Text(movie.title, Modifier.padding(start = 12.dp, end = 12.dp, top = 10.dp), style = MaterialTheme.typography.titleMedium, maxLines = 2)
            Text("★ ${movie.vote_average.ifBlank { "Unrated" }}", Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp), style = MaterialTheme.typography.bodyMedium)
        }
    }
}
