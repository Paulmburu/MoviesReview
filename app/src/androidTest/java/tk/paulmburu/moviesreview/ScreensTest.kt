package tk.paulmburu.moviesreview

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import tk.paulmburu.moviesreview.data.Settings
import tk.paulmburu.moviesreview.data.ThemeChoice
import tk.paulmburu.moviesreview.model.Filters
import tk.paulmburu.moviesreview.model.Movie
import tk.paulmburu.moviesreview.model.MovieDetail
import tk.paulmburu.moviesreview.model.MovieList
import tk.paulmburu.moviesreview.model.SavedMovie
import tk.paulmburu.moviesreview.model.SearchHit
import tk.paulmburu.moviesreview.model.WatchState
import tk.paulmburu.moviesreview.ui.Film
import tk.paulmburu.moviesreview.ui.browse.BrowseContent
import tk.paulmburu.moviesreview.ui.common.LoadStatus
import tk.paulmburu.moviesreview.ui.film.FilmContent
import tk.paulmburu.moviesreview.ui.film.FilmLinks
import tk.paulmburu.moviesreview.ui.search.SearchContent
import tk.paulmburu.moviesreview.ui.settings.SettingsContent
import tk.paulmburu.moviesreview.ui.theme.MoviesTheme
import tk.paulmburu.moviesreview.ui.watchlist.WatchlistContent
import java.io.IOException

class ScreensTest {
    @get:Rule val compose = createComposeRule()
    private val movie = Movie(7, "Lighthouse", "A keeper waits.", "2020-01-01", 8.3, 120)
    private val saved = SavedMovie("tmdb:7", 7, "Lighthouse", "", "2020-01-01", 8.3, null, WatchState.WANT)

    private fun show(content: @Composable () -> Unit) = compose.setContent { MoviesTheme(content = content) }

    private fun showBrowse(
        films: PagingData<Movie>, trending: List<Movie> = emptyList(), onSelect: (MovieList) -> Unit = {}, onOpen: (Movie) -> Unit = {},
    ) {
        val flow = MutableStateFlow(films)
        show {
            BrowseContent(
                flow.collectAsLazyPagingItems(), MovieList.POPULAR, trending, MovieList.TRENDING_WEEK, null,
                PaddingValues(), onSelect, {}, {}, { film, _ -> onOpen(film) }, {},
            )
        }
    }

    @Test fun browseOpensFilmsAndSwitchesLists() {
        var opened: Movie? = null
        var list = MovieList.POPULAR
        showBrowse(PagingData.from(listOf(movie)), onSelect = { list = it }, onOpen = { opened = it })
        compose.onNodeWithText("Upcoming").performScrollTo().performClick()
        assertEquals(MovieList.UPCOMING, list)
        compose.onNodeWithTag("movie_7").performClick()
        assertEquals(movie, opened)
    }

    /** The side cards of the carousel hide their titles, but a screen reader still needs them. */
    @Test fun everyTrendingCardHasAName() {
        val titles = listOf("Paper Kites", "Night Ferry", "Salt")
        showBrowse(PagingData.from(listOf(movie)), titles.mapIndexed { i, title -> movie.copy(id = i, title = title) })
        titles.take(2).forEach { compose.onNodeWithContentDescription(it).assertIsDisplayed().assertHasClickAction() }
    }

    @Test fun browseOffersRetryWhenNothingLoads() {
        val done = LoadState.NotLoading(true)
        showBrowse(PagingData.empty(LoadStates(LoadState.Error(IOException()), done, done)))
        compose.onNodeWithTag("movie_grid").performScrollToNode(hasText("Try again"))
        compose.onNodeWithText("Try again").assertIsDisplayed()
    }

    private fun showFilm(film: MovieDetail?, status: LoadStatus, onSave: (WatchState?) -> Unit = {}, onRetry: () -> Unit = {}, onBack: () -> Unit = {}) =
        show {
            FilmContent(
                Film(7, "Lighthouse", null, "key"), film, status, null, "GB", FilmLinks(onBack, { _, _ -> }, {}, {}, {}),
                onRetry, { _, state -> onSave(state) },
            )
        }

