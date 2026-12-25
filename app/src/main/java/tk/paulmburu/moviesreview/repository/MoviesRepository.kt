package tk.paulmburu.moviesreview.repository

import kotlinx.coroutines.flow.first
import retrofit2.HttpException
import tk.paulmburu.moviesreview.database.MoviesDatabase
import tk.paulmburu.moviesreview.database.asWatchlistMovie
import tk.paulmburu.moviesreview.database.watchlistKey
import tk.paulmburu.moviesreview.database.asDomainMovieModel
import tk.paulmburu.moviesreview.domain.Movie
import tk.paulmburu.moviesreview.network.MoviesApiService
import tk.paulmburu.moviesreview.network.MovieGenre
import tk.paulmburu.moviesreview.network.asDomainModel
import tk.paulmburu.moviesreview.network.asDatabasePopularMoviesModel
import tk.paulmburu.moviesreview.network.asDatabaseUpcomingMoviesModel
import tk.paulmburu.moviesreview.utils.ResultState
import tk.paulmburu.moviesreview.utils.Success
import tk.paulmburu.moviesreview.utils.executeNonBlocking
import javax.inject.Inject
import javax.inject.Singleton

// Below this, a handful of votes is enough to give an obscure film a top rating.
private const val MIN_VOTES_FOR_RATING = 50

@Singleton
class MoviesRepository @Inject constructor(
    private val moviesApiService: MoviesApiService,
    private val database: MoviesDatabase
) {
    data class SearchPage(val movies: List<Movie>, val totalPages: Int)

    suspend fun genres(): ResultState<List<MovieGenre>> = executeNonBlocking {
        Success(moviesApiService.getGenres().genres)
    }

    suspend fun search(query: String, genre: Int?, year: Int?, rating: Int?, page: Int): ResultState<SearchPage> = executeNonBlocking {
        val result = if (query.isBlank()) {
            moviesApiService.discoverMovies(genre, year, rating, rating?.let { MIN_VOTES_FOR_RATING }, page)
        } else {
            moviesApiService.searchMovies(query, year, page)
        }
        val movies = result.results.filter { movie ->
            (genre == null || query.isBlank() || genre in movie.genre_ids) &&
                (year == null || movie.release_date.orEmpty().startsWith(year.toString())) &&
                (rating == null || movie.vote_average.toFloatOrNull()?.let { it >= rating } == true)
        }
        Success(SearchPage(result.copy(results = movies).asDomainModel(), result.total_pages))
    }
    val watchlist = database.movieDao.watchlist()

    suspend fun save(movie: Movie, state: String) {
        database.movieDao.save(movie.asWatchlistMovie(state))
        if (movie.tmdb_id != null) database.movieDao.remove("legacy:${movie.title}:${movie.release_date}")
    }

    suspend fun remove(movie: Movie) {
        database.movieDao.remove(movie.watchlistKey())
        if (movie.tmdb_id != null) database.movieDao.remove("legacy:${movie.title}:${movie.release_date}")
    }

    /**
     * Renews saved films so TMDB data is never kept past the 6 months its terms allow.
     * Films saved without a TMDB ID cannot be looked up and are left alone.
     */
    // ponytail: one request per saved film each day; fetch only stale rows once fetchedAt exists.
    suspend fun refreshWatchlist(): ResultState<Unit> = executeNonBlocking {
        watchlist.first().forEach { saved ->
            val id = saved.tmdb_id ?: return@forEach
            val movie = try {
                moviesApiService.getMovie(id)
            } catch (e: HttpException) {
                // TMDB dropped the film: keep the user's entry and carry on with the others.
                if (e.code() == 404) return@forEach
                throw e
            }
            database.movieDao.updateSaved(
                saved.movieKey, movie.title, movie.overview.orEmpty(), movie.release_date.orEmpty(),
                movie.vote_average, movie.poster_path, movie.original_language
            )
        }
        Success(Unit)
    }

    suspend fun getAvailablePopularMovies(refresh: Boolean = false): ResultState<List<Movie>> {
        return executeNonBlocking {
            val cached = database.movieDao.getPopularMovies()
            if (refresh || cached.isEmpty()) {
                val response = moviesApiService.getPopularMovies()
                database.movieDao.replacePopularMovies(response.asDatabasePopularMoviesModel())
            }
            Success(database.movieDao.getPopularMovies().asDomainMovieModel())
        }
    }

    suspend fun getAvailableUpcomingMovies(refresh: Boolean = false): ResultState<List<Movie>> {
        return executeNonBlocking {
            val cached = database.movieDao.getUpcomingMovies()
            if (refresh || cached.isEmpty()) {
                val response = moviesApiService.getUpcomingMovies()
                database.movieDao.replaceUpcomingMovies(response.asDatabaseUpcomingMoviesModel())
            }
            Success(database.movieDao.getUpcomingMovies().asDomainMovieModel())
        }
    }

}


