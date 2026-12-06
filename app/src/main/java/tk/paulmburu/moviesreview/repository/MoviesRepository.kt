package tk.paulmburu.moviesreview.repository

import tk.paulmburu.moviesreview.database.MoviesDatabase
import tk.paulmburu.moviesreview.database.asDomainMovieModel
import tk.paulmburu.moviesreview.domain.Movie
import tk.paulmburu.moviesreview.network.MoviesApiService
import tk.paulmburu.moviesreview.network.asDatabasePopularMoviesModel
import tk.paulmburu.moviesreview.network.asDatabaseUpcomingMoviesModel
import tk.paulmburu.moviesreview.utils.ResultState
import tk.paulmburu.moviesreview.utils.Success
import tk.paulmburu.moviesreview.utils.executeNonBlocking
import javax.inject.Inject

class MoviesRepository @Inject constructor(
    private val moviesApiService: MoviesApiService,
    private val database: MoviesDatabase
) {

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


