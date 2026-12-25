package tk.paulmburu.moviesreview.network

import tk.paulmburu.moviesreview.database.PopularMovies
import tk.paulmburu.moviesreview.database.UpcomingMovies
import tk.paulmburu.moviesreview.domain.Movie

/**
 * DataTransferObjects go in this file. These are responsible for parsing responses from the server
 * or formatting objects to send to the server. You should convert these to domain objects before
 * using them.
 */

// that returns an array of <DatabaseMovieResult>.
fun NetworkMovieContainer.asDatabasePopularMoviesModel(): Array<PopularMovies> {
    return results.map {
        PopularMovies (
            title = it.title,
            overview = it.overview.orEmpty(),
            release_date = it.release_date.orEmpty(),
            vote_average = it.vote_average,
            poster_path = it.poster_path,
            original_language = it.original_language,
            tmdb_id = it.id)
    }.toTypedArray()
}

fun NetworkMovieContainer.asDatabaseUpcomingMoviesModel(): Array<UpcomingMovies> {
    return results.map {
        UpcomingMovies (
            title = it.title,
            overview = it.overview.orEmpty(),
            release_date = it.release_date.orEmpty(),
            vote_average = it.vote_average,
            poster_path = it.poster_path,
            original_language = it.original_language,
            tmdb_id = it.id)
    }.toTypedArray()
}
/**
 * MovieHolder holds a list of Movies.
 *
 * This is to parse first level of our network result which looks like
 *
 * {
 *   "results": []
 * }
 */
data class NetworkMovieContainer(val results: List<NetworkMovie>, val total_pages: Int = 1)

data class GenreResponse(val genres: List<MovieGenre>)

data class MovieGenre(val id: Int, val name: String)

/**
 * Movies represent a movie that can be displayed. TMDB can omit any field except the title,
 * so the rest have defaults: one incomplete film must not fail its whole page.
 */
data class NetworkMovie(
    val title: String,
    val overview: String? = null,
    val release_date: String? = null,
    val vote_average: String = "0",
    val poster_path: String? = null,
    val original_language: String = "",
    val id: Int? = null,
    val genre_ids: List<Int> = emptyList())

/**
 * Convert Network results to database objects
 */
fun NetworkMovieContainer.asDomainModel(): List<Movie> {
    return results.map {
        Movie(
            title = it.title,
            overview = it.overview.orEmpty(),
            release_date = it.release_date.orEmpty(),
            vote_average = it.vote_average,
            poster_path = it.poster_path,
            original_language = it.original_language,
            tmdb_id = it.id
        )
    }
}
