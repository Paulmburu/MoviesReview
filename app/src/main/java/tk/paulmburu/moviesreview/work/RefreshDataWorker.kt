package tk.paulmburu.moviesreview.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import tk.paulmburu.moviesreview.repository.MoviesRepository
import tk.paulmburu.moviesreview.utils.Error

@EntryPoint
@InstallIn(SingletonComponent::class)
interface RefreshDependencies { fun repository(): MoviesRepository }

class RefreshDataWorker(appContext: Context, params: WorkerParameters) :
    CoroutineWorker(appContext, params) {

    companion object { const val WORK_NAME = "RefreshDataWorker" }

    override suspend fun doWork(): Result {
        val repository = EntryPointAccessors.fromApplication(applicationContext, RefreshDependencies::class.java).repository()
        val popular = repository.getAvailablePopularMovies(refresh = true)
        val upcoming = repository.getAvailableUpcomingMovies(refresh = true)
        val watchlist = repository.refreshWatchlist()
        return if (popular is Error || upcoming is Error || watchlist is Error) Result.retry() else Result.success()
    }
}
