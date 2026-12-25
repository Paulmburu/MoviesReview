package tk.paulmburu.moviesreview.repository

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.Dispatcher
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog
import tk.paulmburu.moviesreview.database.MoviesDatabase
import tk.paulmburu.moviesreview.di.MoviesApiModule
import tk.paulmburu.moviesreview.domain.Movie
import tk.paulmburu.moviesreview.ui.search.SearchViewModel
import tk.paulmburu.moviesreview.utils.Error
import tk.paulmburu.moviesreview.utils.Success
import java.io.IOException
import java.util.concurrent.AbstractExecutorService
import java.util.concurrent.TimeUnit

/** Runs the real Retrofit service against canned TMDB responses, so query names and parsing are covered. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class TmdbResponsesTest {
    private val requests = mutableListOf<HttpUrl>()
    private var respond: (HttpUrl) -> String = { page() }
    private lateinit var db: MoviesDatabase
    private lateinit var repository: MoviesRepository

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), MoviesDatabase::class.java)
            .allowMainThreadQueries().build()
        val client = OkHttpClient.Builder().dispatcher(Dispatcher(InlineExecutor())).addInterceptor { chain ->
            val url = chain.request().url
            val body = if (url.encodedPath.endsWith("genre/movie/list")) """{"genres":[]}""" else {
                requests += url
                respond(url)
            }
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                .code(if (body == NOT_FOUND) 404 else 200).message("")
                .body(body.toResponseBody()).build()
        }.build()
        val module = MoviesApiModule()
        repository = MoviesRepository(
            module.provideMoviesApi(module.provideRetrofitInstance(client, module.provideMoshi(), module.provideBaseUrl())), db
        )
    }

    @After fun tearDown() = db.close()

    @Test fun incompleteFilmDoesNotFailThePage() = runBlocking {
        respond = { """{"results":[{"id":1,"title":"Undated"},{"id":2,"title":"Null","overview":null,"release_date":null},${film(3)}]}""" }
        val result = repository.search("film", null, null, null, 1)
        assertTrue(result is Success)
        val movies = (result as Success).data.movies
        assertEquals(listOf(1, 2, 3), movies.map { it.tmdb_id })
        assertEquals("", movies[0].release_date)
        assertEquals("", movies[1].overview)
    }

    @Test fun ratingFilterRequiresEnoughVotes() = runBlocking {
        repository.search("", null, null, 8, 1)
        assertEquals("8", requests.last().queryParameter("vote_average.gte"))
        assertNotNull(requests.last().queryParameter("vote_count.gte"))
        repository.search("", null, null, null, 1)
        assertNull(requests.last().queryParameter("vote_count.gte"))
    }

    @Test fun titleSearchFiltersByPrimaryReleaseYear() = runBlocking {
        repository.search("film", null, 2026, null, 1)
        assertEquals("2026", requests.last().queryParameter("primary_release_year"))
        assertNull(requests.last().queryParameter("year"))
    }

    @Test fun repeatedFilmsAreShownOnce() = searchTest {
        respond = { if (it.queryParameter("page") == "1") page(film(1), film(2)) else page(film(2), film(3)) }
        val viewModel = SearchViewModel(repository)
        advanceUntilIdle()
        viewModel.loadMore()
        advanceUntilIdle()
        assertEquals(listOf(1, 2, 3), viewModel.state.value.movies.map { it.tmdb_id })
    }

    @Test fun retryLoadsTheFailedPageAndKeepsResults() = searchTest {
        var offline = false
        respond = {
            if (offline) throw IOException("Offline")
            page(film(it.queryParameter("page")!!.toInt()))
        }
        val viewModel = SearchViewModel(repository)
        advanceUntilIdle()
        offline = true
        viewModel.loadMore()
        // Retrofit resumes failures on a real background thread, so wait for the state itself.
        assertEquals("Offline", viewModel.state.first { it.error != null }.error)
        offline = false
        viewModel.retry()
        advanceUntilIdle()
        assertEquals(listOf("1", "2", "2"), requests.map { it.queryParameter("page") })
        assertEquals(listOf(1, 2), viewModel.state.value.movies.map { it.tmdb_id })
        assertNull(viewModel.state.value.error)
    }

    @Test fun failuresAreNotLoggedWithoutADebugTree() = runBlocking {
        ShadowLog.clear()
        respond = { throw IOException("Offline") }
        assertTrue(repository.search("film", null, null, null, 1) is Error)
        assertTrue(ShadowLog.getLogsForTag("MoviesReviewProbe").isEmpty())
    }

    @Test fun watchlistRefreshRenewsSavedFilms() = runBlocking {
        val old = Movie("Old title", "", "", "0", null, "en", 1)
        repository.save(old.copy(title = "A gone", tmdb_id = 9), "WANT")
        repository.save(old, "WATCHED")
        repository.save(old.copy(title = "Legacy", tmdb_id = null), "WANT")
        respond = { if (it.encodedPath.endsWith("movie/9")) NOT_FOUND else film(1) }
        assertTrue(repository.refreshWatchlist() is Success)
        assertEquals(
            listOf("A gone" to "WANT", "Film 1" to "WATCHED", "Legacy" to "WANT"),
            repository.watchlist.first().map { it.title to it.state }
        )
        respond = { throw IOException("Offline") }
        assertTrue(repository.refreshWatchlist() is Error)
        assertEquals(3, repository.watchlist.first().size)
    }

    private fun searchTest(block: suspend kotlinx.coroutines.test.TestScope.() -> Unit) {
        Dispatchers.setMain(StandardTestDispatcher())
        try { runTest { block() } } finally { Dispatchers.resetMain() }
    }

    private fun page(vararg films: String) = """{"results":[${films.joinToString(",")}],"total_pages":5}"""

    private fun film(id: Int) =
        """{"id":$id,"title":"Film $id","overview":"Story","release_date":"2026-01-01","vote_average":8.0,"poster_path":null,"original_language":"en"}"""

    private companion object { const val NOT_FOUND = "{}" }

    private class InlineExecutor : AbstractExecutorService() {
        override fun execute(command: Runnable) = command.run()
        override fun shutdown() = Unit
        override fun shutdownNow() = emptyList<Runnable>()
        override fun isShutdown() = false
        override fun isTerminated() = false
        override fun awaitTermination(timeout: Long, unit: TimeUnit) = true
    }
}
