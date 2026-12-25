package tk.paulmburu.moviesreview.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import tk.paulmburu.moviesreview.BuildConfig
import tk.paulmburu.moviesreview.network.ApiKeyInterceptor
import tk.paulmburu.moviesreview.network.TmdbApi
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ApiModule {
    /** TMDB sends null for many missing values; `coerceInputValues` turns those into the defaults. */
    @Provides
    @Singleton
    fun json(): Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    @Provides
    @Singleton
    fun tmdbApi(json: Json): TmdbApi = createTmdbApi("https://api.themoviedb.org/3/", BuildConfig.MOVIESREVIEW_API_KEY, json)
}

fun createTmdbApi(baseUrl: String, apiKey: String, json: Json): TmdbApi = Retrofit.Builder()
    .baseUrl(baseUrl)
    .client(
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .callTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(ApiKeyInterceptor(apiKey))
            .build()
    )
    .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
    .build()
    .create(TmdbApi::class.java)
