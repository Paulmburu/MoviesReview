package tk.paulmburu.moviesreview

import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.runtime.mutableStateOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import tk.paulmburu.moviesreview.domain.Movie
import tk.paulmburu.moviesreview.ui.details.DetailScreen
import tk.paulmburu.moviesreview.ui.overview.BrowseContent
import tk.paulmburu.moviesreview.ui.overview.BrowseState
import tk.paulmburu.moviesreview.ui.overview.MovieCategory
import tk.paulmburu.moviesreview.ui.theme.MoviesTheme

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

    @Test fun detailShowsMovieAndBack() {
        var backed = false
        compose.setContent { MoviesTheme { DetailScreen(movie) { backed = true } } }
        compose.onNodeWithText("A Movie").assertExists()
        compose.onNodeWithText("A description").assertExists()
        compose.onNodeWithText("Back").performClick()
        assertEquals(true, backed)
    }
}
