package tk.paulmburu.moviesreview.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import tk.paulmburu.moviesreview.R
import tk.paulmburu.moviesreview.model.Genre
import tk.paulmburu.moviesreview.model.Movie
import tk.paulmburu.moviesreview.model.MovieDetail
import tk.paulmburu.moviesreview.model.MovieList
import tk.paulmburu.moviesreview.model.PersonSummary
import tk.paulmburu.moviesreview.model.Review
import tk.paulmburu.moviesreview.model.SavedMovie
import tk.paulmburu.moviesreview.model.WatchState
import tk.paulmburu.moviesreview.ui.browse.BrowseContent
import tk.paulmburu.moviesreview.ui.common.LoadStatus
import tk.paulmburu.moviesreview.ui.film.FilmContent
import tk.paulmburu.moviesreview.ui.film.FilmLinks
import tk.paulmburu.moviesreview.ui.theme.MoviesTheme
import tk.paulmburu.moviesreview.ui.watchlist.WatchlistContent

/** Compares screens showing invented films with the images in src/test/screenshots. See CONTRIBUTING.md. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class ScreenshotTest {
    private val films = listOf("Lighthouse", "The Long Way to Kisumu", "Paper Kites", "Night Ferry", "Salt", "Orbit of Small Things")
        .mapIndexed { i, title -> Movie(i + 1, title, "A keeper waits for a ship that left forty years ago.", "20${10 + i}-01-01", 6.1 + i / 2.0, 120) }
    private val detail = MovieDetail(
        films[1], "Every road is a promise.", 104, "12A", listOf(Genre(18, "Drama"), Genre(12, "Adventure")),
        listOf(PersonSummary(1, "Ada Pike", "Wanjiru", null), PersonSummary(2, "Sam Lo", "The driver", null)),
        listOf(PersonSummary(3, "Kit Moss", "Director", null)), "https://example.org",
        listOf(Review("r", "Noor", "Slow, warm and worth the trip.", 8.0, "https://example.org")),
        emptyList(), null, films.drop(2), null, null,
    )

    private fun capture(name: String, dark: Boolean = false, content: @Composable () -> Unit) = captureRoboImage(
        "src/test/screenshots/$name.png",
        // Text edges differ slightly between macOS and Linux.
        RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.01f)),
    ) { MoviesTheme(dark) { Surface(content = content) } }

    private fun browse(name: String, dark: Boolean) = capture(name, dark) {
        BrowseContent(
            MutableStateFlow(PagingData.from(films)).collectAsLazyPagingItems(), MovieList.POPULAR, films.reversed(),
            MovieList.TRENDING_WEEK, null, PaddingValues(), {}, {}, {}, { _, _ -> }, {},
        )
    }

    private fun film(name: String, dark: Boolean, film: MovieDetail? = detail, status: LoadStatus = LoadStatus.Done) = capture(name, dark) {
        FilmContent(
            Film(2, "The Long Way to Kisumu", null, "key"), film, status, null, "GB",
            FilmLinks({}, { _, _ -> }, {}, {}, {}), {}, { _, _ -> },
        )
    }

    @Test fun browseLight() = browse("browse-light", false)
    @Test fun browseDark() = browse("browse-dark", true)
    @Test fun filmLight() = film("film-light", false)
    @Test fun filmDark() = film("film-dark", true)
    @Test fun filmOffline() = film("film-offline", false, null, LoadStatus.Failed(R.string.error_offline))
    @Test @Config(fontScale = 2f) fun filmLargeText() = film("film-large-text", false)

    @Test fun watchlist() = capture("watchlist") {
        val saved = films.map { SavedMovie("tmdb:${it.id}", it.id, it.title, it.overview, it.releaseDate, it.rating, null, WatchState.WANT) }
        WatchlistContent(saved, PaddingValues(), { _, _ -> }, {}, { _, _ -> }, {}, {})
    }
}
