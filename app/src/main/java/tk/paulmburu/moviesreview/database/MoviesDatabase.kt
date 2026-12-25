package tk.paulmburu.moviesreview.database

import androidx.paging.PagingSource
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "movie")
data class MovieEntity(
    @PrimaryKey val id: Int,
    val title: String,
    val overview: String,
    @ColumnInfo("release_date") val releaseDate: String,
    val rating: Double,
    @ColumnInfo("vote_count") val voteCount: Int,
    @ColumnInfo("poster_path") val posterPath: String?,
    @ColumnInfo("backdrop_path") val backdropPath: String?,
    @ColumnInfo("original_language") val originalLanguage: String,
)

/** Places a film in a list, so one film can be in several lists without being stored twice. */
@Entity(tableName = "list_entry", primaryKeys = ["list", "movie_id"], indices = [Index("list", "position")])
data class ListEntry(
    val list: String,
    @ColumnInfo("movie_id") val movieId: Int,
    val position: Int,
)

/** Paging progress of one list. [nextPage] is null once the last page is stored. */
@Entity(tableName = "list_state")
data class ListState(
    @PrimaryKey val list: String,
    @ColumnInfo("next_page") val nextPage: Int?,
    @ColumnInfo("fetched_at") val fetchedAt: Long,
    /** Language and region the list was fetched for. */
    val locale: String,
)

/** A TMDB response kept for offline use. */
@Entity(tableName = "cached_response")
data class CachedResponse(
    @PrimaryKey val key: String,
    val json: String,
    @ColumnInfo("fetched_at") val fetchedAt: Long,
)

@Entity(tableName = "saved_movie")
data class SavedMovieEntity(
    @PrimaryKey val key: String,
    @ColumnInfo("tmdb_id") val tmdbId: Int?,
    val title: String,
    val overview: String,
    @ColumnInfo("release_date") val releaseDate: String,
    val rating: Double,
    @ColumnInfo("poster_path") val posterPath: String?,
    val state: String,
)

@Dao
interface MovieDao {
    @Query("SELECT movie.* FROM movie JOIN list_entry ON movie.id = movie_id WHERE list = :list ORDER BY position")
    fun pagedList(list: String): PagingSource<Int, MovieEntity>

    @Query("SELECT movie.* FROM movie JOIN list_entry ON movie.id = movie_id WHERE list = :list ORDER BY position")
    fun list(list: String): Flow<List<MovieEntity>>

    @Query("SELECT * FROM list_state WHERE list = :list")
    suspend fun listState(list: String): ListState?

    @Query("SELECT fetched_at FROM list_state WHERE list = :list")
    fun fetchedAt(list: String): Flow<Long?>

    @Query("SELECT COALESCE(MAX(position), -1) FROM list_entry WHERE list = :list")
    suspend fun lastPosition(list: String): Int

    @Upsert suspend fun upsertMovies(movies: List<MovieEntity>)
    @Upsert suspend fun upsertEntries(entries: List<ListEntry>)
    @Upsert suspend fun upsertState(state: ListState)

    @Query("DELETE FROM list_entry WHERE list = :list")
    suspend fun clearList(list: String)

    @Query("DELETE FROM movie WHERE id NOT IN (SELECT movie_id FROM list_entry)")
    suspend fun deleteUnlistedMovies()

    /** Stores one page. The first page replaces the list, so films TMDB dropped do not linger. */
    @Transaction
    suspend fun storePage(
        list: String, movies: List<MovieEntity>, firstPage: Boolean, nextPage: Int?, now: Long, locale: String,
    ) {
        if (firstPage) clearList(list)
        upsertMovies(movies)
        val start = lastPosition(list) + 1
        // TMDB pages shift between requests, so a film can repeat: keep its latest position.
        upsertEntries(movies.mapIndexed { index, movie -> ListEntry(list, movie.id, start + index) })
        if (firstPage) deleteUnlistedMovies()
        val fetchedAt = if (firstPage) now else listState(list)?.fetchedAt ?: now
        upsertState(ListState(list, nextPage, fetchedAt, locale))
    }

    @Query("SELECT * FROM cached_response WHERE key = :key")
    fun response(key: String): Flow<CachedResponse?>

    @Query("SELECT fetched_at FROM cached_response WHERE key = :key")
    suspend fun responseFetchedAt(key: String): Long?

    @Upsert suspend fun upsertResponse(response: CachedResponse)

    @Query("DELETE FROM cached_response WHERE fetched_at < :before")
    suspend fun deleteResponsesBefore(before: Long)

    @Query("SELECT * FROM saved_movie ORDER BY title COLLATE NOCASE")
    fun saved(): Flow<List<SavedMovieEntity>>

