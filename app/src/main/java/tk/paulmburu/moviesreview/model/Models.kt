package tk.paulmburu.moviesreview.model

import kotlinx.serialization.Serializable

/** A film as shown in lists. Dates stay in TMDB's sortable `yyyy-MM-dd` form; blank when unknown. */
data class Movie(
    val id: Int,
    val title: String,
    val overview: String = "",
    val releaseDate: String = "",
    val rating: Double = 0.0,
    val voteCount: Int = 0,
    val posterPath: String? = null,
    val backdropPath: String? = null,
    val originalLanguage: String = "",
    val genreIds: List<Int> = emptyList(),
) {
    val year: String get() = releaseDate.take(4)
}

enum class MovieList { POPULAR, NOW_PLAYING, TOP_RATED, UPCOMING, TRENDING_DAY, TRENDING_WEEK }

data class Genre(val id: Int, val name: String)

data class PersonSummary(val id: Int, val name: String, val role: String, val profilePath: String?)

data class Review(val id: String, val author: String, val content: String, val rating: Double?, val url: String)

data class WatchProvider(val id: Int, val name: String, val logoPath: String?, val offers: Set<Offer>)

enum class Offer { STREAM, FREE, ADS, RENT, BUY }

data class CollectionSummary(val id: Int, val name: String, val posterPath: String?)

data class MovieDetail(
    val movie: Movie,
    val tagline: String,
    val runtimeMinutes: Int,
    val certification: String,
    val genres: List<Genre>,
    val cast: List<PersonSummary>,
    val crew: List<PersonSummary>,
    val trailerUrl: String?,
    val reviews: List<Review>,
    val providers: List<WatchProvider>,
    val providersLink: String?,
    val recommendations: List<Movie>,
    val collection: CollectionSummary?,
    val imdbUrl: String?,
) {
    val tmdbUrl: String get() = "https://www.themoviedb.org/movie/${movie.id}"
}

data class PersonDetail(
    val id: Int,
    val name: String,
    val biography: String,
    val knownFor: String,
    val birthday: String,
    val deathday: String,
    val birthplace: String,
    val profilePath: String?,
    val films: List<Movie>,
)

data class CollectionDetail(
    val id: Int,
    val name: String,
    val overview: String,
    val backdropPath: String?,
    val films: List<Movie>,
)

sealed interface SearchHit {
    data class Film(val movie: Movie) : SearchHit
    data class Person(val person: PersonSummary) : SearchHit
}

enum class SortOrder(val apiValue: String) {
    POPULARITY("popularity.desc"),
    RATING("vote_average.desc"),
    NEWEST("primary_release_date.desc"),
}

@Serializable
data class Filters(
    val genreIds: Set<Int> = emptySet(),
    val year: String = "",
    val minRating: Float = 0f,
    val maxRuntime: Int? = null,
    val originalLanguage: String? = null,
    val providerId: Int? = null,
    val sort: SortOrder = SortOrder.POPULARITY,
) {
    /** How many filters differ from the default, for the count on the Filters button. */
    val activeCount: Int
        get() = genreIds.size + listOf(
            year.isNotBlank(), minRating > 0f, maxRuntime != null,
            originalLanguage != null, providerId != null, sort != SortOrder.POPULARITY,
        ).count { it }
}

enum class WatchState { WANT, WATCHED }

/** [key] identifies the row even for films saved by old versions, which have no TMDB id. */
data class SavedMovie(
    val key: String,
    val tmdbId: Int?,
    val title: String,
    val overview: String,
    val releaseDate: String,
    val rating: Double,
    val posterPath: String?,
    val state: WatchState,
)
