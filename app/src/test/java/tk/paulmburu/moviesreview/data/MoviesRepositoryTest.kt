package tk.paulmburu.moviesreview.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.paging.testing.asSnapshot
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.HttpUrl
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import retrofit2.HttpException
import tk.paulmburu.moviesreview.database.CachedResponse
import tk.paulmburu.moviesreview.database.MoviesDatabase
import tk.paulmburu.moviesreview.di.ApiModule
import tk.paulmburu.moviesreview.di.createTmdbApi
import tk.paulmburu.moviesreview.model.Filters
import tk.paulmburu.moviesreview.model.Movie
import tk.paulmburu.moviesreview.model.MovieList
import tk.paulmburu.moviesreview.model.Offer
import tk.paulmburu.moviesreview.model.SearchHit
import tk.paulmburu.moviesreview.model.WatchState
import java.util.concurrent.CopyOnWriteArrayList

/** The real API client, database and settings against a local server with invented films. */
@RunWith(RobolectricTestRunner::class)
class MoviesRepositoryTest {
    @get:Rule val folder = TemporaryFolder()
    private val requests = CopyOnWriteArrayList<HttpUrl>()
    private var respond: (HttpUrl) -> MockResponse = { page(1..20) }
    private val server = MockWebServer()
    private lateinit var db: MoviesDatabase
    private lateinit var settings: SettingsRepository
    private lateinit var repository: MoviesRepository

