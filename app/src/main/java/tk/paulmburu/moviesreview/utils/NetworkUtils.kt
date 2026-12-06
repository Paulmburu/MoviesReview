package tk.paulmburu.moviesreview.utils

import kotlinx.coroutines.CancellationException

suspend fun <T> executeNonBlocking(execute: suspend () -> ResultState<T>): ResultState<T> =
    try {
        execute()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Error(e)
    }
