package tk.paulmburu.moviesreview.ui.film

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import tk.paulmburu.moviesreview.R
import tk.paulmburu.moviesreview.model.CollectionSummary
import tk.paulmburu.moviesreview.model.Genre
import tk.paulmburu.moviesreview.model.Movie
import tk.paulmburu.moviesreview.model.MovieDetail
import tk.paulmburu.moviesreview.model.Offer
import tk.paulmburu.moviesreview.model.PersonSummary
import tk.paulmburu.moviesreview.model.Review
import tk.paulmburu.moviesreview.model.WatchState
import tk.paulmburu.moviesreview.ui.Film
import tk.paulmburu.moviesreview.ui.common.LoadStatus
import tk.paulmburu.moviesreview.ui.common.LocalAnimatedScope
import tk.paulmburu.moviesreview.ui.common.Message
import tk.paulmburu.moviesreview.ui.common.MovieCard
import tk.paulmburu.moviesreview.ui.common.PersonTile
import tk.paulmburu.moviesreview.ui.common.PosterImage
import tk.paulmburu.moviesreview.ui.common.PosterShape
import tk.paulmburu.moviesreview.ui.common.SectionTitle
import tk.paulmburu.moviesreview.ui.common.Skeleton
import tk.paulmburu.moviesreview.ui.common.imageUrl
import tk.paulmburu.moviesreview.ui.common.openLink
import tk.paulmburu.moviesreview.ui.common.ratingText
import tk.paulmburu.moviesreview.ui.common.share
import tk.paulmburu.moviesreview.ui.common.sharedPoster
import tk.paulmburu.moviesreview.ui.theme.PosterTheme
import java.text.NumberFormat
import java.util.Locale

/** Where a film page can lead. [back] is null when there is nothing to go back to. */
class FilmLinks(
    val back: (() -> Unit)?,
    val film: (Movie, String) -> Unit,
    val person: (Int) -> Unit,
    val collection: (CollectionSummary) -> Unit,
    val genre: (Genre) -> Unit,
)

@Composable
fun FilmScreen(links: FilmLinks, viewModel: FilmViewModel = hiltViewModel()) {
    val film by viewModel.film.collectAsStateWithLifecycle()
    val watchState by viewModel.watchState.collectAsStateWithLifecycle()
    val status by viewModel.refresher.status.collectAsStateWithLifecycle()
    val region by viewModel.region.collectAsStateWithLifecycle()
    FilmContent(viewModel.route, film, status, watchState, region, links, viewModel.refresher::start, viewModel::setWatchState)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilmContent(
    route: Film,
    film: MovieDetail?,
    status: LoadStatus,
    watchState: WatchState?,
    region: String,
    links: FilmLinks,
    onRetry: () -> Unit,
    onWatchState: (Movie, WatchState?) -> Unit,
) {
    val posterPath = film?.movie?.posterPath ?: route.posterPath
    val title = film?.movie?.title ?: route.title
    PosterTheme(posterPath) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            val list = rememberLazyListState()
            BoxWithConstraints {
                val density = LocalDensity.current
                val heroHeight = min(560.dp, maxHeight * .72f)
                // The bar turns solid before the big title slides under it, and names the film once that title is gone.
                val solidFrom = maxOf(heroHeight - 400.dp, 0.dp)
                val barSolid = { list.progress(solidFrom, solidFrom + 70.dp, density) }
                val barTitle = { list.progress(heroHeight - 150.dp, heroHeight - 110.dp, density) }
                LazyColumn(
                    Modifier.fillMaxSize().testTag("film_page"),
                    state = list,
                    contentPadding = PaddingValues(bottom = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    item("hero") {
                        Hero(posterPath, title, film, route.sharedKey, Modifier.height(heroHeight)) {
                            if (list.firstVisibleItemIndex == 0) list.firstVisibleItemScrollOffset.toFloat() else 0f
                        }
                    }
                    if (film != null) {
                        filmBody(film, watchState, region, links, onWatchState)
                    } else if (status is LoadStatus.Failed) item("error") {
                        Message(
                            Icons.Rounded.CloudOff, stringResource(R.string.could_not_load), stringResource(status.message),
                            stringResource(R.string.retry), onRetry,
                        )
                    } else items(3) {
                        Skeleton(Modifier.fillMaxWidth().padding(16.dp).height(96.dp).testTag("loading"))
                    }
                }
                val barColor = MaterialTheme.colorScheme.surfaceContainer
                TopAppBar(
                    modifier = Modifier.drawBehind {
                        // The shade keeps the clock and icons readable over the poster.
                        drawRect(Brush.verticalGradient(listOf(barColor.copy(alpha = .85f), barColor.copy(alpha = 0f))))
                        drawRect(barColor, alpha = barSolid())
                    },
                    title = {
                        Text(title, Modifier.graphicsLayer { alpha = barTitle() }, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    navigationIcon = { links.back?.let { BackButton(it) } },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                )
            }
        }
    }
}

@Composable
fun BackButton(onClick: () -> Unit) {
    FilledTonalIconButton(onClick) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back))
    }
}