    @Upsert suspend fun save(movie: SavedMovieEntity)

    @Query("DELETE FROM saved_movie WHERE key = :key")
    suspend fun remove(key: String)

    @Query("DELETE FROM saved_movie WHERE tmdb_id IS NULL AND title = :title AND release_date = :releaseDate")
    suspend fun removeLegacy(title: String, releaseDate: String)

    @Query("UPDATE saved_movie SET state = :state WHERE key = :key")
    suspend fun setState(key: String, state: String)

    /** Updates in place, so a refresh cannot bring back a removed film or undo a state change. */
    @Query(
        """UPDATE saved_movie SET title = :title, overview = :overview, release_date = :releaseDate,
           rating = :rating, poster_path = :posterPath WHERE key = :key"""
    )
    suspend fun updateSaved(
        key: String, title: String, overview: String, releaseDate: String, rating: Double, posterPath: String?,
    )
}

@Database(
    entities = [
        MovieEntity::class, ListEntry::class, ListState::class, CachedResponse::class, SavedMovieEntity::class,
    ],
    version = 4,
)
abstract class MoviesDatabase : RoomDatabase() {
    abstract val movieDao: MovieDao

    companion object {
        const val NAME = "movies"
        val MIGRATIONS = arrayOf(MIGRATION_2_3, MIGRATION_3_4)
    }
}

private val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS WatchlistMovie (movieKey TEXT NOT NULL, state TEXT NOT NULL, title TEXT NOT NULL, overview TEXT NOT NULL, release_date TEXT NOT NULL, vote_average TEXT NOT NULL, poster_path TEXT, original_language TEXT NOT NULL, tmdb_id INTEGER, PRIMARY KEY(movieKey))")
        db.execSQL("ALTER TABLE popularmovies ADD COLUMN tmdb_id INTEGER")
        db.execSQL("ALTER TABLE upcomingmovies ADD COLUMN tmdb_id INTEGER")
    }
}

/**
 * Films move from one table per list, keyed by title, to one table keyed by TMDB id. The watchlist is
 * copied whole, including rows with no TMDB id. Cached list rows without an id cannot be keyed and are
 * dropped; the next refresh downloads them again.
 */
private val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `movie` (`id` INTEGER NOT NULL, `title` TEXT NOT NULL, `overview` TEXT NOT NULL, `release_date` TEXT NOT NULL, `rating` REAL NOT NULL, `vote_count` INTEGER NOT NULL, `poster_path` TEXT, `backdrop_path` TEXT, `original_language` TEXT NOT NULL, PRIMARY KEY(`id`))")
        db.execSQL("CREATE TABLE IF NOT EXISTS `list_entry` (`list` TEXT NOT NULL, `movie_id` INTEGER NOT NULL, `position` INTEGER NOT NULL, PRIMARY KEY(`list`, `movie_id`))")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_list_entry_list_position` ON `list_entry` (`list`, `position`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `list_state` (`list` TEXT NOT NULL, `next_page` INTEGER, `fetched_at` INTEGER NOT NULL, `locale` TEXT NOT NULL, PRIMARY KEY(`list`))")
        db.execSQL("CREATE TABLE IF NOT EXISTS `cached_response` (`key` TEXT NOT NULL, `json` TEXT NOT NULL, `fetched_at` INTEGER NOT NULL, PRIMARY KEY(`key`))")
        db.execSQL("CREATE TABLE IF NOT EXISTS `saved_movie` (`key` TEXT NOT NULL, `tmdb_id` INTEGER, `title` TEXT NOT NULL, `overview` TEXT NOT NULL, `release_date` TEXT NOT NULL, `rating` REAL NOT NULL, `poster_path` TEXT, `state` TEXT NOT NULL, PRIMARY KEY(`key`))")
        db.execSQL("INSERT INTO saved_movie SELECT movieKey, tmdb_id, title, overview, release_date, CAST(vote_average AS REAL), poster_path, state FROM WatchlistMovie")
        listOf("popularmovies" to "POPULAR", "upcomingmovies" to "UPCOMING").forEach { (table, list) ->
            db.execSQL("INSERT OR IGNORE INTO movie SELECT tmdb_id, title, overview, release_date, CAST(vote_average AS REAL), 0, poster_path, NULL, original_language FROM $table WHERE tmdb_id IS NOT NULL")
            db.execSQL("INSERT OR IGNORE INTO list_entry SELECT '$list', tmdb_id, rowid FROM $table WHERE tmdb_id IS NOT NULL")
            db.execSQL("DROP TABLE $table")
        }
        db.execSQL("DROP TABLE WatchlistMovie")
    }
}
