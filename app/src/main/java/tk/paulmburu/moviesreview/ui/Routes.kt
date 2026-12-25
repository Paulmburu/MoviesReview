package tk.paulmburu.moviesreview.ui

import kotlinx.serialization.Serializable

@Serializable data object Browse

/** [genreId] and [query] fill in the screen when another screen opens it. */
@Serializable data class Search(val genreId: Int? = null, val query: String = "")

@Serializable data object Watchlist
@Serializable data object Settings

/** The empty detail pane of a wide window. */
@Serializable data object NoSelection

/** Pages that open on top of a tab, or beside it in a wide window. */
@Serializable
sealed interface Detail

/** [title] and [posterPath] are shown until the film has loaded; [sharedKey] names the poster it grew from. */
@Serializable
data class Film(
    val id: Int, val title: String = "", val posterPath: String? = null, val sharedKey: String = "",
) : Detail

@Serializable data class Person(val id: Int) : Detail
@Serializable data class Collection(val id: Int, val name: String = "") : Detail
