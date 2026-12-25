package tk.paulmburu.moviesreview.data

import androidx.paging.ExperimentalPagingApi
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import tk.paulmburu.moviesreview.database.CachedResponse
import tk.paulmburu.moviesreview.database.MovieDao
import tk.paulmburu.moviesreview.database.SavedMovieEntity
import tk.paulmburu.moviesreview.model.CollectionDetail
import tk.paulmburu.moviesreview.model.Filters
import tk.paulmburu.moviesreview.model.Genre
import tk.paulmburu.moviesreview.model.Movie
import tk.paulmburu.moviesreview.model.MovieDetail
import tk.paulmburu.moviesreview.model.MovieList
import tk.paulmburu.moviesreview.model.PersonDetail
import tk.paulmburu.moviesreview.model.SavedMovie
import tk.paulmburu.moviesreview.model.SearchHit
import tk.paulmburu.moviesreview.model.WatchProvider
import tk.paulmburu.moviesreview.model.WatchState
import tk.paulmburu.moviesreview.network.CollectionDto
import tk.paulmburu.moviesreview.network.GenresDto
import tk.paulmburu.moviesreview.network.MovieDetailDto
import tk.paulmburu.moviesreview.network.MoviePageDto
import tk.paulmburu.moviesreview.network.PersonDto
import tk.paulmburu.moviesreview.network.ProviderListDto
import tk.paulmburu.moviesreview.network.TmdbApi
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

internal const val PAGE_SIZE = 20
internal val LIST_LIFETIME = 6.hours
private val DETAIL_LIFETIME = 1.days
private val REFERENCE_LIFETIME = 7.days
/** TMDB's terms do not allow keeping its data for longer than six months. */
private val MAX_CACHE_AGE = 150.days

/**
 * The one source of film data. Lists, details and the watchlist are read from the database and
 * refreshed from TMDB; only search results are not stored.
 */
