package tk.paulmburu.moviesreview.ui.watchlist

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import tk.paulmburu.moviesreview.database.WatchlistMovie
import tk.paulmburu.moviesreview.domain.Movie

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WatchlistScreen(movies: List<WatchlistMovie>, onBack: () -> Unit, onMovieClick: (Movie) -> Unit, onRemove: (Movie) -> Unit) {
    var selected by rememberSaveable { mutableStateOf(WatchStatus.WANT) }
    Scaffold(topBar = {
        @OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
        TopAppBar(
            title = { Text("My watchlist") },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } }
        )
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected == WatchStatus.WANT, onClick = { selected = WatchStatus.WANT }, label = { Text("Want to watch") })
                FilterChip(selected == WatchStatus.WATCHED, onClick = { selected = WatchStatus.WATCHED }, label = { Text("Watched") })
            }
            val visible = movies.filter { it.state == selected.name }
            if (visible.isEmpty()) {
                Text("Nothing here yet. Save a movie from its details.", Modifier.padding(24.dp), style = MaterialTheme.typography.bodyLarge)
            } else {
                val largeText = LocalConfiguration.current.fontScale >= 1.3f
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(visible, key = { it.movieKey }) { saved ->
                        val movie = saved.asMovie()
                        Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp).clickable { onMovieClick(movie) }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AsyncImage(
                                    model = movie.poster_path?.let { "https://image.tmdb.org/t/p/w185$it" },
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.width(72.dp).height(104.dp)
                                )
                                Column(Modifier.weight(1f).padding(12.dp)) {
                                    Text(movie.title, style = MaterialTheme.typography.titleMedium,
                                        maxLines = if (largeText) 3 else 2, overflow = TextOverflow.Ellipsis)
                                    Text(movie.release_date.take(4).ifBlank { "Date unknown" }, style = MaterialTheme.typography.bodyMedium)
                                    if (largeText) {
                                        TextButton(onClick = { onRemove(movie) }) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = null)
                                            Text("Remove")
                                        }
                                    }
                                }
                                if (!largeText) {
                                    IconButton(onClick = { onRemove(movie) }) {
                                        Icon(Icons.Default.DeleteOutline, "Remove ${movie.title} from watchlist")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