    @Test fun filmShowsItsDetailsAndSaves() {
        var state: WatchState? = null
        var back = false
        val detail = MovieDetail(
            movie, "Hold the light", 100, "12A", emptyList(), emptyList(), emptyList(), null, emptyList(), emptyList(),
            null, emptyList(), null, null,
        )
        showFilm(detail, LoadStatus.Done, onSave = { state = it }, onBack = { back = true })
        compose.onNodeWithTag("film_page").performScrollToNode(hasText("Save"))
        compose.onNodeWithText("Save").performClick()
        assertEquals(WatchState.WANT, state)
        compose.onNodeWithTag("film_page").performScrollToNode(hasText("A keeper waits."))
        compose.onNodeWithText("A keeper waits.").assertIsDisplayed()
        compose.onNodeWithContentDescription("Back").performClick()
        assertTrue(back)
    }

    @Test fun filmExplainsAFailedLoad() {
        var retried = false
        showFilm(null, LoadStatus.Failed(R.string.error_offline), onRetry = { retried = true })
        compose.onNodeWithTag("film_page").performScrollToNode(hasText("Try again"))
        compose.onNodeWithText("Try again").performClick()
        assertTrue(retried)
    }

    @Test fun searchReportsWhatIsTypedAndOpensFilters() {
        var text by mutableStateOf("")
        val none = LoadState.NotLoading(true)
        val results = MutableStateFlow(PagingData.empty<SearchHit>(LoadStates(none, none, none)))
        show {
            SearchContent(
                text, Filters(), emptyList(), emptyList(), results.collectAsLazyPagingItems(), PaddingValues(),
                { text = it }, {}, {}, { _, _ -> }, {},
            )
        }
        compose.onNodeWithTag("search_field").performTextInput("lost")
        assertEquals("lost", text)
        compose.onNodeWithText("Nothing found").assertIsDisplayed()
        compose.onNodeWithText("Filters").performClick()
        compose.onNodeWithText("Release year").assertIsDisplayed()
    }

    @Test fun watchlistRemoveCanBeUndone() {
        var films by mutableStateOf(listOf(saved))
        show {
            WatchlistContent(films, PaddingValues(), { _, _ -> }, {}, { _, _ -> }, { films = films - it }, { films = films + it })
        }
        compose.onNodeWithTag("saved_tmdb:7").assertIsDisplayed()
        compose.onNodeWithContentDescription("Remove Lighthouse", substring = true).performClick()
        compose.waitUntil { films.isEmpty() }
        compose.onNodeWithText("Undo").performClick()
        compose.waitUntil { films == listOf(saved) }
    }

    @Test fun watchlistSwipeCanBeUndone() {
        var films by mutableStateOf(listOf(saved))
        var removed = 0
        show {
            WatchlistContent(films, PaddingValues(), { _, _ -> }, {}, { _, _ -> }, { removed++; films = films - it }, { films = films + it })
        }
        compose.onNodeWithTag("saved_tmdb:7").performTouchInput { swipeLeft() }
        compose.waitUntil { films.isEmpty() }
        compose.onNodeWithText("Undo").performClick()
        compose.waitUntil { films == listOf(saved) }
        compose.waitForIdle()
        assertEquals(1, removed)
        compose.onNodeWithText("Lighthouse").assertIsDisplayed()
    }

    @Test fun settingsChangeThemeAndShowTheTmdbNotice() {
        var theme: ThemeChoice? = null
        show { SettingsContent(Settings(region = "GB"), PaddingValues(), { theme = it }, {}, {}) }
        compose.onNodeWithText("Dark").performClick()
        assertEquals(ThemeChoice.DARK, theme)
        compose.onNodeWithText("United Kingdom").assertIsDisplayed()
        compose.onNodeWithText("not endorsed, certified, or otherwise approved by TMDB", substring = true)
            .performScrollTo().assertIsDisplayed()
    }
}
