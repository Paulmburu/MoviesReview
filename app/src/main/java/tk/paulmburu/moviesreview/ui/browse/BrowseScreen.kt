package tk.paulmburu.moviesreview.ui.browse

import android.text.format.DateUtils
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import tk.paulmburu.moviesreview.R
import tk.paulmburu.moviesreview.model.Movie
import tk.paulmburu.moviesreview.model.MovieList
import tk.paulmburu.moviesreview.ui.common.ChoiceButtons
import tk.paulmburu.moviesreview.ui.common.Message
import tk.paulmburu.moviesreview.ui.common.MovieCard
import tk.paulmburu.moviesreview.ui.common.PosterImage
import tk.paulmburu.moviesreview.ui.common.PosterShape
import tk.paulmburu.moviesreview.ui.common.SectionTitle
import tk.paulmburu.moviesreview.ui.common.Skeleton
import tk.paulmburu.moviesreview.ui.common.errorMessage
import tk.paulmburu.moviesreview.ui.common.sharedPoster

@Composable
fun BrowseScreen(
    contentPadding: PaddingValues,
    onOpen: (Movie, String) -> Unit,
    onSearch: () -> Unit,
    viewModel: BrowseViewModel = hiltViewModel(),
) {
    val selected by viewModel.selected.collectAsStateWithLifecycle()
    val trendingList by viewModel.trendingList.collectAsStateWithLifecycle()
    val trending by viewModel.trending.collectAsStateWithLifecycle()
    val savedAt by viewModel.savedAt.collectAsStateWithLifecycle()
    BrowseContent(
        films = viewModel.films.collectAsLazyPagingItems(),
        selected = selected,
        trending = trending,
        trendingList = trendingList,
        savedAt = savedAt,
        contentPadding = contentPadding,
        onSelect = viewModel::select,
        onSelectTrending = viewModel::selectTrending,
        onRefreshTrending = viewModel::refreshTrending,
        onOpen = onOpen,
        onSearch = onSearch,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BrowseContent(
    films: LazyPagingItems<Movie>,
    selected: MovieList,
    trending: List<Movie>,
    trendingList: MovieList,
    savedAt: Long?,
    contentPadding: PaddingValues,
    onSelect: (MovieList) -> Unit,
    onSelectTrending: (MovieList) -> Unit,
    onRefreshTrending: () -> Unit,
    onOpen: (Movie, String) -> Unit,
    onSearch: () -> Unit,
) {
    val refresh = films.loadState.refresh
    val error = (films.loadState.mediator?.refresh ?: refresh) as? LoadState.Error
    val refreshing = (films.loadState.mediator?.refresh ?: refresh) is LoadState.Loading
    val reload = { films.refresh(); onRefreshTrending() }
    val pullState = rememberPullToRefreshState()
    val pulled by remember { derivedStateOf { pullState.distanceFraction > 0f } }

    PullToRefreshBox(
        // The first load shows skeletons instead.
        isRefreshing = refreshing && films.itemCount > 0,
        onRefresh = reload,
        state = pullState,
        indicator = {
            // At rest it is invisible, but the top padding keeps it on screen, where a screen reader would still find it.
            if (pulled || refreshing && films.itemCount > 0) PullToRefreshDefaults.LoadingIndicator(
                pullState, refreshing && films.itemCount > 0,
                Modifier.align(Alignment.TopCenter).padding(top = contentPadding.calculateTopPadding()),
            )
        },
    ) {
        LazyVerticalGrid(
            columns = posterColumns(),
            modifier = Modifier.fillMaxSize().testTag("movie_grid"),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = contentPadding.calculateTopPadding() + 8.dp, bottom = contentPadding.calculateBottomPadding() + 16.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            wide("search") { SearchPill(onSearch) }
            wide("offline") {
                AnimatedVisibility(error != null && films.itemCount > 0) {
                    OfflineBanner(stringResource(errorMessage(error?.error ?: return@AnimatedVisibility)), savedAt, reload)
                }
            }
            if (trending.isNotEmpty()) wide("trending") {
                Trending(trending, trendingList, onSelectTrending, onOpen)
            }
            wide("films") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionTitle(stringResource(R.string.films))
                    ChoiceButtons(
                        listOf(
                            MovieList.POPULAR to stringResource(R.string.popular),
                            MovieList.NOW_PLAYING to stringResource(R.string.in_cinemas),
                            MovieList.TOP_RATED to stringResource(R.string.top_rated),
                            MovieList.UPCOMING to stringResource(R.string.upcoming),
                        ),
                        selected, onSelect,
                    )
                }
            }
            when {
                films.itemCount > 0 -> {
                    items(films.itemCount, key = films.itemKey { it.id }, contentType = { "film" }) { index ->
                        films[index]?.let { MovieCard(it, "browse", onOpen, Modifier.animateItem()) }
                    }
                    wide("append") { AppendState(films) }
                }
                error != null -> wide("error") {
                    Message(
                        Icons.Rounded.CloudOff, stringResource(R.string.could_not_load),
                        stringResource(errorMessage(error.error)), stringResource(R.string.retry), reload,
                    )
                }
                else -> items(12, contentType = { "skeleton" }) {
                    Skeleton(Modifier.fillMaxWidth().aspectRatio(2 / 3f).testTag("loading"))
                }
            }
        }
    }
}

