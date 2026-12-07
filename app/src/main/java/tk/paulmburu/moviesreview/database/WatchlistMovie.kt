package tk.paulmburu.moviesreview.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import tk.paulmburu.moviesreview.domain.Movie

@Entity
data class WatchlistMovie(
    @PrimaryKey val movieKey: String,
    val state: String,
    val title: String,
    val overview: String,
    val release_date: String,
    val vote_average: String,
    val poster_path: String?,
    val original_language: String,
    val tmdb_id: Int?
) {
    fun asMovie() = Movie(title, overview, release_date, vote_average, poster_path, original_language, tmdb_id)
}

fun Movie.watchlistKey() = tmdb_id?.let { "tmdb:$it" } ?: "legacy:$title:$release_date"

fun Movie.asWatchlistMovie(state: String) = WatchlistMovie(
    watchlistKey(), state, title, overview, release_date, vote_average, poster_path, original_language, tmdb_id
)
