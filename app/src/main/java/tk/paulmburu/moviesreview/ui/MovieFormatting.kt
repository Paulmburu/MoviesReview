package tk.paulmburu.moviesreview.ui

import tk.paulmburu.moviesreview.domain.Movie
import java.util.Locale

fun Movie.ratingLabel(): String = vote_average.toFloatOrNull()?.takeIf { it > 0f }
    ?.let { "★ ${String.format(Locale.US, "%.1f", it)}" } ?: "Unrated"
