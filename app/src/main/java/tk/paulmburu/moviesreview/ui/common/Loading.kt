package tk.paulmburu.moviesreview.ui.common

import androidx.annotation.StringRes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import tk.paulmburu.moviesreview.R
import java.io.IOException
import java.io.InterruptedIOException

sealed interface LoadStatus {
    data object Loading : LoadStatus
    data object Done : LoadStatus
    data class Failed(@StringRes val message: Int) : LoadStatus
}

/** Runs one refresh at a time and reports how it went. The data itself comes from the database. */
class Refresher(private val scope: CoroutineScope, private val refresh: suspend (force: Boolean) -> Unit) {
    private val _status = MutableStateFlow<LoadStatus>(LoadStatus.Loading)
    val status: StateFlow<LoadStatus> = _status.asStateFlow()
    private var job: Job? = null

    init { start(force = false) }

    fun start(force: Boolean = true) {
        if (job?.isActive == true) return
        _status.value = LoadStatus.Loading
        job = scope.launch {
            _status.value = try {
                refresh(force)
                LoadStatus.Done
            } catch (e: IOException) {
                LoadStatus.Failed(errorMessage(e))
            } catch (e: HttpException) {
                LoadStatus.Failed(errorMessage(e))
            } catch (e: SerializationException) {
                LoadStatus.Failed(errorMessage(e))
            }
        }
    }
}

@StringRes
fun errorMessage(error: Throwable): Int = when (error) {
    is HttpException -> when (error.code()) {
        401 -> R.string.error_key
        404 -> R.string.error_not_found
        429 -> R.string.error_too_many
        else -> R.string.error_server
    }
    is InterruptedIOException -> R.string.error_timeout
    is IOException -> R.string.error_offline
    else -> R.string.error_server
}
