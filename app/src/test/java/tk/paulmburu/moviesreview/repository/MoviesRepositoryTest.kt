package tk.paulmburu.moviesreview.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import android.content.Context
import android.app.Application
import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import tk.paulmburu.moviesreview.database.MoviesDatabase
import tk.paulmburu.moviesreview.network.MoviesApiService
import tk.paulmburu.moviesreview.network.NetworkMovie
import tk.paulmburu.moviesreview.network.NetworkMovieContainer
import tk.paulmburu.moviesreview.utils.Error
import tk.paulmburu.moviesreview.utils.Success
import tk.paulmburu.moviesreview.domain.Movie
import tk.paulmburu.moviesreview.interactors.GetAvailablePopularMoviesUseCase
import tk.paulmburu.moviesreview.interactors.GetAvailableUpcomingMoviesUseCase
import tk.paulmburu.moviesreview.ui.overview.OverviewViewModel
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class MoviesRepositoryTest {
    private lateinit var db: MoviesDatabase
    private val api = FakeMoviesApi()
    private lateinit var repository: MoviesRepository

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), MoviesDatabase::class.java)
            .allowMainThreadQueries().build()
        repository = MoviesRepository(api, db)
    }

    @After fun tearDown() = db.close()

    @Test fun firstLoadFetchesOnlyOnceAndCaches() = runBlocking {
        assertTrue(repository.getAvailablePopularMovies() is Success)
        assertTrue(repository.getAvailablePopularMovies() is Success)
        assertEquals(1, api.popularCalls)
        assertEquals("First", db.movieDao.getPopularMovies().single().title)
    }

    @Test fun refreshReplacesOldRows() = runBlocking {
        repository.getAvailablePopularMovies()
        api.popularTitle = "Second"
        assertTrue(repository.getAvailablePopularMovies(refresh = true) is Success)
        assertEquals(listOf("Second"), db.movieDao.getPopularMovies().map { it.title })
        assertEquals(2, api.popularCalls)
    }

    @Test fun failedRefreshKeepsCachedRows() = runBlocking {
        repository.getAvailablePopularMovies()
        api.fail = true
        assertTrue(repository.getAvailablePopularMovies(refresh = true) is Error)
        assertEquals("First", db.movieDao.getPopularMovies().single().title)
        assertTrue(repository.getAvailablePopularMovies() is Success)
    }

    @Test fun upcomingRefreshesItsOwnCache() = runBlocking {
        assertTrue(repository.getAvailableUpcomingMovies() is Success)
        api.upcomingTitle = "Next"
        assertTrue(repository.getAvailableUpcomingMovies(refresh = true) is Success)
        assertEquals(listOf("Next"), db.movieDao.getUpcomingMovies().map { it.title })
        assertEquals(2, api.upcomingCalls)
    }

    @Test fun searchAppliesGenreAndRatingToCatalogResults() = runBlocking {
        api.searchResults = NetworkMovieContainer(listOf(
            NetworkMovie("Action", "", "2026-01-01", "8.0", null, "en", 10, listOf(28)),
            NetworkMovie("Old action", "", "2025-01-01", "8.0", null, "en", 13, listOf(28)),
            NetworkMovie("Comedy", "", "2025-01-01", "9.0", null, "en", 11, listOf(35)),
            NetworkMovie("Low", "", "2026-01-01", "4.0", null, "en", 12, listOf(28))
        ))
        val result = repository.search("movie", 28, 2026, 7, 1) as Success
        assertEquals(listOf("Action"), result.data.movies.map { it.title })
    }

    @Test fun watchlistMovesAndRemovesOffline() = runBlocking {
        val movie = Movie("Saved", "", "2026-01-01", "8.0", null, "en", 42)
        repository.save(movie.copy(tmdb_id = null), "WANT")
        assertEquals("WANT", MoviesRepository(api, db).watchlist.first().single().state)
        repository.save(movie, "WATCHED")
        assertEquals("WATCHED", repository.watchlist.first().single().state)
        assertEquals("tmdb:42", repository.watchlist.first().single().movieKey)
        repository.remove(movie)
        assertTrue(repository.watchlist.first().isEmpty())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun successfulRetryClearsPreviousError() = runBlocking {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        try {
            api.fail = true
            val viewModel = OverviewViewModel(
                GetAvailablePopularMoviesUseCase(repository),
                GetAvailableUpcomingMoviesUseCase(repository),
                SavedStateHandle()
            )
            withTimeout(5_000) { viewModel.state.first { !it.loading && it.error != null } }
            api.fail = false
            viewModel.retry()
            val recovered = withTimeout(5_000) { viewModel.state.first { !it.loading && it.movies.isNotEmpty() } }
            assertEquals(null, recovered.error)
            assertEquals(false, recovered.refreshing)
        } finally {
            Dispatchers.resetMain()
        }
    }

    private class FakeMoviesApi : MoviesApiService {
        var popularCalls = 0
        var popularTitle = "First"
        var upcomingTitle = "Upcoming"
        var upcomingCalls = 0
        var fail = false
        var searchResults = container("Search result")

        override suspend fun getPopularMovies(): NetworkMovieContainer {
            popularCalls++
            if (fail) throw IOException("Offline")
            return container(popularTitle)
        }

        override suspend fun getUpcomingMovies(): NetworkMovieContainer {
            upcomingCalls++
            return container(upcomingTitle)
        }

        override suspend fun searchMovies(query: String, year: Int?, page: Int, apiKey: String) = searchResults

        override suspend fun discoverMovies(genre: Int?, year: Int?, rating: Int?, minVotes: Int?, page: Int, apiKey: String) = container(popularTitle)

        override suspend fun getMovie(id: Int, apiKey: String) = container(popularTitle).results.single()

        override suspend fun getGenres(apiKey: String) = tk.paulmburu.moviesreview.network.GenreResponse(emptyList())

        private fun container(title: String) = NetworkMovieContainer(
            listOf(NetworkMovie(title, "Overview", "2026-12-06", "8.0", null, "en"))
        )
    }
}