/** The poster behind the title. [scroll] is read only while drawing, so scrolling does not recompose it. */
@Composable
private fun Hero(
    posterPath: String?, title: String, film: MovieDetail?, sharedKey: String, modifier: Modifier, scroll: () -> Float,
) {
    val context = LocalContext.current
    val reduceMotion = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    Box(modifier.fillMaxWidth().clipToBounds()) {
        PosterImage(
            posterPath,
            Modifier.fillMaxSize().graphicsLayer { if (!reduceMotion) translationY = scroll() * .35f }
                .sharedPoster(sharedKey, PosterShape),
            large = true,
        )
        val surface = MaterialTheme.colorScheme.surface
        Box(
            Modifier.fillMaxSize().background(
                // Clear at the top; solid enough at the bottom for the title.
                Brush.verticalGradient(
                    .45f to Color.Transparent,
                    .75f to surface.copy(alpha = .8f), 1f to surface,
                )
            )
        )
        Column(
            Modifier.align(Alignment.BottomCenter).widthIn(max = 720.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                .graphicsLayer {
                    // The title shrinks towards the top bar, which then takes over.
                    val progress = (scroll() / size.height.coerceAtLeast(1f)).coerceIn(0f, 1f)
                    transformOrigin = TransformOrigin(0f, 1f)
                    if (!reduceMotion) { scaleX = 1f - progress * .15f; scaleY = scaleX }
                },
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HeroTitle(title)
            if (film != null) Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                val style = MaterialTheme.typography.titleMedium
                if (film.movie.year.isNotEmpty()) Text(film.movie.year, style = style)
                if (film.runtimeMinutes > 0) Text(runtimeText(film.runtimeMinutes), style = style)
                if (film.certification.isNotEmpty()) Text(
                    film.certification,
                    Modifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(4.dp)).padding(horizontal = 6.dp),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

/** As large as the longest word allows, so no word is split. */
@Composable
private fun HeroTitle(title: String) = BoxWithConstraints {
    val longestWord = title.split(' ', '-').maxOf { it.length }.coerceAtLeast(1)
    val largest = if (title.length > 24) 44f else 68f
    // Letters of the condensed face are about half as wide as they are tall.
    val size = (maxWidth.value / (longestWord * .56f)).coerceIn(28f, largest)
    val fontSize = with(LocalDensity.current) { size.dp.toSp() }
    Text(
        title, Modifier.semantics { heading() }, style = MaterialTheme.typography.displayLarge,
        fontSize = fontSize, lineHeight = fontSize * .95f, maxLines = 4, overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun runtimeText(minutes: Int) =
    if (minutes < 60) stringResource(R.string.minutes, minutes)
    else stringResource(R.string.hours_minutes, minutes / 60, minutes % 60)

private fun LazyListScope.filmBody(
    film: MovieDetail, watchState: WatchState?, region: String, links: FilmLinks, onWatchState: (Movie, WatchState?) -> Unit,
) {
    var order = 0
    // Sections rise in one after another when the page opens.
    fun section(key: String, fullWidth: Boolean = false, content: @Composable () -> Unit) {
        val position = order++
        item(key) {
            Box(
                Modifier.enter(position).widthIn(max = 720.dp).fillMaxWidth()
                    .padding(horizontal = if (fullWidth) 0.dp else 16.dp, vertical = 12.dp)
            ) { content() }
        }
    }
    section("actions") { Actions(film, watchState, onWatchState) }
    section("overview") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (film.tagline.isNotBlank()) Text(
                film.tagline, style = MaterialTheme.typography.titleMedium, fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(film.movie.overview.ifBlank { stringResource(R.string.no_overview) }, style = MaterialTheme.typography.bodyLarge)
            Genres(film.genres, links.genre)
        }
    }
    section("score") { Score(film.movie) }
    if (film.cast.isNotEmpty()) section("cast", fullWidth = true) { People(stringResource(R.string.cast), film.cast, links.person) }
    if (film.crew.isNotEmpty()) section("crew", fullWidth = true) { People(stringResource(R.string.crew), film.crew, links.person) }
    section("providers", fullWidth = true) { Providers(film, region) }
    film.collection?.let { collection -> section("collection") { CollectionCard(collection) { links.collection(collection) } } }
    if (film.reviews.isNotEmpty()) {
        section("reviews") { SectionTitle(stringResource(R.string.reviews)) }
        film.reviews.forEach { review -> section("review-${review.id}") { ReviewCard(review) } }
    }
    if (film.recommendations.isNotEmpty()) section("more", fullWidth = true) {
        Shelf(stringResource(R.string.more_like_this)) {
            items(film.recommendations, key = { it.id }) {
                MovieCard(it, "more-${film.movie.id}", links.film, Modifier.width(124.dp))
            }
        }
    }
    section("links") {
        val context = LocalContext.current
        Row {
            TextButton({ context.openLink(film.tmdbUrl) }) { Text(stringResource(R.string.open_tmdb)) }
            film.imdbUrl?.let { url -> TextButton({ context.openLink(url) }) { Text(stringResource(R.string.open_imdb)) } }
        }
    }
}

@Composable
private fun Modifier.enter(position: Int): Modifier {
    val scope = LocalAnimatedScope.current ?: return this
    val delay = 60 + position.coerceAtMost(6) * 45
    return with(scope) {
        this@enter.animateEnterExit(
            enter = fadeIn(tween(250, delay)) + slideInVertically(tween(400, delay)) { it / 4 },
            exit = fadeOut(tween(90)),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
private fun Actions(film: MovieDetail, watchState: WatchState?, onWatchState: (Movie, WatchState?) -> Unit) {
    val context = LocalContext.current
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        film.trailerUrl?.let { url ->
            Button({ context.openLink(url) }) {
                Icon(Icons.Rounded.PlayArrow, null, Modifier.padding(end = 8.dp).size(20.dp))
                Text(stringResource(R.string.watch_trailer))
            }
        }
        ToggleButton(
            checked = watchState != null,
            onCheckedChange = { onWatchState(film.movie, if (it) WatchState.WANT else null) },
        ) {
            val saved = watchState != null
            Icon(if (saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder, null, Modifier.padding(end = 8.dp).size(20.dp))
            Text(stringResource(if (saved) R.string.saved else R.string.save), Modifier.animateContentSize())
        }
        AnimatedVisibility(watchState != null, enter = fadeIn() + expandHorizontally(), exit = fadeOut() + shrinkHorizontally()) {
            ToggleButton(
                checked = watchState == WatchState.WATCHED,
                onCheckedChange = { onWatchState(film.movie, if (it) WatchState.WATCHED else WatchState.WANT) },
            ) {
                Icon(Icons.Rounded.Check, null, Modifier.padding(end = 8.dp).size(20.dp))
                Text(stringResource(R.string.watched))
            }
        }
        FilledTonalIconButton({ context.share("${film.movie.title}\n${film.tmdbUrl}") }) {
            Icon(Icons.Rounded.Share, stringResource(R.string.share))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Genres(genres: List<Genre>, onOpen: (Genre) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        genres.forEach { genre -> SuggestionChip({ onOpen(genre) }, { Text(genre.name) }) }
    }
}

@Composable
private fun Score(movie: Movie) {
    val score = ratingText(movie.rating)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.primaryContainer)
            .semantics(mergeDescendants = true) {}.padding(20.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        val color = MaterialTheme.colorScheme.onPrimaryContainer
        var shown by rememberSaveable { mutableStateOf(false) }
        LaunchedEffect(Unit) { shown = true }
        val progress by animateFloatAsState(if (shown) movie.rating.toFloat() / 10 else 0f, tween(900, 250), label = "score")
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator({ progress }, Modifier.size(76.dp), color, 8.dp, color.copy(alpha = .2f))
            Text(score ?: "–", color = color, style = MaterialTheme.typography.titleLarge)
        }
        Column {
            Text(
                stringResource(
                    when {
                        score == null -> R.string.not_rated
                        movie.rating >= 7.8 -> R.string.score_loved
                        movie.rating >= 7.2 -> R.string.score_liked
                        movie.rating >= 5 -> R.string.score_mixed
                        else -> R.string.score_poor
                    }
                ),
                color = color, style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                pluralStringResource(R.plurals.votes, movie.voteCount, NumberFormat.getInstance().format(movie.voteCount)),
                color = color, style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun Shelf(title: String, content: LazyListScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle(title, Modifier.padding(horizontal = 16.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), content = content,
        )
    }
}

@Composable
private fun People(title: String, people: List<PersonSummary>, onOpen: (Int) -> Unit) = Shelf(title) {
    items(people, key = { it.id }) { PersonTile(it, onOpen, Modifier.width(104.dp)) }
}

@Composable
private fun Providers(film: MovieDetail, region: String) {
    val context = LocalContext.current
    val country = Locale("", region).displayCountry.ifBlank { region }
    Column {
        if (film.providers.isEmpty()) {
            SectionTitle(stringResource(R.string.where_to_watch, country), Modifier.padding(horizontal = 16.dp))
            Text(
                stringResource(R.string.no_providers), Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return
        }
        Shelf(stringResource(R.string.where_to_watch, country)) {
            items(film.providers, key = { it.id }) { provider ->
                val offers = provider.offers.map { stringResource(it.label) }.joinToString()
                Column(
                    Modifier.width(92.dp).clip(PosterShape)
                        .clickable(film.providersLink != null) { film.providersLink?.let(context::openLink) }.padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
                        provider.logoPath?.let { AsyncImage(imageUrl(it, "w154"), null, Modifier.fillMaxSize()) }
                    }
                    Text(provider.name, style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(offers, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        // TMDB requires this credit wherever provider data is shown.
        Text(
            stringResource(R.string.justwatch), Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private val Offer.label: Int
    get() = when (this) {
        Offer.STREAM -> R.string.offer_stream
        Offer.FREE -> R.string.offer_free
        Offer.ADS -> R.string.offer_ads
        Offer.RENT -> R.string.offer_rent
        Offer.BUY -> R.string.offer_buy
    }

@Composable
private fun CollectionCard(collection: CollectionSummary, onOpen: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(PosterShape).background(MaterialTheme.colorScheme.surfaceContainerHigh).clickable(onClick = onOpen),
        horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        PosterImage(collection.posterPath, Modifier.size(72.dp, 108.dp))
        Column(Modifier.padding(end = 16.dp)) {
            Text(stringResource(R.string.part_of), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(collection.name, style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun ReviewCard(review: Review) {
    val context = LocalContext.current
    var open by rememberSaveable { mutableStateOf(false) }
    var longer by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().clip(PosterShape).background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .animateContentSize().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(review.author, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            review.rating?.let { ratingText(it) }?.let { rating ->
                val description = stringResource(R.string.rated, rating)
                Text("$rating/10", Modifier.semantics { contentDescription = description }, style = MaterialTheme.typography.titleMedium)
            }
        }
        Text(
            review.content, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyMedium,
            maxLines = if (open) Int.MAX_VALUE else 5, overflow = TextOverflow.Ellipsis,
            onTextLayout = { if (!open) longer = it.hasVisualOverflow },
        )
        Row {
            if (longer) TextButton({ open = !open }) {
                Text(stringResource(if (open) R.string.review_less else R.string.review_more))
            }
            if (review.url.isNotBlank()) TextButton({ context.openLink(review.url) }) { Text(stringResource(R.string.review_open)) }
        }
    }
}

/** How far the first item has scrolled between [from] and [to], as 0 to 1. */
private fun LazyListState.progress(from: Dp, to: Dp, density: Density): Float = with(density) {
    if (firstVisibleItemIndex > 0) 1f
    else ((firstVisibleItemScrollOffset - from.toPx()) / (to - from).toPx()).coerceIn(0f, 1f)
}
