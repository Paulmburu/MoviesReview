package tk.paulmburu.moviesreview

import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.UpdateAvailability

/** Google Play's full-screen update prompt. */
class InAppUpdate(activity: ComponentActivity) {
    private val manager = AppUpdateManagerFactory.create(activity)

    // Nothing to do with the result: a declined update is offered again on the next start.
    private val launcher = activity.registerForActivityResult(StartIntentSenderForResult()) {}

    fun check() {
        manager.appUpdateInfo.addOnSuccessListener { info ->
            if (info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)
            ) start(info)
        }
    }

    /** Returns to an update the user left while it was running. */
    fun resume() {
        manager.appUpdateInfo.addOnSuccessListener { info ->
            if (info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) start(info)
        }
    }

    private fun start(info: AppUpdateInfo) {
        manager.startUpdateFlowForResult(info, launcher, AppUpdateOptions.defaultOptions(AppUpdateType.IMMEDIATE))
    }
}
