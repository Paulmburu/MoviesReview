package tk.paulmburu.moviesreview.data

import androidx.paging.ExperimentalPagingApi
import androidx.paging.LoadType
import androidx.paging.PagingSource
import androidx.paging.PagingState
import androidx.paging.RemoteMediator
import retrofit2.HttpException
import tk.paulmburu.moviesreview.database.MovieDao
import tk.paulmburu.moviesreview.database.MovieEntity
import tk.paulmburu.moviesreview.model.Filters
import tk.paulmburu.moviesreview.model.Movie
import tk.paulmburu.moviesreview.model.MovieList
import tk.paulmburu.moviesreview.model.SearchHit
import tk.paulmburu.moviesreview.model.SortOrder
import tk.paulmburu.moviesreview.network.MoviePageDto
import tk.paulmburu.moviesreview.network.TmdbApi
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Fills one stored list from TMDB, page by page. */
@OptIn(ExperimentalPagingApi::class)
internal class ListMediator(
    private val dao: MovieDao,
    private val locale: String,
    private val list: MovieList,
    private val loadPage: suspend (Int) -> MoviePageDto,
) : RemoteMediator<Int, MovieEntity>() {

    override suspend fun initialize(): InitializeAction {
        val state = dao.listState(list.name) ?: return InitializeAction.LAUNCH_INITIAL_REFRESH
        val fresh = state.locale == locale &&
            System.currentTimeMillis() - state.fetchedAt < LIST_LIFETIME.inWholeMilliseconds
        return if (fresh) InitializeAction.SKIP_INITIAL_REFRESH else InitializeAction.LAUNCH_INITIAL_REFRESH
    }

    override suspend fun load(loadType: LoadType, state: PagingState<Int, MovieEntity>): MediatorResult {
        val page = when (loadType) {
            LoadType.REFRESH -> 1
            LoadType.PREPEND -> return MediatorResult.Success(endOfPaginationReached = true)
            LoadType.APPEND -> dao.listState(list.name)?.nextPage
                ?: return MediatorResult.Success(endOfPaginationReached = true)
        }
        return try {
            val response = loadPage(page)
            val next = response.nextPage()
            dao.storePage(
                list.name, response.results.map { it.toEntity() }, firstPage = page == 1, nextPage = next,
                now = System.currentTimeMillis(), locale = locale,
            )
            MediatorResult.Success(endOfPaginationReached = next == null)
        } catch (e: IOException) {
            MediatorResult.Error(e)
        } catch (e: HttpException) {
            MediatorResult.Error(e)
        }
    }
}

/**
 * Search results. TMDB cannot filter a text search, so with a [query] the genre, year and rating
 * filters are applied here, page by page. The other filters only work without a query.
 */
internal class SearchPagingSource(
    private val api: TmdbApi,
    private val query: String,
    private val filters: Filters,
    private val language: String,
    private val region: suspend () -> String,
) : PagingSource<Int, SearchHit>() {
    // TMDB can repeat a result on a later page.
    private val seen = mutableSetOf<Any>()

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, SearchHit> {
        val page = params.key ?: 1
        return try {
            val hits: List<SearchHit>
            val totalPages: Int
            if (query.isBlank()) {
                val response = api.discover(page, filters.toDiscoverQuery(language, region()))
                hits = response.results.map { SearchHit.Film(it.toMovie()) }
                totalPages = response.totalPages
            } else {
                val response = api.search(query, page, language)
                hits = response.results.mapNotNull { it.toSearchHit() }.filter { filters.matches(it) }
                totalPages = response.totalPages
            }
            LoadResult.Page(
                data = hits.filter { seen.add(it.key) },
                prevKey = null,
                nextKey = (page + 1).takeIf { page < totalPages && page < MAX_PAGE },
            )
        } catch (e: IOException) {
            LoadResult.Error(e)
        } catch (e: HttpException) {
            LoadResult.Error(e)
        }
    }

    override fun getRefreshKey(state: PagingState<Int, SearchHit>): Int? = null
}

val SearchHit.key: String
    get() = when (this) {
        is SearchHit.Film -> "film:${movie.id}"
        is SearchHit.Person -> "person:${person.id}"
    }

/** People have no genre, year or rating, so any of those filters hides them. */
internal fun Filters.matches(hit: SearchHit): Boolean = when (hit) {
    is SearchHit.Person -> genreIds.isEmpty() && year.isBlank() && minRating == 0f
    is SearchHit.Film -> hit.movie.let { film: Movie ->
        film.genreIds.containsAll(genreIds) && (year.isBlank() || film.year == year) && film.rating >= minRating
    }
}

internal fun Filters.toDiscoverQuery(language: String, region: String): Map<String, String> = buildMap {
    put("language", language)
    put("sort_by", sort.apiValue)
    if (genreIds.isNotEmpty()) put("with_genres", genreIds.sorted().joinToString(","))
    if (year.isNotBlank()) put("primary_release_year", year)
    if (minRating > 0f) put("vote_average.gte", minRating.toString())
    // Without a floor, films with one or two votes fill the top of the list.
    if (sort == SortOrder.RATING) put("vote_count.gte", "300") else if (minRating > 0f) put("vote_count.gte", "50")
    if (sort == SortOrder.NEWEST) {
        put("primary_release_date.lte", SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()))
    }
    maxRuntime?.let {
        put("with_runtime.gte", "1") // TMDB stores an unknown runtime as 0.
        put("with_runtime.lte", it.toString())
    }
    originalLanguage?.let { put("with_original_language", it) }
    providerId?.let {
        put("with_watch_providers", it.toString())
        put("watch_region", region)
    }
}
