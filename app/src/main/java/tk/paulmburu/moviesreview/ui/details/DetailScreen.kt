package tk.paulmburu.moviesreview.ui.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import tk.paulmburu.moviesreview.domain.Movie

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(movie: Movie, onBack: () -> Unit) {
    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Movie details") },
            navigationIcon = { TextButton(onClick = onBack) { Text("Back") } }
        )
    }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(Modifier.fillMaxWidth().height(340.dp), contentAlignment = Alignment.Center) {
                if (movie.poster_path.isNullOrBlank()) {
                    Text("No poster available")
                } else {
                    AsyncImage(
                        model = "https://image.tmdb.org/t/p/w780${movie.poster_path}",
                        contentDescription = "Poster for ${movie.title}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Text(movie.title, Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.headlineMedium)
            Text(
                "★ ${movie.vote_average.ifBlank { "Unrated" }}  •  ${movie.release_date.ifBlank { "Release date unknown" }}",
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
