package tk.paulmburu.moviesreview

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import tk.paulmburu.moviesreview.database.MIGRATION_2_3
import tk.paulmburu.moviesreview.database.MoviesDatabase
import tk.paulmburu.moviesreview.database.PopularMovies
import tk.paulmburu.moviesreview.database.UpcomingMovies
import tk.paulmburu.moviesreview.work.RefreshDataWorker
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class LiveRefreshWorkerTest {
    @Test fun oneTimeWorkerReplacesBothCaches() = runBlocking {
        // Opt in because this check makes live TMDB requests.
        assumeTrue(InstrumentationRegistry.getArguments().getString("live_worker_check") == "true")
        val context = ApplicationProvider.getApplicationContext<MovieApplication>()
        val db = Room.databaseBuilder(context, MoviesDatabase::class.java, "movies")
            .addMigrations(MIGRATION_2_3).build()
        val dao = db.movieDao
        val popularBefore = dao.getPopularMovies().toTypedArray()
        val upcomingBefore = dao.getUpcomingMovies().toTypedArray()
        val work = WorkManager.getInstance(context)
        val request = OneTimeWorkRequestBuilder<RefreshDataWorker>().build()
        try {
            dao.replacePopularMovies(arrayOf(PopularMovies("Worker sentinel popular", "", "", "", null, "en")))
            dao.replaceUpcomingMovies(arrayOf(UpcomingMovies("Worker sentinel upcoming", "", "", "", null, "en")))
            work.enqueue(request).result.get(10, TimeUnit.SECONDS)
            var result: WorkInfo? = null
            withTimeout(120_000) {
                while (result?.state?.isFinished != true) {
                    result = work.getWorkInfoById(request.id).get(10, TimeUnit.SECONDS)
                    delay(250)
                }
            }
            assertEquals(WorkInfo.State.SUCCEEDED, result?.state)
            assertTrue(dao.getPopularMovies().any { it.title != "Worker sentinel popular" })
            assertTrue(dao.getUpcomingMovies().any { it.title != "Worker sentinel upcoming" })
        } finally {
            work.cancelWorkById(request.id).result.get(10, TimeUnit.SECONDS)
            dao.replacePopularMovies(popularBefore)
            dao.replaceUpcomingMovies(upcomingBefore)
            db.close()
        }
    }
}
