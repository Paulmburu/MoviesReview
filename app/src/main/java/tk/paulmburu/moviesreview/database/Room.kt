package tk.paulmburu.moviesreview.database

import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface MovieDao {

    // SQL @Query getMovies() function that returns a List of DatabaseMovieResult
    @Query("select * from popularmovies")
    fun getPopularMovies(): List<PopularMovies>

    // SQL @Insert insertAll() that replaces on conflict (or upsert).
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertAllPopularMovies(vararg videos: PopularMovies)

    // SQL @Query deleteMovies() function that deletes all movies
    @Query("DELETE FROM popularmovies")
    fun deleteAllPopularMovies()

    @Transaction
    fun replacePopularMovies(movies: Array<PopularMovies>) {
        deleteAllPopularMovies()
        insertAllPopularMovies(*movies)
    }

    // SQL @Query getUpcomingMovies() function that returns a List of DatabaseMovieResult
    @Query("select * from upcomingmovies")
    fun getUpcomingMovies(): List<UpcomingMovies>

    // SQL @Insert insertAllUpcomingMovies() that replaces on conflict (or upsert).
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertAllUpcomingMovies(vararg videos: UpcomingMovies)

    // SQL @Query deleteUpcomingMovies() function that deletes all movies
    @Query("DELETE FROM upcomingmovies")
    fun deleteAllUpcomingMovies()

    @Transaction
    fun replaceUpcomingMovies(movies: Array<UpcomingMovies>) {
        deleteAllUpcomingMovies()
        insertAllUpcomingMovies(*movies)
    }

    @Query("SELECT * FROM WatchlistMovie ORDER BY title")
    fun watchlist(): Flow<List<WatchlistMovie>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(movie: WatchlistMovie)

    @Query("DELETE FROM WatchlistMovie WHERE movieKey = :key")
    suspend fun remove(key: String)


}

// An abstract MoviesDatabase class that extends RoomDatabase.
@Database(entities = [PopularMovies::class, UpcomingMovies::class, WatchlistMovie::class], version = 3, exportSchema = false)
abstract class MoviesDatabase : RoomDatabase() {
    abstract val movieDao: MovieDao
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE popularmovies ADD COLUMN tmdb_id INTEGER")
        db.execSQL("ALTER TABLE upcomingmovies ADD COLUMN tmdb_id INTEGER")
        db.execSQL("CREATE TABLE IF NOT EXISTS WatchlistMovie (movieKey TEXT NOT NULL PRIMARY KEY, state TEXT NOT NULL, title TEXT NOT NULL, overview TEXT NOT NULL, release_date TEXT NOT NULL, vote_average TEXT NOT NULL, poster_path TEXT, original_language TEXT NOT NULL, tmdb_id INTEGER)")
    }
}
