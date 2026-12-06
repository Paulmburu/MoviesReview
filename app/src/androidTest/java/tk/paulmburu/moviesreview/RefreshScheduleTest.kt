package tk.paulmburu.moviesreview

import androidx.test.core.app.ApplicationProvider
import androidx.work.WorkManager
import org.junit.Assert.assertTrue
import org.junit.Test
import tk.paulmburu.moviesreview.work.RefreshDataWorker
import java.util.concurrent.TimeUnit

class RefreshScheduleTest {
    @Test fun periodicRefreshIsScheduled() {
        val app = ApplicationProvider.getApplicationContext<MovieApplication>()
        val work = WorkManager.getInstance(app)
            .getWorkInfosForUniqueWork(RefreshDataWorker.WORK_NAME)
            .get(10, TimeUnit.SECONDS)
        assertTrue(work.isNotEmpty())
    }
}
