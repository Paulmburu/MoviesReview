package tk.paulmburu.moviesreview.ui.search

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import kotlinx.coroutines.launch
import tk.paulmburu.moviesreview.R
import tk.paulmburu.moviesreview.data.key
import tk.paulmburu.moviesreview.model.Filters
import tk.paulmburu.moviesreview.model.Genre
import tk.paulmburu.moviesreview.model.Movie
import tk.paulmburu.moviesreview.model.SearchHit
import tk.paulmburu.moviesreview.model.SortOrder
import tk.paulmburu.moviesreview.model.WatchProvider
import tk.paulmburu.moviesreview.ui.browse.AppendState
import tk.paulmburu.moviesreview.ui.browse.posterColumns
import tk.paulmburu.moviesreview.ui.browse.wide
import tk.paulmburu.moviesreview.ui.common.Message
import tk.paulmburu.moviesreview.ui.common.MovieCard
import tk.paulmburu.moviesreview.ui.common.PersonTile
import tk.paulmburu.moviesreview.ui.common.Skeleton
import tk.paulmburu.moviesreview.ui.common.errorMessage
import tk.paulmburu.moviesreview.ui.common.ratingText
import java.util.Locale

@Composable
fun SearchScreen(
    contentPadding: PaddingValues,
    onOpenFilm: (Movie, String) -> Unit,
    onOpenPerson: (Int) -> Unit,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val genres by viewModel.genres.collectAsStateWithLifecycle()
    val providers by viewModel.providers.collectAsStateWithLifecycle()
    SearchContent(
        viewModel.query, filters, genres, providers, viewModel.results.collectAsLazyPagingItems(), contentPadding,
        onQuery = viewModel::search, onFilters = viewModel::setFilters, onOpenFilters = viewModel::loadOptions,
        onOpenFilm = onOpenFilm, onOpenPerson = onOpenPerson,
    )
}

@Composable
fun SearchContent(
    query: String,
    filters: Filters,
    genres: List<Genre>,
    providers: List<WatchProvider>,
    results: LazyPagingItems<SearchHit>,
    contentPadding: PaddingValues,
    onQuery: (String) -> Unit,
    onFilters: (Filters) -> Unit,
    onOpenFilters: () -> Unit,
    onOpenFilm: (Movie, String) -> Unit,
    onOpenPerson: (Int) -> Unit,
) {
    var sheetOpen by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(top = contentPadding.calculateTopPadding() + 8.dp)) {
        SearchField(query, onQuery)
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = filters.activeCount > 0,
                onClick = { onOpenFilters(); sheetOpen = true },
                label = {
                    Text(
                        if (filters.activeCount == 0) stringResource(R.string.filters)
                        else stringResource(R.string.filters_count, filters.activeCount)
                    )
                },
                leadingIcon = { Icon(Icons.Rounded.Tune, null) },
            )
            // Active genres can be dropped without opening the sheet.
            genres.filter { it.id in filters.genreIds }.forEach { genre ->
                FilterChip(
                    true, { onFilters(filters.copy(genreIds = filters.genreIds - genre.id)) }, { Text(genre.name) },
                    trailingIcon = { Icon(Icons.Rounded.Close, stringResource(R.string.clear)) },
                )
            }
        }
        LazyVerticalGrid(
            posterColumns(), Modifier.fillMaxSize().testTag("search_results"),
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, contentPadding.calculateBottomPadding() + 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (val refresh = results.loadState.refresh) {
                is LoadState.Loading -> items(12) { Skeleton(Modifier.fillMaxWidth().aspectRatio(2 / 3f).testTag("loading")) }
                is LoadState.Error -> wide("error") {
                    Message(
                        Icons.Rounded.CloudOff, stringResource(R.string.could_not_load), stringResource(errorMessage(refresh.error)),
                        stringResource(R.string.retry), results::retry,
                    )
                }
                is LoadState.NotLoading -> {
                    if (results.itemCount == 0 && results.loadState.append.endOfPaginationReached) wide("empty") {
                        Message(
                            Icons.Rounded.SearchOff, stringResource(R.string.nothing_found), stringResource(R.string.nothing_found_body),
                            stringResource(R.string.clear_search), { onQuery(""); onFilters(Filters()) },
                        )
                    }
                    items(results.itemCount, results.itemKey { it.key }) { index ->
                        when (val hit = results[index]) {
                            is SearchHit.Film -> MovieCard(hit.movie, "search", onOpenFilm, Modifier.animateItem())
                            is SearchHit.Person -> PersonTile(hit.person, onOpenPerson, Modifier.animateItem())
                            null -> Unit
                        }
                    }
                    wide("append") { AppendState(results) }
                }
            }
        }
    }
    if (sheetOpen) FilterSheet(filters, genres, providers, query.isNotBlank(), onFilters) { sheetOpen = false }
}

