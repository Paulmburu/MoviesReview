package tk.paulmburu.moviesreview.ui

import android.content.Context
import androidx.compose.runtime.snapshots.Snapshot
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import tk.paulmburu.moviesreview.data.MoviesRepository
import tk.paulmburu.moviesreview.data.SettingsRepository
import tk.paulmburu.moviesreview.database.MoviesDatabase
import tk.paulmburu.moviesreview.di.ApiModule
import tk.paulmburu.moviesreview.di.createTmdbApi
import tk.paulmburu.moviesreview.model.Filters
import tk.paulmburu.moviesreview.ui.search.SearchViewModel

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class SearchViewModelTest {
    @get:Rule val folder = TemporaryFolder()
    private val main = StandardTestDispatcher()
    private lateinit var db: MoviesDatabase
    private lateinit var repository: MoviesRepository

    @Before fun setUp() {
        Dispatchers.setMain(main)
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), MoviesDatabase::class.java).build()
        val json = ApiModule.json()
        // Nothing loads here, so the address is never contacted.
        repository = MoviesRepository(
            createTmdbApi("http://localhost:1/", "", json), db.movieDao,
            SettingsRepository(PreferenceDataStoreFactory.create { folder.root.resolve("s.preferences_pb") }), json,
        )
    }

    @After fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    private fun SearchViewModel.type(text: String) {
        search(text)
        Snapshot.sendApplyNotifications()
    }

    @Test fun searchesOnceTypingPauses() = runTest(main) {
        val viewModel = SearchViewModel(SavedStateHandle(mapOf("query" to "")), repository)
        var searches = 0
        backgroundScope.launch { viewModel.results.collect { searches++ } }
        runCurrent()
        assertEquals("The empty search shows at once", 1, searches)

        for (text in listOf("l", "lo", "lost")) {
            viewModel.type(text)
            advanceTimeBy(300)
        }
        assertEquals(1, searches)
        advanceTimeBy(100)
        assertEquals(2, searches)

        viewModel.type("lost ") // The same search once trimmed.
        advanceTimeBy(1_000)
        assertEquals(2, searches)
    }

    @Test fun textAndFiltersSurviveProcessDeath() = runTest(main) {
        val state = SavedStateHandle(mapOf("query" to "", "genreId" to 18))
        val first = SearchViewModel(state, repository)
        assertEquals(setOf(18), first.filters.value.genreIds)
        first.search("lost")
        first.setFilters(Filters(year = "1994"))

        val restored = SearchViewModel(state, repository)
        assertEquals("lost", restored.query)
        assertEquals(Filters(year = "1994"), restored.filters.value)
    }
}