    @Before fun setUp() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                requests += request.url
                return respond(request.url)
            }
        }
        server.start()
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), MoviesDatabase::class.java)
            .build()
        settings = SettingsRepository(PreferenceDataStoreFactory.create { folder.root.resolve("s.preferences_pb") })
        val json = ApiModule.json()
        repository = MoviesRepository(createTmdbApi(server.url("/3/").toString(), "test-key", json), db.movieDao, settings, json)
    }

    @After fun tearDown() {
        db.close()
        server.close()
    }

    @Test fun listsLoadPageByPageAndStayInOrder() = runBlocking<Unit> {
        // Page two repeats film 20, as TMDB does when its ranking moves between requests.
        respond = { url -> if (url.queryParameter("page") == "1") page(1..20, total = 2) else page(20..39, total = 2, page = 2) }
        val films = repository.pagedList(MovieList.POPULAR).asSnapshot { scrollTo(38) }
        assertEquals((1..39).toList(), films.map { it.id })
        assertEquals("test-key", requests.first().queryParameter("api_key"))
    }

    @Test fun refreshDropsFilmsThatLeftTheListButKeepsOtherLists() = runBlocking {
        respond = { page(1..3) }
        repository.refreshList(MovieList.POPULAR)
        respond = { page(3..4) }
        repository.refreshList(MovieList.TOP_RATED)
        respond = { page(5..6) }
        repository.refreshList(MovieList.POPULAR)
        assertEquals(listOf(5, 6), repository.list(MovieList.POPULAR).first().map { it.id })
        assertEquals(listOf(3, 4), repository.list(MovieList.TOP_RATED).first().map { it.id })
    }

    @Test fun freshListIsNotDownloadedAgainUntilTheCountryChanges() = runBlocking {
        settings.setRegion("KE")
        repository.refreshList(MovieList.UPCOMING)
        repository.refreshList(MovieList.UPCOMING, force = false)
        assertEquals(1, requests.size)
        settings.setRegion("GB")
        repository.refreshList(MovieList.UPCOMING, force = false)
        assertEquals("GB", requests.last().queryParameter("region"))
    }

    @Test fun countryWithoutCinemaListingsGetsTheWorldwideOnes() = runBlocking {
        settings.setRegion("KE")
        respond = { url -> if (url.queryParameter("region") == "KE") page(IntRange.EMPTY) else page(1..2) }
        repository.refreshList(MovieList.NOW_PLAYING)
        assertEquals(listOf(1, 2), repository.list(MovieList.NOW_PLAYING).first().map { it.id })
    }

    @Test fun failedRefreshKeepsTheStoredList() = runBlocking {
        repository.refreshList(MovieList.POPULAR)
        respond = { MockResponse(code = 500) }
        assertThrows(HttpException::class.java) { runBlocking { repository.refreshList(MovieList.POPULAR) } }
        assertEquals(20, repository.list(MovieList.POPULAR).first().size)
    }

    @Test fun filmDetailFollowsTheCountryAndOpensOffline() = runBlocking {
        settings.setRegion("GB")
        respond = { json(DETAIL) }
        repository.refreshMovieDetail(7)
        assertEquals(1, requests.size)
        respond = { MockResponse(code = 503) }

        val film = repository.movieDetail(7).present()
        assertEquals("12A", film.certification)
        assertEquals("Director, Writer", film.crew.single().role)
        assertEquals("https://www.youtube.com/watch?v=official", film.trailerUrl)
        assertEquals(setOf(Offer.STREAM, Offer.RENT), film.providers.single().offers)
        assertEquals("", film.tagline) // null in the response
        assertEquals("A great film_name & more <3\n\nTwo", film.reviews.single().content)
        assertEquals("https://www.imdb.com/title/tt7/", film.imdbUrl)

        settings.setRegion("FR") // Not in the response: the US rating stands in, with no providers.
        assertEquals("PG-13", repository.movieDetail(7).filter { it?.certification != "12A" }.first()!!.certification)
        assertTrue(repository.movieDetail(7).present().providers.isEmpty())
    }

    @Test fun searchMixesFilmsAndPeopleAndSkipsTv() = runBlocking {
        respond = {
            json("""{"page":1,"total_pages":1,"results":[
                {"id":1,"media_type":"movie","title":"Lighthouse","release_date":"2020-01-01","vote_average":8,"genre_ids":[18]},
                {"id":2,"media_type":"tv","name":"Harbour"},
                {"id":3,"media_type":"person","name":"Ada Pike","known_for_department":"Acting"}]}""")
        }
        val all = repository.search(" light ", Filters()).asSnapshot()
        assertEquals(listOf("film:1", "person:3"), all.map { it.key })
        assertEquals("light", requests.last().queryParameter("query"))
        val filtered = repository.search("light", Filters(genreIds = setOf(18), year = "2020", minRating = 7f)).asSnapshot()
        assertEquals(1, (filtered.single() as SearchHit.Film).movie.id)
        assertTrue(repository.search("light", Filters(year = "1999")).asSnapshot().isEmpty())
    }

    @Test fun filtersWithoutTextUseDiscover() = runBlocking<Unit> {
        settings.setRegion("GB")
        repository.search("", Filters(genreIds = setOf(18, 12), maxRuntime = 90, providerId = 8)).asSnapshot()
        val url = requests.first()
        assertEquals("/3/discover/movie", url.encodedPath)
        assertEquals("12,18", url.queryParameter("with_genres"))
        assertEquals("90", url.queryParameter("with_runtime.lte"))
        assertEquals("GB", url.queryParameter("watch_region"))
        assertNull(url.queryParameter("vote_average.gte"))
    }

    @Test fun watchlistSurvivesARefreshAndKeepsItsState() = runBlocking {
        repository.save(Movie(7, "Old title"), WatchState.WATCHED)
        respond = { url -> if (url.encodedPath.endsWith("/movie/7")) json(DETAIL) else page(1..2) }
        repository.refreshAll(listOf(7))
        val saved = repository.watchlist.first().single()
        assertEquals("Lighthouse", saved.title)
        assertEquals(WatchState.WATCHED, saved.state)

        repository.remove(saved.key)
        assertTrue(repository.watchlist.first().isEmpty())
        repository.restore(saved)
        assertEquals(saved, repository.watchlist.first().single())
    }

    @Test fun backgroundRefreshSkipsDeletedFilmsAndOldResponses() = runBlocking {
        db.movieDao.upsertResponse(CachedResponse("person/1/en-US", "{}", fetchedAt = 0))
        repository.save(Movie(9, "Gone"))
        respond = { url -> if (url.encodedPath.endsWith("/movie/9")) MockResponse(code = 404) else page(1..2) }
        repository.refreshAll(listOf(9))
        assertEquals("Gone", repository.watchlist.first().single().title)
        assertNull(db.movieDao.responseFetchedAt("person/1/en-US"))
    }

    private suspend fun <T : Any> Flow<T?>.present(): T = filter { it != null }.first()!!

    private fun json(body: String) = MockResponse(body = body)

    private fun page(ids: IntRange, total: Int = 1, page: Int = 1) = json(
        ids.joinToString(",", """{"page":$page,"total_pages":$total,"results":[""", "]}") {
            """{"id":$it,"title":"Film $it","release_date":null,"vote_average":7.5}"""
        }
    )

    private companion object {
        const val DETAIL = """{"id":7,"title":"Lighthouse","tagline":null,"runtime":100,
            "credits":{"cast":[],"crew":[{"id":1,"name":"Ada Pike","job":"Writer"},{"id":1,"name":"Ada Pike","job":"Director"},{"id":2,"name":"Sam Lo","job":"Gaffer"}]},
            "videos":{"results":[{"key":"teaser","site":"YouTube","type":"Teaser","official":true},{"key":"fan","site":"YouTube","type":"Trailer"},{"key":"official","site":"YouTube","type":"Trailer","official":true}]},
            "reviews":{"results":[{"id":"r","author":"Kit","content":"A **great** <em>film_name</em> &amp; more <3\n\nTwo"}]},
            "release_dates":{"results":[{"iso_3166_1":"US","release_dates":[{"certification":""},{"certification":"PG-13"}]},{"iso_3166_1":"GB","release_dates":[{"certification":"12A"}]}]},
            "watch/providers":{"results":{"GB":{"link":"https://example.org","flatrate":[{"provider_id":8,"provider_name":"Stream"}],"rent":[{"provider_id":8,"provider_name":"Stream"}]}}},
            "external_ids":{"imdb_id":"tt7"}}"""
    }
}
