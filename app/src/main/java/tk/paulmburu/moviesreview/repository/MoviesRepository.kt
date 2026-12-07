package tk.paulmburu.moviesreview.repository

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
            moviesApiService.discoverMovies(genre, year, rating, page)
        } else {
            moviesApiService.searchMovies(query, year, page)
        }
        val movies = result.results.filter { movie ->
            (genre == null || query.isBlank() || genre in movie.genre_ids) &&
                (year == null || movie.release_date.startsWith(year.toString())) &&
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


