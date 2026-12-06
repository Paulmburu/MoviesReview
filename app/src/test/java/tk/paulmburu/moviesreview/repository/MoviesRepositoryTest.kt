package tk.paulmburu.moviesreview.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import android.content.Context
import android.app.Application
import kotlinx.coroutines.runBlocking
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

    private class FakeMoviesApi : MoviesApiService {
        var popularCalls = 0
        var popularTitle = "First"
        var upcomingTitle = "Upcoming"
        var upcomingCalls = 0
        var fail = false

        override suspend fun getPopularMovies(): NetworkMovieContainer {
            popularCalls++
            if (fail) throw IOException("Offline")
            return container(popularTitle)
        }

        override suspend fun getUpcomingMovies(): NetworkMovieContainer {
            upcomingCalls++
            return container(upcomingTitle)
        }

        private fun container(title: String) = NetworkMovieContainer(
            listOf(NetworkMovie(title, "Overview", "2026-12-06", "8.0", null, "en"))
        )
    }
}
