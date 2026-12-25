package tk.paulmburu.moviesreview.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Every field TMDB may leave out or send as null has a default; see `coerceInputValues` in ApiModule.

@Serializable
data class MovieDto(
    val id: Int,
    val title: String = "",
    val overview: String = "",
    @SerialName("release_date") val releaseDate: String = "",
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("vote_count") val voteCount: Int = 0,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("original_language") val originalLanguage: String = "",
    @SerialName("genre_ids") val genreIds: List<Int> = emptyList(),
    val popularity: Double = 0.0,
)

@Serializable
data class MoviePageDto(
    val page: Int = 1,
    val results: List<MovieDto> = emptyList(),
    @SerialName("total_pages") val totalPages: Int = 1,
)

/** One row of `search/multi`: a film, a person or a TV show, told apart by [mediaType]. */
@Serializable
data class MultiResultDto(
    val id: Int,
    @SerialName("media_type") val mediaType: String = "",
    val title: String = "",
    val name: String = "",
    val overview: String = "",
    @SerialName("release_date") val releaseDate: String = "",
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("vote_count") val voteCount: Int = 0,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("original_language") val originalLanguage: String = "",
    @SerialName("genre_ids") val genreIds: List<Int> = emptyList(),
    @SerialName("profile_path") val profilePath: String? = null,
    @SerialName("known_for_department") val knownForDepartment: String = "",
)

@Serializable
data class MultiPageDto(
    val page: Int = 1,
    val results: List<MultiResultDto> = emptyList(),
    @SerialName("total_pages") val totalPages: Int = 1,
)

@Serializable data class GenreDto(val id: Int, val name: String = "")
@Serializable data class GenresDto(val genres: List<GenreDto> = emptyList())

@Serializable
data class MovieDetailDto(
    val id: Int,
    val title: String = "",
    val overview: String = "",
    @SerialName("release_date") val releaseDate: String = "",
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("vote_count") val voteCount: Int = 0,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("original_language") val originalLanguage: String = "",
    val tagline: String = "",
    val runtime: Int = 0,
    val genres: List<GenreDto> = emptyList(),
    @SerialName("belongs_to_collection") val collection: CollectionRefDto? = null,
    val credits: CreditsDto = CreditsDto(),
    val videos: VideosDto = VideosDto(),
    val reviews: ReviewsDto = ReviewsDto(),
    val recommendations: MoviePageDto = MoviePageDto(),
    @SerialName("release_dates") val releaseDates: ReleaseDatesDto = ReleaseDatesDto(),
    @SerialName("watch/providers") val watchProviders: WatchProvidersDto = WatchProvidersDto(),
    @SerialName("external_ids") val externalIds: ExternalIdsDto = ExternalIdsDto(),
)

@Serializable
data class CollectionRefDto(
    val id: Int,
    val name: String = "",
    @SerialName("poster_path") val posterPath: String? = null,
)

@Serializable
data class CreditsDto(val cast: List<CastDto> = emptyList(), val crew: List<CrewDto> = emptyList())

@Serializable
data class CastDto(
    val id: Int,
    val name: String = "",
    val character: String = "",
    @SerialName("profile_path") val profilePath: String? = null,
)

@Serializable
data class CrewDto(
    val id: Int,
    val name: String = "",
    val job: String = "",
    @SerialName("profile_path") val profilePath: String? = null,
)

@Serializable data class VideosDto(val results: List<VideoDto> = emptyList())

@Serializable
data class VideoDto(
    val key: String = "",
    val site: String = "",
    val type: String = "",
    val official: Boolean = false,
)

@Serializable data class ReviewsDto(val results: List<ReviewDto> = emptyList())

@Serializable
data class ReviewDto(
    val id: String = "",
    val author: String = "",
    val content: String = "",
    val url: String = "",
    @SerialName("author_details") val authorDetails: AuthorDetailsDto = AuthorDetailsDto(),
)

@Serializable data class AuthorDetailsDto(val rating: Double? = null)

@Serializable data class ReleaseDatesDto(val results: List<CountryReleasesDto> = emptyList())

@Serializable
data class CountryReleasesDto(
    @SerialName("iso_3166_1") val country: String = "",
    @SerialName("release_dates") val releases: List<ReleaseDto> = emptyList(),
)

@Serializable data class ReleaseDto(val certification: String = "")

@Serializable data class WatchProvidersDto(val results: Map<String, CountryProvidersDto> = emptyMap())

@Serializable
data class CountryProvidersDto(
    val link: String? = null,
    val flatrate: List<ProviderDto> = emptyList(),
    val free: List<ProviderDto> = emptyList(),
    val ads: List<ProviderDto> = emptyList(),
    val rent: List<ProviderDto> = emptyList(),
    val buy: List<ProviderDto> = emptyList(),
)

@Serializable
data class ProviderDto(
    @SerialName("provider_id") val id: Int,
    @SerialName("provider_name") val name: String = "",
    @SerialName("logo_path") val logoPath: String? = null,
    @SerialName("display_priority") val priority: Int = Int.MAX_VALUE,
)

@Serializable data class ProviderListDto(val results: List<ProviderDto> = emptyList())

@Serializable data class ExternalIdsDto(@SerialName("imdb_id") val imdbId: String? = null)

@Serializable
data class PersonDto(
    val id: Int,
    val name: String = "",
    val biography: String = "",
    val birthday: String = "",
    val deathday: String = "",
    @SerialName("place_of_birth") val birthplace: String = "",
    @SerialName("known_for_department") val knownForDepartment: String = "",
    @SerialName("profile_path") val profilePath: String? = null,
    @SerialName("movie_credits") val movieCredits: MovieCreditsDto = MovieCreditsDto(),
)

@Serializable
data class MovieCreditsDto(val cast: List<MovieDto> = emptyList(), val crew: List<MovieDto> = emptyList())

@Serializable
data class CollectionDto(
    val id: Int,
    val name: String = "",
    val overview: String = "",
    @SerialName("backdrop_path") val backdropPath: String? = null,
    val parts: List<MovieDto> = emptyList(),
)
