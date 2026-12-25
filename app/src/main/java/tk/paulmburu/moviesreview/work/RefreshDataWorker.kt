package tk.paulmburu.moviesreview.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import retrofit2.HttpException
import timber.log.Timber
import tk.paulmburu.moviesreview.data.MoviesRepository
import java.io.IOException

@EntryPoint
@InstallIn(SingletonComponent::class)
interface RefreshDependencies {
    fun repository(): MoviesRepository
}

class RefreshDataWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val repository = EntryPointAccessors.fromApplication(applicationContext, RefreshDependencies::class.java).repository()
        return try {
            repository.refreshAll(repository.watchlist.first().mapNotNull { it.tmdbId })
            Result.success()
        } catch (e: IOException) {
            retry(e)
        } catch (e: HttpException) {
            retry(e)
        }
    }

    private fun retry(e: Exception): Result {
        // Class name only: messages can carry the request URL, which holds the API key.
        Timber.w("Refresh failed: ${e.javaClass.name}")
        return Result.retry()
    }

    companion object {
        const val WORK_NAME = "RefreshDataWorker"
    }
}
