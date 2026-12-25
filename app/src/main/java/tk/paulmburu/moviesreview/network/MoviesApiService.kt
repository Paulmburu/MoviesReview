package tk.paulmburu.moviesreview.network


import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import tk.paulmburu.moviesreview.BuildConfig

//Implement the MoviesApiService interface with @GET getProperties returning a String
interface MoviesApiService {
    @GET("movie/popular?api_key=${BuildConfig.MOVIESREVIEW_API_KEY}")
    suspend fun getPopularMovies(): NetworkMovieContainer

    @GET("movie/upcoming?api_key=${BuildConfig.MOVIESREVIEW_API_KEY}")
    suspend fun getUpcomingMovies(): NetworkMovieContainer

    @GET("search/movie")
    suspend fun searchMovies(
        @Query("query") query: String,
        @Query("primary_release_year") year: Int?,
        @Query("page") page: Int,
        @Query("api_key") apiKey: String = BuildConfig.MOVIESREVIEW_API_KEY
    ): NetworkMovieContainer

    @GET("discover/movie")
    suspend fun discoverMovies(
        @Query("with_genres") genre: Int?,
        @Query("primary_release_year") year: Int?,
        @Query("vote_average.gte") rating: Int?,
        @Query("vote_count.gte") minVotes: Int?,
        @Query("page") page: Int,
        @Query("api_key") apiKey: String = BuildConfig.MOVIESREVIEW_API_KEY
    ): NetworkMovieContainer

    @GET("movie/{id}")
    suspend fun getMovie(
        @Path("id") id: Int,
        @Query("api_key") apiKey: String = BuildConfig.MOVIESREVIEW_API_KEY
    ): NetworkMovie

    @GET("genre/movie/list")
    suspend fun getGenres(@Query("api_key") apiKey: String = BuildConfig.MOVIESREVIEW_API_KEY): GenreResponse

}