/** Three columns on a phone; fewer when large text needs the room. */
@Composable
fun posterColumns(): GridCells = if (LocalDensity.current.fontScale >= 1.3f) GridCells.Adaptive(150.dp) else GridCells.Adaptive(100.dp)

fun LazyGridScope.wide(key: String, content: @Composable () -> Unit) =
    item(key, span = { GridItemSpan(maxLineSpan) }, contentType = key) { content() }

@Composable
private fun SearchPill(onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(56.dp).clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick).padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            stringResource(R.string.search_hint), color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun OfflineBanner(message: String, savedAt: Long?, onRetry: () -> Unit) {
    val context = LocalContext.current
    Row(
        Modifier.fillMaxWidth().clip(PosterShape).background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val color = MaterialTheme.colorScheme.onSecondaryContainer
        Icon(Icons.Rounded.CloudOff, null, tint = color)
        val time = savedAt?.takeIf { it > 0 }?.let {
            DateUtils.getRelativeTimeSpanString(it, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString()
        }
        Text(
            if (time == null) message else stringResource(R.string.saved_copy, message, time),
            Modifier.weight(1f), color = color, style = MaterialTheme.typography.bodyMedium,
        )
        TextButton(onRetry) { Text(stringResource(R.string.retry)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Trending(
    movies: List<Movie>, list: MovieList, onSelect: (MovieList) -> Unit, onOpen: (Movie, String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle(stringResource(R.string.trending))
        ChoiceButtons(
            listOf(
                MovieList.TRENDING_WEEK to stringResource(R.string.trending_week),
                MovieList.TRENDING_DAY to stringResource(R.string.trending_today),
            ),
            list, onSelect,
        )
        val shape = RoundedCornerShape(28.dp)
        HorizontalMultiBrowseCarousel(
            state = rememberCarouselState { movies.size },
            preferredItemWidth = 224.dp,
            itemSpacing = 8.dp,
            modifier = Modifier.fillMaxWidth().height(336.dp),
        ) { index ->
            val movie = movies.getOrNull(index) ?: return@HorizontalMultiBrowseCarousel
            val key = "trending-${movie.id}"
            Box(
                // Names the card itself, because a side card hides its title.
                Modifier.maskClip(shape).clickable { onOpen(movie, key) }.semantics { contentDescription = movie.title },
            ) {
                PosterImage(movie.posterPath, Modifier.fillMaxSize().sharedPoster(key, shape))
                Text(
                    movie.title,
                    Modifier.align(Alignment.BottomStart).fillMaxWidth().clearAndSetSemantics {}
                        // The title fades as its card shrinks to the side.
                        .graphicsLayer {
                            val range = carouselItemDrawInfo.maxSize - carouselItemDrawInfo.minSize
                            alpha = if (range <= 0f) 1f else
                                ((carouselItemDrawInfo.size - carouselItemDrawInfo.minSize) / range * 2 - 1).coerceIn(0f, 1f)
                        }
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .8f))))
                        .padding(start = 16.dp, end = 16.dp, top = 48.dp, bottom = 16.dp),
                    color = Color.White, style = MaterialTheme.typography.titleLarge,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** What follows the last film: a spinner, or why the next page did not load. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppendState(items: LazyPagingItems<*>) {
    Box(Modifier.fillMaxWidth().height(72.dp), contentAlignment = Alignment.Center) {
        when (val state = items.loadState.append) {
            is LoadState.Loading -> LoadingIndicator()
            is LoadState.Error -> Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(errorMessage(state.error)), color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(items::retry) { Text(stringResource(R.string.retry)) }
            }
            is LoadState.NotLoading -> Unit
        }
    }
}