@Composable
private fun SearchField(query: String, onQuery: (String) -> Unit) {
    val focus = LocalFocusManager.current
    TextField(
        query, onQuery,
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("search_field"),
        placeholder = { Text(stringResource(R.string.search_field)) },
        leadingIcon = { Icon(Icons.Rounded.Search, null) },
        trailingIcon = {
            if (query.isNotEmpty()) IconButton({ onQuery("") }) { Icon(Icons.Rounded.Close, stringResource(R.string.clear)) }
        },
        singleLine = true,
        shape = CircleShape,
        colors = TextFieldDefaults.colors(
            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
    )
}

// ponytail: a fixed choice of the languages with most films on TMDB; its full list has about 190.
private val languages = listOf("en", "es", "fr", "de", "it", "pt", "ja", "ko", "zh", "hi", "ta", "te", "ar", "tr", "ru", "sv", "da", "sw")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterSheet(
    applied: Filters, genres: List<Genre>, providers: List<WatchProvider>, hasText: Boolean,
    onApply: (Filters) -> Unit, onClose: () -> Unit,
) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var draft by remember { mutableStateOf(applied) }
    val yearValid = draft.year.isEmpty() || draft.year.matches(Regex("(18|19|20)\\d\\d"))
    ModalBottomSheet(onClose, sheetState = sheet) {
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (hasText) Text(stringResource(R.string.filter_text_note), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Choices(
                stringResource(R.string.genre), genres.map { it.id to it.name }, { it in draft.genreIds },
            ) { id -> draft = draft.copy(genreIds = if (id in draft.genreIds) draft.genreIds - id else draft.genreIds + id) }

            OutlinedTextField(
                draft.year, { text -> draft = draft.copy(year = text.filter(Char::isDigit).take(4)) }, Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.year)) },
                isError = !yearValid,
                supportingText = { if (!yearValid) Text(stringResource(R.string.year_error)) },
                singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )

            val lowest = stringResource(
                R.string.lowest_rating, ratingText(draft.minRating.toDouble()) ?: stringResource(R.string.any),
            )
            Text(lowest, style = MaterialTheme.typography.titleMedium)
            Slider(
                draft.minRating, { draft = draft.copy(minRating = it) },
                Modifier.semantics { contentDescription = lowest }, valueRange = 0f..9f, steps = 17,
            )

            if (!hasText) {
                Choices(
                    stringResource(R.string.sort_by),
                    listOf(
                        SortOrder.POPULARITY to stringResource(R.string.sort_popular),
                        SortOrder.RATING to stringResource(R.string.sort_rating),
                        SortOrder.NEWEST to stringResource(R.string.sort_newest),
                    ),
                    { it == draft.sort },
                ) { draft = draft.copy(sort = it) }
                Choices(
                    stringResource(R.string.length), listOf(90, 120, 150).map { it to stringResource(R.string.up_to_minutes, it) },
                    { it == draft.maxRuntime },
                ) { draft = draft.copy(maxRuntime = it.takeIf { it != draft.maxRuntime }) }
                Choices(
                    stringResource(R.string.language), languages.map { it to Locale(it).displayLanguage },
                    { it == draft.originalLanguage },
                ) { draft = draft.copy(originalLanguage = it.takeIf { it != draft.originalLanguage }) }
                Choices(
                    stringResource(R.string.service), providers.take(20).map { it.id to it.name }, { it == draft.providerId },
                ) { draft = draft.copy(providerId = it.takeIf { it != draft.providerId }) }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp).navigationBarsPadding(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton({ draft = Filters() }) { Text(stringResource(R.string.reset)) }
            Button(
                {
                    onApply(draft)
                    scope.launch { sheet.hide() }.invokeOnCompletion { onClose() }
                },
                Modifier.weight(1f), enabled = yearValid,
            ) { Text(stringResource(R.string.show_films)) }
        }
    }
}

/** A titled group of chips; hidden while there is nothing to choose from. */
@Composable
private fun <T> Choices(title: String, options: List<Pair<T, String>>, selected: (T) -> Boolean, onSelect: (T) -> Unit) {
    if (options.isEmpty()) return
    Column {
        Text(title, style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { (option, label) -> FilterChip(selected(option), { onSelect(option) }, { Text(label) }) }
        }
    }
}
