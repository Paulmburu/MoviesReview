package tk.paulmburu.moviesreview

import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.ui.unit.dp
import android.content.res.Configuration
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import tk.paulmburu.moviesreview.domain.Movie
import tk.paulmburu.moviesreview.ui.about.AboutScreen
import tk.paulmburu.moviesreview.ui.details.DetailScreen
import tk.paulmburu.moviesreview.ui.overview.BrowseContent
import tk.paulmburu.moviesreview.ui.overview.BrowseState
import tk.paulmburu.moviesreview.ui.overview.MovieCategory
import tk.paulmburu.moviesreview.ui.theme.MoviesTheme
import tk.paulmburu.moviesreview.ui.watchlist.WatchStatus
import tk.paulmburu.moviesreview.ui.watchlist.WatchlistScreen
import tk.paulmburu.moviesreview.database.asWatchlistMovie

class ComposeScreensTest {
    @get:Rule val compose = createComposeRule()
    private val movie = Movie("A Movie", "A description", "2026-12-06", "8.0", null, "en")

    @Test fun browseSwitchesAndOpensMovie() {
        var selected = MovieCategory.POPULAR
        var opened = false
        compose.setContent {
            MoviesTheme {
                BrowseContent(
                    BrowseState(category = selected, movies = listOf(movie), loading = false),
                    { selected = it }, {}, {}, { opened = true }
                )
            }
        }
        compose.onNodeWithText("Upcoming").performClick()
        assertEquals(MovieCategory.UPCOMING, selected)
        compose.onNodeWithTag("movie_A Movie").performClick()
        assertEquals(true, opened)
        compose.onNodeWithText("A Movie").assertExists()
    }

    @Test fun browseRetriesAfterError() {
        var retries = 0
        compose.setContent {
            MoviesTheme {
                BrowseContent(BrowseState(loading = false, error = "Offline"), {}, {}, { retries++ }, {})
            }
        }
        compose.onNodeWithText("Retry").performClick()
        assertEquals(1, retries)
    }

    @Test fun browseKeepsScrollPositionWhenSwitchingCategories() {
        val selected = mutableStateOf(MovieCategory.POPULAR)
        val movies = (0 until 40).map { movie.copy(title = "Movie $it") }
        compose.setContent {
            MoviesTheme {
                BrowseContent(
                    BrowseState(category = selected.value, movies = movies, loading = false),
                    { selected.value = it }, {}, {}, {}
                )
            }
        }
        compose.onNodeWithTag("movie_grid").performScrollToIndex(30)
        compose.onNodeWithTag("movie_Movie 30").assertIsDisplayed()
        compose.onNodeWithText("Upcoming").performClick()
        compose.onNodeWithText("Popular").performClick()
        compose.onNodeWithTag("movie_Movie 30").assertIsDisplayed()
    }

    @Test fun browseRestoresPortraitScrollAfterOrientationChange() {
        val orientation = mutableStateOf(Configuration.ORIENTATION_PORTRAIT)
        val movies = (0 until 40).map { movie.copy(title = "Movie $it") }
        compose.setContent {
            val config = Configuration().apply { this.orientation = orientation.value }
            CompositionLocalProvider(LocalConfiguration provides config) {
                MoviesTheme {
                    BrowseContent(
                        BrowseState(movies = movies, loading = false), {}, {}, {}, {},
                        modifier = Modifier.requiredWidth(if (orientation.value == Configuration.ORIENTATION_PORTRAIT) 270.dp else 800.dp)
                    )
                }
            }
        }
        compose.onNodeWithTag("movie_grid").performScrollToIndex(30)
        compose.onNodeWithTag("movie_Movie 30").assertIsDisplayed()
        orientation.value = Configuration.ORIENTATION_LANDSCAPE
        compose.waitForIdle()
        orientation.value = Configuration.ORIENTATION_PORTRAIT
        compose.onNodeWithTag("movie_Movie 30").assertIsDisplayed()
    }

    @Test fun detailShowsMovieAndBack() {
        var backed = false
        compose.setContent { MoviesTheme { DetailScreen(movie, onBack = { backed = true }) } }
        compose.onNodeWithText("A Movie").assertExists()
        compose.onNodeWithText("A description").assertExists()
        compose.onNodeWithContentDescription("Back").performClick()
        assertEquals(true, backed)
    }

    @Test fun browseIconActionsOpenDiscoveryAndWatchlist() {
        var searched = false
        var openedWatchlist = false
        var refreshed = false
        var openedAbout = false
        compose.setContent {
            MoviesTheme {
                BrowseContent(BrowseState(loading = false), {}, { refreshed = true }, {}, {},
                    onSearch = { searched = true }, onWatchlist = { openedWatchlist = true }, onAbout = { openedAbout = true })
            }
        }
        compose.onNodeWithContentDescription("Search movies").performClick()
        compose.onNodeWithContentDescription("My watchlist").performClick()
        compose.onNodeWithContentDescription("Refresh movies").performClick()
        compose.onNodeWithContentDescription("About").performClick()
        assertEquals(true, searched)
        assertEquals(true, openedWatchlist)
        assertEquals(true, refreshed)
        assertEquals(true, openedAbout)
    }

    @Test fun detailCanSave() {
        var saved: WatchStatus? = null
        compose.setContent {
            MoviesTheme {
                DetailScreen(movie, onBack = {}, onSave = { saved = it })
            }
        }
        compose.onNodeWithText("Want to watch").performClick()
        assertEquals(WatchStatus.WANT, saved)
    }

    @Test fun watchlistShowsOfflineEntry() {
        compose.setContent {
            MoviesTheme {
                WatchlistScreen(listOf(movie.asWatchlistMovie("WANT")), {}, {}, {})
            }
        }
        compose.onNodeWithText("A Movie").assertIsDisplayed()
    }

    @Test fun aboutShowsTmdbNotice() {
        compose.setContent { MoviesTheme { AboutScreen(onBack = {}) } }
        compose.onNodeWithContentDescription("TMDB").assertIsDisplayed()
        compose.onNodeWithText("not endorsed, certified, or otherwise approved by TMDB", substring = true).assertIsDisplayed()
    }
}
