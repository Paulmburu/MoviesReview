package tk.paulmburu.moviesreview.interactors

import tk.paulmburu.moviesreview.domain.Movie
import tk.paulmburu.moviesreview.repository.MoviesRepository
import tk.paulmburu.moviesreview.utils.ResultState
import javax.inject.Inject

class GetAvailableUpcomingMoviesUseCase @Inject constructor(val moviesRepository: MoviesRepository) {

    suspend fun invoke(refresh: Boolean = false): ResultState<List<Movie>> {
        return moviesRepository.getAvailableUpcomingMovies(refresh)
    }
}
