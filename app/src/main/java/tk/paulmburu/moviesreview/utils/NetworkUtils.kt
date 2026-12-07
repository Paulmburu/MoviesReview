package tk.paulmburu.moviesreview.utils

import kotlinx.coroutines.CancellationException

suspend fun <T> executeNonBlocking(execute: suspend () -> ResultState<T>): ResultState<T> =
    try {
        execute()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        android.util.Log.e("MoviesReviewProbe", "${e.javaClass.name}: ${e.cause?.javaClass?.name}")
        Error(e)
    }
