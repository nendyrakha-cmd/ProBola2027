package com.example.data.remote

import com.example.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface ApiFootballService {
    @GET("fixtures")
    suspend fun getFixturesByDate(
        @Query("date") dateYyyyMmDd: String,
        @Query("timezone") timezone: String? = null
    ): ResponseBody

    @GET("fixtures")
    suspend fun getFixturesByLeagueRange(
        @Query("league") leagueId: Int,
        @Query("from") fromYyyyMmDd: String,
        @Query("to") toYyyyMmDd: String,
        @Query("season") season: Int
    ): ResponseBody

    @GET("fixtures")
    suspend fun getFixtureById(
        @Query("id") fixtureId: Int
    ): ResponseBody

    @GET("fixtures/statistics")
    suspend fun getFixtureStatistics(
        @Query("fixture") fixtureId: Int
    ): ResponseBody

    @GET("fixtures/headtohead")
    suspend fun getHeadToHead(
        @Query("h2h") h2hPair: String,
        @Query("last") last: Int = 5
    ): ResponseBody

    @GET("fixtures/lineups")
    suspend fun getFixtureLineups(
        @Query("fixture") fixtureId: Int
    ): ResponseBody

    @GET("standings")
    suspend fun getStandings(
        @Query("league") leagueId: Int,
        @Query("season") season: Int
    ): ResponseBody

    @GET("leagues")
    suspend fun getLeaguesByCountry(
        @Query("country") country: String
    ): ResponseBody

    companion object {
        private const val BASE_URL = "https://v3.football.api-sports.io/"

        fun isKeyConfigured(raw: String = BuildConfig.API_FOOTBALL_KEY): Boolean {
            val trimmed = raw.trim()
            return trimmed.isNotEmpty() &&
                !trimmed.startsWith("YOUR_", ignoreCase = true) &&
                !trimmed.startsWith("MY_", ignoreCase = true) &&
                trimmed != "API_FOOTBALL_KEY_DEFAULT_VALUE"
        }

        fun create(apiKey: String = BuildConfig.API_FOOTBALL_KEY): ApiFootballService {
            val cleanKey = apiKey.trim()
            val client = OkHttpClient.Builder()
                .connectTimeout(12, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .writeTimeout(12, TimeUnit.SECONDS)
                .addInterceptor { chain ->
                    // Never log the API key header
                    val request = chain.request().newBuilder()
                        .header("x-apisports-key", cleanKey)
                        .header("Accept", "application/json")
                        .build()
                    chain.proceed(request)
                }
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .build()
                .create(ApiFootballService::class.java)
        }
    }
}