@OptIn(ExperimentalPagingApi::class, ExperimentalCoroutinesApi::class)
@Singleton
class MoviesRepository @Inject constructor(
    private val api: TmdbApi,
    private val dao: MovieDao,
    private val settings: SettingsRepository,
    private val json: Json,
) {
    private val language: String get() = Locale.getDefault().toLanguageTag()
    private val now: Long get() = System.currentTimeMillis()

    // Lists

    /** Restarts when the region changes, because cinema listings depend on it. */
    fun pagedList(list: MovieList): Flow<PagingData<Movie>> = settings.region.flatMapLatest { region ->
        Pager(
            config = PagingConfig(pageSize = PAGE_SIZE, enablePlaceholders = false),
            remoteMediator = ListMediator(dao, localeKey(region), list) { page -> loadList(list, page, region) },
            pagingSourceFactory = { dao.pagedList(list.name) },
        ).flow
    }.map { page -> page.map { it.toMovie() } }

    fun list(list: MovieList): Flow<List<Movie>> = dao.list(list.name).map { rows -> rows.map { it.toMovie() } }

    fun fetchedAt(list: MovieList): Flow<Long?> = dao.fetchedAt(list.name)

    /** Downloads the first page of [list], unless it is fresh and [force] is false. */
    suspend fun refreshList(list: MovieList, force: Boolean = true) {
        val region = settings.currentRegion()
        if (!force && isFresh(list, region)) return
        val page = loadList(list, 1, region)
        dao.storePage(
            list.name, page.results.map { it.toEntity() }, firstPage = true, nextPage = page.nextPage(),
            now = now, locale = localeKey(region),
        )
    }

    private suspend fun isFresh(list: MovieList, region: String): Boolean {
        val state = dao.listState(list.name) ?: return false
        return state.locale == localeKey(region) && now - state.fetchedAt < LIST_LIFETIME.inWholeMilliseconds
    }

    private suspend fun loadList(list: MovieList, page: Int, region: String): MoviePageDto = when (list) {
        MovieList.POPULAR -> api.movies("popular", page, language, "")
        MovieList.TOP_RATED -> api.movies("top_rated", page, language, "")
        MovieList.NOW_PLAYING -> regionalList("now_playing", page, region)
        MovieList.UPCOMING -> regionalList("upcoming", page, region)
        MovieList.TRENDING_DAY -> api.trending("day", language)
        MovieList.TRENDING_WEEK -> api.trending("week", language)
    }

    /** TMDB has no cinema listings for many countries; those get the worldwide list. */
    private suspend fun regionalList(path: String, page: Int, region: String): MoviePageDto =
        api.movies(path, page, language, region).takeIf { it.results.isNotEmpty() }
            ?: api.movies(path, page, language, "")

    private fun localeKey(region: String) = "$language/$region"

    // Films, people and collections

    fun movieDetail(id: Int): Flow<MovieDetail?> = settings.region.flatMapLatest { region ->
        cached(movieKey(id), MovieDetailDto.serializer()).map { it?.toDetail(region) }
    }

    suspend fun refreshMovieDetail(id: Int, force: Boolean = false) {
        val language = language
        refresh(movieKey(id), MovieDetailDto.serializer(), DETAIL_LIFETIME, force) {
            api.movie(id, language, "${language.substringBefore('-')},en,null").also { film ->
                dao.updateSaved(
                    "tmdb:$id", film.title, film.overview, film.releaseDate, film.voteAverage, film.posterPath,
                )
            }
        }
    }

    fun person(id: Int): Flow<PersonDetail?> =
        cached("person/$id/$language", PersonDto.serializer()).map { it?.toDetail() }

    suspend fun refreshPerson(id: Int, force: Boolean = false) =
        refresh("person/$id/$language", PersonDto.serializer(), DETAIL_LIFETIME, force) { api.person(id, language) }

    fun collection(id: Int): Flow<CollectionDetail?> =
        cached("collection/$id/$language", CollectionDto.serializer()).map { it?.toDetail() }

    suspend fun refreshCollection(id: Int, force: Boolean = false) =
        refresh("collection/$id/$language", CollectionDto.serializer(), DETAIL_LIFETIME, force) {
            api.collection(id, language)
        }

    private fun movieKey(id: Int) = "movie/$id/$language"

    // Search

    /** Finds films and people by name, or browses films by [filters] when [query] is blank. */
    fun search(query: String, filters: Filters): Flow<PagingData<SearchHit>> =
        Pager(PagingConfig(pageSize = PAGE_SIZE, enablePlaceholders = false)) {
            SearchPagingSource(api, query.trim(), filters, language) { settings.currentRegion() }
        }.flow

    // Reference data for filters and settings

    fun genres(): Flow<List<Genre>> =
        cached("genres/$language", GenresDto.serializer()).map { list -> list?.genres.orEmpty().map { Genre(it.id, it.name) } }

    fun providers(): Flow<List<WatchProvider>> = settings.region.flatMapLatest { region ->
        cached("providers/$region/$language", ProviderListDto.serializer())
            .map { list -> list?.results.orEmpty().sortedBy { it.priority }.map { it.toProvider() } }
    }

    suspend fun refreshFilterOptions() {
        val region = settings.currentRegion()
        refresh("genres/$language", GenresDto.serializer(), REFERENCE_LIFETIME) { api.genres(language) }
        refresh("providers/$region/$language", ProviderListDto.serializer(), REFERENCE_LIFETIME) {
            api.providers(region, language)
        }
    }

    // Watchlist

    val watchlist: Flow<List<SavedMovie>> = dao.saved().map { rows -> rows.map { it.toSavedMovie() } }

    suspend fun save(movie: Movie, state: WatchState = WatchState.WANT) = dao.save(movie.toSavedEntity(state))

    /** Puts back a row exactly as it was, for Undo. */
    suspend fun restore(saved: SavedMovie) = dao.save(
        SavedMovieEntity(
            saved.key, saved.tmdbId, saved.title, saved.overview, saved.releaseDate, saved.rating, saved.posterPath,
            saved.state.name,
        )
    )

    suspend fun remove(key: String) = dao.remove(key)

    /** Also removes a copy saved by an old version of the app, which had no TMDB id. */
    suspend fun remove(movie: Movie) {
        dao.remove(movie.savedKey())
        dao.removeLegacy(movie.title, movie.releaseDate)
    }

    suspend fun setState(key: String, state: WatchState) = dao.setState(key, state.name)

    // Background work

    suspend fun refreshAll(savedIds: List<Int>) {
        MovieList.entries.forEach { refreshList(it) }
        savedIds.forEach { id ->
            try {
                refreshMovieDetail(id, force = true)
            } catch (e: HttpException) {
                if (e.code() != 404) throw e // TMDB deleted this film; keep the saved copy.
            }
        }
        dao.deleteResponsesBefore(now - MAX_CACHE_AGE.inWholeMilliseconds)
    }

    // Response cache

    private fun <T> cached(key: String, serializer: KSerializer<T>): Flow<T?> =
        dao.response(key).map { row -> row?.let { json.decodeFromString(serializer, it.json) } }

    private suspend fun <T> refresh(
        key: String,
        serializer: KSerializer<T>,
        lifetime: Duration,
        force: Boolean = false,
        load: suspend () -> T,
    ) {
        val fetchedAt = dao.responseFetchedAt(key)
        if (!force && fetchedAt != null && now - fetchedAt < lifetime.inWholeMilliseconds) return
        dao.upsertResponse(CachedResponse(key, json.encodeToString(serializer, load()), now))
    }
}

internal fun MoviePageDto.nextPage(): Int? = (page + 1).takeIf { page < totalPages && page < MAX_PAGE }

/** TMDB rejects higher page numbers. */
internal const val MAX_PAGE = 500
