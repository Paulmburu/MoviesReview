package tk.paulmburu.moviesreview.network

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Test

class MovieParsingTest {
    @Test fun parsesTmdbNumericRating() {
        val json = """{"results":[{"title":"Example","overview":"Story","release_date":"2026-12-07","vote_average":8.3,"poster_path":null,"original_language":"en"}]}"""
        val adapter = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
            .adapter(NetworkMovieContainer::class.java)
        assertEquals("8.3", adapter.fromJson(json)!!.results.single().vote_average)
    }
}
