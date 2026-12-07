package tk.paulmburu.moviesreview

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import tk.paulmburu.moviesreview.database.MIGRATION_2_3
import tk.paulmburu.moviesreview.database.MoviesDatabase
import tk.paulmburu.moviesreview.database.asWatchlistMovie
import tk.paulmburu.moviesreview.domain.Movie

@RunWith(AndroidJUnit4::class)
class CacheMigrationTest {
    @Test fun versionTwoCacheSurvivesMigration() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val name = "cache-migration-test"
        context.deleteDatabase(name)
        try {
            context.openOrCreateDatabase(name, android.content.Context.MODE_PRIVATE, null).use { old ->
                listOf("popularmovies", "upcomingmovies").forEach { table ->
                    old.execSQL("CREATE TABLE $table (title TEXT NOT NULL PRIMARY KEY, overview TEXT NOT NULL, release_date TEXT NOT NULL, vote_average TEXT NOT NULL, poster_path TEXT, original_language TEXT NOT NULL)")
                    old.execSQL("INSERT INTO $table VALUES ('Legacy $table', 'Saved overview', '2020-01-01', '7.0', NULL, 'en')")
                }
                old.version = 2
            }
            val upgraded = Room.databaseBuilder(context, MoviesDatabase::class.java, name)
                .addMigrations(MIGRATION_2_3)
                .allowMainThreadQueries()
                .build()
            try {
                assertEquals("Legacy popularmovies", upgraded.movieDao.getPopularMovies().single().title)
                assertEquals("Legacy upcomingmovies", upgraded.movieDao.getUpcomingMovies().single().title)
                runBlocking {
                    upgraded.movieDao.save(Movie("Saved", "", "2026-01-01", "8.0", null, "en", 42).asWatchlistMovie("WANT"))
                }
            } finally { upgraded.close() }
            val reopened = Room.databaseBuilder(context, MoviesDatabase::class.java, name)
                .addMigrations(MIGRATION_2_3)
                .build()
            try {
                assertEquals("Saved", runBlocking { reopened.movieDao.watchlist().first().single().title })
            } finally { reopened.close() }
        } finally {
            context.deleteDatabase(name)
        }
    }
}
