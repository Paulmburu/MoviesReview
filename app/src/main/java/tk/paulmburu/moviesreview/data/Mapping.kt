package tk.paulmburu.moviesreview.data

import androidx.core.text.HtmlCompat
import tk.paulmburu.moviesreview.database.MovieEntity
import tk.paulmburu.moviesreview.database.SavedMovieEntity
import tk.paulmburu.moviesreview.model.CollectionDetail
import tk.paulmburu.moviesreview.model.CollectionSummary
import tk.paulmburu.moviesreview.model.Genre
import tk.paulmburu.moviesreview.model.Movie
import tk.paulmburu.moviesreview.model.MovieDetail
import tk.paulmburu.moviesreview.model.Offer
import tk.paulmburu.moviesreview.model.PersonDetail
import tk.paulmburu.moviesreview.model.PersonSummary
import tk.paulmburu.moviesreview.model.Review
import tk.paulmburu.moviesreview.model.SavedMovie
import tk.paulmburu.moviesreview.model.SearchHit
import tk.paulmburu.moviesreview.model.WatchProvider
import tk.paulmburu.moviesreview.model.WatchState
import tk.paulmburu.moviesreview.network.CollectionDto
import tk.paulmburu.moviesreview.network.CountryProvidersDto
import tk.paulmburu.moviesreview.network.MovieDetailDto
import tk.paulmburu.moviesreview.network.MovieDto
import tk.paulmburu.moviesreview.network.MultiResultDto
import tk.paulmburu.moviesreview.network.PersonDto
import tk.paulmburu.moviesreview.network.ProviderDto
import tk.paulmburu.moviesreview.network.VideoDto

private const val MAX_CAST = 20
private val KEY_JOBS = listOf("Director", "Screenplay", "Writer", "Original Music Composer", "Director of Photography")

fun MovieDto.toMovie() = Movie(
    id, title, overview, releaseDate, voteAverage, voteCount, posterPath, backdropPath, originalLanguage, genreIds,
)

fun MovieDto.toEntity() = MovieEntity(
    id, title, overview, releaseDate, voteAverage, voteCount, posterPath, backdropPath, originalLanguage,
)

fun MovieEntity.toMovie() = Movie(
    id, title, overview, releaseDate, rating, voteCount, posterPath, backdropPath, originalLanguage,
)

fun Movie.savedKey() = "tmdb:$id"

fun Movie.toSavedEntity(state: WatchState) =
    SavedMovieEntity(savedKey(), id, title, overview, releaseDate, rating, posterPath, state.name)

fun SavedMovieEntity.toSavedMovie() = SavedMovie(
    key, tmdbId, title, overview, releaseDate, rating, posterPath,
    WatchState.entries.find { it.name == state } ?: WatchState.WANT,
)

/** Null for TV shows, which this app does not cover. */
fun MultiResultDto.toSearchHit(): SearchHit? = when (mediaType) {
    "movie" -> SearchHit.Film(
        Movie(
            id, title, overview, releaseDate, voteAverage, voteCount, posterPath, backdropPath, originalLanguage, genreIds,
        )
    )
    "person" -> SearchHit.Person(PersonSummary(id, name, knownForDepartment, profilePath))
    else -> null
}

/** Certification and watch providers depend on [region]; the certification falls back to the US one. */
fun MovieDetailDto.toDetail(region: String) = MovieDetail(
    movie = Movie(
        id, title, overview, releaseDate, voteAverage, voteCount, posterPath, backdropPath, originalLanguage,
        genres.map { it.id },
    ),
    tagline = tagline,
    runtimeMinutes = runtime,
    certification = certification(region) ?: certification("US") ?: "",
    genres = genres.map { Genre(it.id, it.name) },
    cast = credits.cast.distinctBy { it.id }.take(MAX_CAST)
        .map { PersonSummary(it.id, it.name, it.character, it.profilePath) },
    crew = credits.crew.filter { it.job in KEY_JOBS }
        .sortedBy { KEY_JOBS.indexOf(it.job) }
        .groupBy { it.id }.values
        .map { jobs -> PersonSummary(jobs[0].id, jobs[0].name, jobs.joinToString { it.job }, jobs[0].profilePath) },
    trailerUrl = trailerKey()?.let { "https://www.youtube.com/watch?v=$it" },
    reviews = reviews.results.map { Review(it.id, it.author, it.content.toPlainText(), it.authorDetails.rating, it.url) },
    providers = watchProviders.results[region]?.toProviders().orEmpty(),
    providersLink = watchProviders.results[region]?.link,
    recommendations = recommendations.results.distinctBy { it.id }.map { it.toMovie() },
    collection = collection?.let { CollectionSummary(it.id, it.name, it.posterPath) },
    imdbUrl = externalIds.imdbId?.takeIf { it.isNotBlank() }?.let { "https://www.imdb.com/title/$it/" },
)

/** Reviews mix Markdown and HTML; tags, and the asterisks and underscores around emphasised words, read as noise in plain text. */
private fun String.toPlainText() =
    // The parser drops line breaks, and any "<" that does not start a tag, along with the text after it.
    HtmlCompat.fromHtml(replace(NOT_A_TAG, "&lt;").replace("\n", "<br>"), HtmlCompat.FROM_HTML_MODE_COMPACT)
        .toString().replace(EMPHASIS, "$2").trim()

private val NOT_A_TAG = Regex("""<(?!/?[a-zA-Z]+\d?(\s[^<>]*)?/?>)""")

private val EMPHASIS = Regex("""(?<!\w)(\*{1,3}|_{1,3})(\S(?:.*?\S)?)\1(?!\w)""")

private fun MovieDetailDto.certification(region: String): String? =
    releaseDates.results.find { it.country == region }?.releases?.firstOrNull { it.certification.isNotBlank() }?.certification

private fun MovieDetailDto.trailerKey(): String? = videos.results
    .filter { it.site == "YouTube" && it.type in listOf("Trailer", "Teaser") }
    .sortedWith(compareByDescending<VideoDto> { it.type == "Trailer" }.thenByDescending { it.official })
    .firstOrNull()?.key

private fun CountryProvidersDto.toProviders(): List<WatchProvider> {
    val offers = listOf(
        Offer.STREAM to flatrate, Offer.FREE to free, Offer.ADS to ads, Offer.RENT to rent, Offer.BUY to buy,
    ).flatMap { (offer, providers) -> providers.map { it to offer } }
    return offers.groupBy { it.first.id }.values
        .sortedBy { it[0].first.priority }
        .map { rows -> rows[0].first.toProvider(rows.map { it.second }.toSet()) }
}

fun ProviderDto.toProvider(offers: Set<Offer> = emptySet()) = WatchProvider(id, name, logoPath, offers)

fun PersonDto.toDetail() = PersonDetail(
    id, name, biography, knownForDepartment, birthday, deathday, birthplace, profilePath,
    films = (if (knownForDepartment == "Acting") movieCredits.cast else movieCredits.crew + movieCredits.cast)
        .distinctBy { it.id }
        .sortedByDescending { it.voteCount }
        .map { it.toMovie() },
)

fun CollectionDto.toDetail() = CollectionDetail(
    id, name, overview, backdropPath,
    // Unreleased films have no date yet: list them last.
    parts.map { it.toMovie() }.sortedBy { it.releaseDate.ifBlank { "9999" } },
)
