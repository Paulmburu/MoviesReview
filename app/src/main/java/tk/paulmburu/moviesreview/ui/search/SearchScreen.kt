package tk.paulmburu.moviesreview.ui.search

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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import tk.paulmburu.moviesreview.domain.Movie
import tk.paulmburu.moviesreview.ui.ratingLabel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(viewModel: SearchViewModel, state: SearchState, onBack: () -> Unit, onMovieClick: (Movie) -> Unit) {
    var genreMenu by remember { mutableStateOf(false) }
    var ratingMenu by remember { mutableStateOf(false) }
    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Find a movie") },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } }
        )
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::query,
                label = { Text("Search titles") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            )
            FlowRow(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Column {
                    OutlinedButton(onClick = { genreMenu = true }) { Text(state.genre?.name ?: "Genre") }
                    DropdownMenu(expanded = genreMenu, onDismissRequest = { genreMenu = false }) {
                        DropdownMenuItem(text = { Text("Any genre") }, onClick = { viewModel.genre(null); genreMenu = false })
                        state.genres.forEach { genre ->
                            DropdownMenuItem(text = { Text(genre.name) }, onClick = { viewModel.genre(genre); genreMenu = false })
                        }
                    }
                }
                OutlinedTextField(
                    value = state.year,
                    onValueChange = viewModel::year,
                    label = { Text("Year") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.width(92.dp)
                )
                Column {
                    OutlinedButton(onClick = { ratingMenu = true }) { Text(state.rating?.let { "$it+ ★" } ?: "Rating") }
                    DropdownMenu(expanded = ratingMenu, onDismissRequest = { ratingMenu = false }) {
                        DropdownMenuItem(text = { Text("Any rating") }, onClick = { viewModel.rating(null); ratingMenu = false })
                        (5..9).forEach { rating ->
                            DropdownMenuItem(text = { Text("$rating+ stars") }, onClick = { viewModel.rating(rating); ratingMenu = false })
                        }
                    }
                }
            }
            if (state.genre != null || state.year.isNotEmpty() || state.rating != null) {
                TextButton(onClick = viewModel::clear, modifier = Modifier.padding(start = 12.dp)) { Text("Clear filters") }
            }
            if (state.error != null) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(state.error, Modifier.weight(1f))
                    TextButton(onClick = viewModel::retry) { Text("Retry") }
                }
            }
            if (state.loading && state.movies.isEmpty()) {
                CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally).padding(24.dp))
            } else if (state.movies.isEmpty() && state.error == null && state.page >= state.totalPages) {
                Text("No movies found. Try another title or filter.", Modifier.padding(24.dp), style = MaterialTheme.typography.bodyLarge)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (state.movies.isEmpty()) {
                        item { Text("No matches on this page. Load more to keep looking.", Modifier.padding(24.dp)) }
                    }
                    items(state.movies, key = { it.tmdb_id ?: "${it.title}:${it.release_date}" }) { movie ->
                        Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp).clickable { onMovieClick(movie) }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AsyncImage(
                                    model = movie.poster_path?.let { "https://image.tmdb.org/t/p/w185$it" },
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.width(72.dp).height(104.dp)
                                )
                                Column(Modifier.padding(12.dp)) {
                                    Text(movie.title, style = MaterialTheme.typography.titleMedium)
                                    Text("${movie.release_date.take(4).ifBlank { "Date unknown" }}  •  ${movie.ratingLabel()}", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                    if (state.page < state.totalPages) {
                        item {
                            Button(onClick = viewModel::loadMore, enabled = !state.loading, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                                Text(if (state.loading) "Loading…" else "Load more")
                            }
                        }
                    }
                }
            }
        }
    }
}
