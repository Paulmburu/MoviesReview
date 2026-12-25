package tk.paulmburu.moviesreview.network

import okhttp3.Interceptor
import okhttp3.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.QueryMap

/** TMDB v3. The API key is added by [ApiKeyInterceptor]. */
interface TmdbApi {
    /** [path] is `popular`, `now_playing`, `top_rated` or `upcoming`. */
    @GET("movie/{path}")
    suspend fun movies(
        @Path("path") path: String,
        @Query("page") page: Int,
        @Query("language") language: String,
        @Query("region") region: String,
    ): MoviePageDto

    @GET("trending/movie/{window}")
    suspend fun trending(@Path("window") window: String, @Query("language") language: String): MoviePageDto

    @GET("movie/{id}?append_to_response=credits,videos,reviews,recommendations,release_dates,watch/providers,external_ids")
    suspend fun movie(
        @Path("id") id: Int,
        @Query("language") language: String,
        @Query("include_video_language") videoLanguages: String,
    ): MovieDetailDto

    @GET("person/{id}?append_to_response=movie_credits")
    suspend fun person(@Path("id") id: Int, @Query("language") language: String): PersonDto

    @GET("collection/{id}")
    suspend fun collection(@Path("id") id: Int, @Query("language") language: String): CollectionDto

    @GET("search/multi?include_adult=false")
    suspend fun search(
        @Query("query") query: String,
        @Query("page") page: Int,
        @Query("language") language: String,
    ): MultiPageDto

    @GET("discover/movie?include_adult=false")
    suspend fun discover(@Query("page") page: Int, @QueryMap filters: Map<String, String>): MoviePageDto

    @GET("genre/movie/list")
    suspend fun genres(@Query("language") language: String): GenresDto

    @GET("watch/providers/movie")
    suspend fun providers(@Query("watch_region") region: String, @Query("language") language: String): ProviderListDto
}

class ApiKeyInterceptor(private val apiKey: String) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val url = chain.request().url.newBuilder().addQueryParameter("api_key", apiKey).build()
        return chain.proceed(chain.request().newBuilder().url(url).build())
    }
}
