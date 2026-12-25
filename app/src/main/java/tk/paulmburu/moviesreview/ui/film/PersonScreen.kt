package tk.paulmburu.moviesreview.ui.film

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import tk.paulmburu.moviesreview.R
import tk.paulmburu.moviesreview.model.Movie
import tk.paulmburu.moviesreview.model.PersonDetail
import tk.paulmburu.moviesreview.ui.browse.posterColumns
import tk.paulmburu.moviesreview.ui.browse.wide
import tk.paulmburu.moviesreview.ui.common.LoadStatus
import tk.paulmburu.moviesreview.ui.common.Message
import tk.paulmburu.moviesreview.ui.common.MovieCard
import tk.paulmburu.moviesreview.ui.common.Portrait
import tk.paulmburu.moviesreview.ui.common.PosterShape
import tk.paulmburu.moviesreview.ui.common.SectionTitle
import tk.paulmburu.moviesreview.ui.common.Skeleton
import tk.paulmburu.moviesreview.ui.common.imageUrl
import java.text.DateFormat
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun PersonScreen(links: FilmLinks, viewModel: PersonViewModel = hiltViewModel()) {
    val person by viewModel.person.collectAsStateWithLifecycle()
    val status by viewModel.refresher.status.collectAsStateWithLifecycle()
    FilmGridPage(
        barTitle = "", links.back, films = person?.films, origin = "person-${person?.id}", status,
        filmsTitle = stringResource(R.string.known_for), onRetry = viewModel.refresher::start, onOpen = links.film,
    ) { person?.let { PersonHeader(it) } }
}

@Composable
fun CollectionScreen(links: FilmLinks, viewModel: CollectionViewModel = hiltViewModel()) {
    val collection by viewModel.collection.collectAsStateWithLifecycle()
    val status by viewModel.refresher.status.collectAsStateWithLifecycle()
    FilmGridPage(
        barTitle = viewModel.route.name, links.back, collection?.films, origin = "collection-${viewModel.route.id}", status,
        filmsTitle = stringResource(R.string.films_in_collection), onRetry = viewModel.refresher::start, onOpen = links.film,
    ) {
        val page = collection ?: return@FilmGridPage
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            page.backdropPath?.let {
                AsyncImage(imageUrl(it, "w780"), null, Modifier.fillMaxWidth().aspectRatio(16 / 9f).clip(PosterShape))
            }
            if (page.overview.isNotBlank()) Text(page.overview, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

/** A heading followed by a grid of films: the shape of both person and collection pages. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilmGridPage(
    barTitle: String, onBack: (() -> Unit)?, films: List<Movie>?, origin: String, status: LoadStatus,
    filmsTitle: String, onRetry: () -> Unit, onOpen: (Movie, String) -> Unit, header: @Composable () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar({ Text(barTitle, maxLines = 1, overflow = TextOverflow.Ellipsis) }, navigationIcon = { onBack?.let { BackButton(it) } })
        }
    ) { padding ->
        LazyVerticalGrid(
            posterColumns(), Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp, padding.calculateTopPadding(), 16.dp, padding.calculateBottomPadding() + 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when {
                films != null -> {
                    wide("header", header)
                    if (films.isNotEmpty()) wide("title") { SectionTitle(filmsTitle) }
                    items(films, key = { it.id }) { MovieCard(it, origin, onOpen) }
                }
                status is LoadStatus.Failed -> wide("error") {
                    Message(
                        Icons.Rounded.CloudOff, stringResource(R.string.could_not_load), stringResource(status.message),
                        stringResource(R.string.retry), onRetry,
                    )
                }
                else -> items(9) { Skeleton(Modifier.fillMaxWidth().aspectRatio(2 / 3f)) }
            }
        }
    }
}

@Composable
private fun PersonHeader(person: PersonDetail) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Portrait(person.id, person.profilePath, 200.dp)
        Text(
            person.name, Modifier.padding(top = 8.dp).semantics { heading() },
            style = MaterialTheme.typography.displaySmall, textAlign = TextAlign.Center,
        )
        val life = when {
            person.birthday.isBlank() -> ""
            person.deathday.isBlank() -> stringResource(R.string.born, displayDate(person.birthday))
            else -> stringResource(R.string.born_died, displayDate(person.birthday), displayDate(person.deathday))
        }
        listOf(life, person.birthplace).filter { it.isNotBlank() }.forEach {
            Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
        var open by rememberSaveable { mutableStateOf(false) }
        Text(
            person.biography.ifBlank { stringResource(R.string.no_biography) },
            Modifier.widthIn(max = 640.dp).padding(top = 8.dp).animateContentSize(),
            style = MaterialTheme.typography.bodyLarge, maxLines = if (open) Int.MAX_VALUE else 6, overflow = TextOverflow.Ellipsis,
        )
        if (person.biography.length > 300) TextButton({ open = !open }) {
            Text(stringResource(if (open) R.string.review_less else R.string.review_more))
        }
    }
}

/** TMDB's `yyyy-MM-dd` in the reader's own style. */
private fun displayDate(date: String): String = try {
    DateFormat.getDateInstance(DateFormat.LONG).format(SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(date)!!)
} catch (_: ParseException) {
    date
}
