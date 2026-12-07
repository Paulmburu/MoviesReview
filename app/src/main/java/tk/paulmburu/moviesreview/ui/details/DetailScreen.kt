package tk.paulmburu.moviesreview.ui.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import coil.compose.AsyncImage
import tk.paulmburu.moviesreview.domain.Movie
import tk.paulmburu.moviesreview.ui.watchlist.WatchStatus
import tk.paulmburu.moviesreview.ui.theme.MoviesTheme
import tk.paulmburu.moviesreview.ui.ratingLabel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(
    movie: Movie,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    savedStatus: WatchStatus? = null,
    onSave: (WatchStatus) -> Unit = {},
    onRemove: () -> Unit = {}
) {
    var posterFailed by remember(movie.poster_path) { mutableStateOf(false) }
    val posterHeight = minOf(240.dp, (LocalConfiguration.current.screenHeightDp * 0.34f).dp)
    Scaffold(modifier = modifier, topBar = {
        TopAppBar(
            title = { Text("Movie details") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )
    }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(Modifier.fillMaxWidth().height(posterHeight), contentAlignment = Alignment.Center) {
                if (movie.poster_path.isNullOrBlank()) {
                    Text("No poster available")
                } else {
                    AsyncImage(
                        model = "https://image.tmdb.org/t/p/w780${movie.poster_path}",
                        contentDescription = "Poster for ${movie.title}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        onError = { posterFailed = true },
                        onSuccess = { posterFailed = false }
                    )
                    if (posterFailed) Text("Poster unavailable")
                }
            }
            Text(movie.title, Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.headlineMedium)
            FlowRow(
                Modifier.padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = { onSave(WatchStatus.WANT) },
                    modifier = Modifier.semantics { stateDescription = if (savedStatus == WatchStatus.WANT) "Saved" else "Not saved" }
                ) {
                    Icon(if (savedStatus == WatchStatus.WANT) Icons.Default.Bookmark else Icons.Default.BookmarkAdd, contentDescription = null)
                    Text("Want to watch")
                }
                OutlinedButton(
                    onClick = { onSave(WatchStatus.WATCHED) },
                    modifier = Modifier.semantics { stateDescription = if (savedStatus == WatchStatus.WATCHED) "Saved" else "Not saved" }
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null)
                    Text("Watched")
                }
                if (savedStatus != null) {
                    TextButton(onClick = onRemove) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = null)
                        Text("Remove")
                    }
                }
            }
            Text(
                "${movie.ratingLabel()}  •  ${movie.release_date.ifBlank { "Release date unknown" }}",
                Modifier.padding(horizontal = 20.dp),
                style = MaterialTheme.typography.titleMedium
            )
            Text("Overview", Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.titleLarge)
            Text(
                movie.overview.ifBlank { "No overview available." },
                Modifier.padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DetailPreview() {
    MoviesTheme {
        DetailScreen(Movie("A quiet evening", "A short synopsis of the film.", "2026-01-01", "7.8", null, "en"), onBack = {})
    }
}
