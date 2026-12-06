package tk.paulmburu.moviesreview.database

import androidx.room.*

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


}

// An abstract MoviesDatabase class that extends RoomDatabase.
@Database(entities = [PopularMovies::class, UpcomingMovies::class], version = 2, exportSchema = false)
abstract class MoviesDatabase : RoomDatabase() {
    abstract val movieDao: MovieDao
}
