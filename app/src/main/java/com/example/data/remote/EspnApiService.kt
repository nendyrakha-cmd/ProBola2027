package com.example.data.remote

import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface EspnApiService {
    @GET("apis/site/v2/sports/soccer/{league}/scoreboard")
    suspend fun getScoreboard(
        @Path("league") leagueSlug: String,
        @Query("dates") dateYyyyMmDd: String? = null,
        @Query("limit") limit: Int? = null
    ): ResponseBody

    @GET("apis/site/v2/sports/soccer/{league}/summary")
    suspend fun getMatchSummary(
        @Path("league") leagueSlug: String,
        @Query("event") eventId: String
    ): ResponseBody

    @GET("apis/site/v2/sports/soccer/{league}/teams/{teamId}/schedule")
    suspend fun getTeamSchedule(
        @Path("league") leagueSlug: String,
        @Path("teamId") teamId: String
    ): ResponseBody

    @GET("apis/site/v2/sports/soccer/{league}/teams/{teamId}/roster")
    suspend fun getTeamRoster(
        @Path("league") leagueSlug: String,
        @Path("teamId") teamId: String
    ): ResponseBody

    @GET("apis/v2/sports/soccer/{league}/standings")
    suspend fun getStandings(
        @Path("league") leagueSlug: String
    ): ResponseBody

    companion object {
        private const val BASE_URL = "https://site.api.espn.com/"

        fun create(): EspnApiService {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            val client = OkHttpClient.Builder()
                .connectTimeout(12, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .writeTimeout(12, TimeUnit.SECONDS)
                .addInterceptor { chain ->
                    val request = chain.request().newBuilder()
                        .header("User-Agent", "ProBola2027-Android/1.0")
                        .header("Accept", "application/json")
                        .build()
                    chain.proceed(request)
                }
                .addInterceptor(logging)
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .build()
                .create(EspnApiService::class.java)
        }
    }
}
