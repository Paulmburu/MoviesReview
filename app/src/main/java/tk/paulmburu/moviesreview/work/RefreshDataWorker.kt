package tk.paulmburu.moviesreview.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import tk.paulmburu.moviesreview.MovieApplication
import tk.paulmburu.moviesreview.repository.MoviesRepository
import tk.paulmburu.moviesreview.utils.Error
import javax.inject.Inject

class RefreshDataWorker(appContext: Context, params: WorkerParameters) :
    CoroutineWorker(appContext, params) {

    companion object { const val WORK_NAME = "RefreshDataWorker" }

    @Inject lateinit var repository: MoviesRepository

    override suspend fun doWork(): Result {
        (applicationContext as MovieApplication).inject(this)
        val popular = repository.getAvailablePopularMovies(refresh = true)
        val upcoming = repository.getAvailableUpcomingMovies(refresh = true)
        return if (popular is Error || upcoming is Error) Result.retry() else Result.success()
    }
}
