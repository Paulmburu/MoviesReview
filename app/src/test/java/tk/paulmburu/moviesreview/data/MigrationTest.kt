package tk.paulmburu.moviesreview.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import tk.paulmburu.moviesreview.database.MovieDao
import tk.paulmburu.moviesreview.database.MoviesDatabase

/** Builds databases as old releases left them. Room checks the migrated schema when it opens each one. */
@RunWith(RobolectricTestRunner::class)
class MigrationTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test fun watchlistFromVersionThreeIsKept() = migrate(3, {
        lists(", tmdb_id INTEGER")
        execSQL("CREATE TABLE WatchlistMovie (movieKey TEXT NOT NULL, state TEXT NOT NULL, title TEXT NOT NULL, overview TEXT NOT NULL, release_date TEXT NOT NULL, vote_average TEXT NOT NULL, poster_path TEXT, original_language TEXT NOT NULL, tmdb_id INTEGER, PRIMARY KEY(movieKey))")
        execSQL("INSERT INTO WatchlistMovie VALUES ('tmdb:7','WATCHED','Lighthouse','Story','2020-01-01','8.3','/p.jpg','en',7)")
        execSQL("INSERT INTO WatchlistMovie VALUES ('legacy:Harbour','WANT','Harbour','','','',NULL,'en',NULL)")
        execSQL("INSERT INTO PopularMovies VALUES ('Lighthouse','Story','2020-01-01','8.3','/p.jpg','en',7)")
        execSQL("INSERT INTO PopularMovies VALUES ('No id','','','',NULL,'en',NULL)")
        execSQL("INSERT INTO UpcomingMovies VALUES ('Lighthouse','Story','2020-01-01','8.3','/p.jpg','en',7)")
    }) { dao ->
        val saved = dao.saved().first()
        assertEquals(listOf("legacy:Harbour" to "WANT", "tmdb:7" to "WATCHED"), saved.map { it.key to it.state })
        assertEquals(8.3, saved[1].rating, 0.0)
        assertEquals(listOf(7), dao.list("POPULAR").first().map { it.id })
        assertEquals(listOf(7), dao.list("UPCOMING").first().map { it.id })
    }

    @Test fun versionTwoOpens() = migrate(2, { lists("") }) { dao -> assertEquals(0, dao.saved().first().size) }

    private fun SQLiteDatabase.lists(extra: String) = listOf("PopularMovies", "UpcomingMovies").forEach {
        execSQL("CREATE TABLE $it (title TEXT NOT NULL, overview TEXT NOT NULL, release_date TEXT NOT NULL, vote_average TEXT NOT NULL, poster_path TEXT, original_language TEXT NOT NULL$extra, PRIMARY KEY(title))")
    }

    private fun migrate(version: Int, fill: SQLiteDatabase.() -> Unit, check: suspend (MovieDao) -> Unit) {
        context.openOrCreateDatabase("old", Context.MODE_PRIVATE, null).use { it.fill(); it.version = version }
        val db = Room.databaseBuilder(context, MoviesDatabase::class.java, "old")
            .addMigrations(*MoviesDatabase.MIGRATIONS).build()
        try { runBlocking { check(db.movieDao) } } finally { db.close() }
    }
}
