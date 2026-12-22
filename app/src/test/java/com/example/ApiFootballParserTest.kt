package com.example

import com.example.data.model.LeagueRegion
import com.example.data.model.MatchState
import com.example.data.remote.ApiFootballParser
import com.example.data.remote.ApiFootballService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ApiFootballParserTest {

    @Test
    fun isKeyConfigured_rejectsPlaceholdersAndBlank() {
        assertFalse(ApiFootballService.isKeyConfigured(""))
        assertFalse(ApiFootballService.isKeyConfigured("   "))
        assertFalse(ApiFootballService.isKeyConfigured("YOUR_API_FOOTBALL_KEY"))
        assertFalse(ApiFootballService.isKeyConfigured("MY_API_FOOTBALL_KEY"))
        assertTrue(ApiFootballService.isKeyConfigured("abc123validkey"))
    }

    @Test
    fun parseFixturesResponse_parsesLiveScoresAndMetaAndRegions() {
        val json = """
            {
              "errors": [],
              "response": [
                {
                  "fixture": {
                    "id": 1208021,
                    "referee": "M. Oliver",
                    "date": "2026-12-21T15:00:00+00:00",
                    "venue": { "name": "Emirates Stadium", "city": "London" },
                    "status": { "short": "2H", "elapsed": 68 }
                  },
                  "league": { "id": 39, "name": "Premier League", "country": "England", "season": 2026 },
                  "teams": {
                    "home": { "id": 42, "name": "Arsenal", "logo": "https://img/ars.png" },
                    "away": { "id": 49, "name": "Chelsea", "logo": "https://img/che.png" }
                  },
                  "goals": { "home": 2, "away": 1 }
                },
                {
                  "fixture": {
                    "id": 99001,
                    "date": "2026-12-21T12:00:00+00:00",
                    "status": { "short": "NS", "elapsed": 0 }
                  },
                  "league": { "id": 274, "name": "Liga 1", "country": "Indonesia", "season": 2026 },
                  "teams": {
                    "home": { "id": 1001, "name": "Persib Bandung" },
                    "away": { "id": 1002, "name": "Persija Jakarta" }
                  },
                  "goals": { "home": null, "away": null }
                }
              ]
            }
        """.trimIndent()

        val result = ApiFootballParser.parseFixturesResponse(json)
        val (matches, metas) = result.data
        assertEquals(2, matches.size)

        val epl = matches.first { it.eventId == "af_1208021" }
        assertEquals("af.39", epl.leagueSlug)
        assertEquals(MatchState.LIVE, epl.state)
        assertEquals("68'", epl.statusLabel)
        assertEquals(2, epl.homeTeam.score)
        assertEquals(1, epl.awayTeam.score)
        assertEquals("ENG", epl.leagueCountryCode)
        assertEquals(LeagueRegion.EUROPE, ApiFootballParser.classifyRegion("England", "Premier League"))
        assertTrue(ApiFootballParser.isPopularLeague(39))
        assertEquals("M. Oliver", metas["af_1208021"]?.referee)

        val idn = matches.first { it.eventId == "af_99001" }
        assertEquals("IDN", idn.leagueCountryCode)
        assertEquals(LeagueRegion.ASIA_ID, ApiFootballParser.classifyRegion("Indonesia", "Liga 1"))
    }

    @Test
    fun parseFixturesResponse_extractsQuotaErrorMessage() {
        val errorJson = """
            {
              "errors": { "requests": "You have reached the request limit for the day." },
              "response": []
            }
        """.trimIndent()

        val result = ApiFootballParser.parseFixturesResponse(errorJson)
        assertTrue(result.data.first.isEmpty())
        assertNotNull(result.errorMessage)
        assertTrue(result.errorMessage!!.contains("request limit"))
    }

    @Test
    fun parseStatisticsAndH2HAndLineups_parseAccurately() {
        val statsJson = """
            {
              "response": [
                {
                  "team": { "id": 42 },
                  "statistics": [
                    { "type": "Ball Possession", "value": "59%" },
                    { "type": "Total Shots", "value": 14 },
                    { "type": "Shots on Goal", "value": 6 },
                    { "type": "Corner Kicks", "value": 7 },
                    { "type": "Fouls", "value": 11 },
                    { "type": "Yellow Cards", "value": 2 }
                  ]
                },
                {
                  "team": { "id": 49 },
                  "statistics": [
                    { "type": "Ball Possession", "value": "41%" },
                    { "type": "Corner Kicks", "value": 4 },
                    { "type": "Yellow Cards", "value": 3 }
                  ]
                }
              ]
            }
        """.trimIndent()
        val (hStats, aStats) = ApiFootballParser.parseStatisticsResponse(statsJson, "42")
        assertEquals(59.0, hStats!!.possessionPct, 0.01)
        assertEquals(7, hStats.wonCorners)
        assertEquals(2, hStats.yellowCards)
        assertEquals(4, aStats!!.wonCorners)
        assertTrue(hStats.hasLiveBoxscore)

        val h2hJson = """
            {
              "response": [
                {
                  "fixture": { "date": "2026-04-10T14:00:00+00:00" },
                  "league": { "name": "Premier League" },
                  "teams": { "home": { "id": 42, "name": "Arsenal" }, "away": { "id": 49, "name": "Chelsea" } },
                  "goals": { "home": 3, "away": 1 }
                }
              ]
            }
        """.trimIndent()
        val h2h = ApiFootballParser.parseH2HResponse(h2hJson, "42")
        assertEquals(1, h2h.size)
        assertEquals("H", h2h[0].resultTag)
    }

    @Test
    fun parseLeaguesResponse_classifiesAllIndonesiaCompetitions() {
        val leaguesJson = """
            {
              "response": [
                {
                  "league": { "id": 194, "name": "Liga 1" },
                  "country": { "name": "Indonesia" },
                  "seasons": [{ "year": 2026, "current": true }]
                },
                {
                  "league": { "id": 7552, "name": "Piala Presiden" },
                  "country": { "name": "Indonesia" },
                  "seasons": [{ "year": 2025, "current": false }, { "year": 2026, "current": true }]
                }
              ]
            }
        """.trimIndent()
        val (leagues, seasons) = ApiFootballParser.parseLeaguesResponse(leaguesJson)
        assertEquals(2, leagues.size)
        assertEquals(LeagueRegion.INDONESIA, leagues[0].region)
        assertEquals("IDN", leagues[0].countryCode)
        assertTrue(leagues[0].isPopular)
        assertTrue(ApiFootballParser.isIndonesiaLeague("Indonesia", "Liga 1"))
        assertTrue(ApiFootballParser.isIndonesiaLeague("Indonesia", "Piala Presiden"))
        assertEquals(2026, seasons[194])
        assertEquals(2026, seasons[7552])
    }
}
