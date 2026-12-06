package tk.paulmburu.moviesreview

import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dagger.android.AndroidInjector
import dagger.android.support.DaggerApplication
import timber.log.Timber
import tk.paulmburu.moviesreview.di.DaggerAppComponent
import tk.paulmburu.moviesreview.work.RefreshDataWorker
import java.util.concurrent.TimeUnit

class MovieApplication : DaggerApplication() {
    private val component by lazy { DaggerAppComponent.builder().application(this).build() }

    fun inject(worker: RefreshDataWorker) = component.inject(worker)

    override fun applicationInjector(): AndroidInjector<out DaggerApplication> = component

    override fun onCreate() {
        super.onCreate()
        Timber.plant(Timber.DebugTree())
        val request = PeriodicWorkRequestBuilder<RefreshDataWorker>(1, TimeUnit.DAYS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .setRequiresBatteryNotLow(true)
                    .build()
            )
            .build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            RefreshDataWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }
}
