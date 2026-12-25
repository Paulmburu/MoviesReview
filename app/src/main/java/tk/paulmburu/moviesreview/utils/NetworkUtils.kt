package tk.paulmburu.moviesreview.utils

import kotlinx.coroutines.CancellationException
import timber.log.Timber

suspend fun <T> executeNonBlocking(execute: suspend () -> ResultState<T>): ResultState<T> =
    try {
        execute()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        // Class names only: messages can carry the request URL, which holds the API key.
        Timber.e("${e.javaClass.name}: ${e.cause?.javaClass?.name}")
        Error(e)
    }
