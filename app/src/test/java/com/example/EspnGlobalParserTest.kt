package com.example

import com.example.data.model.MatchState
import com.example.data.remote.EspnParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EspnGlobalParserTest {

    @Test
    fun parseGlobalScoreboard_resolvesMultipleLeaguesFromLinksAndDirectFields() {
        val sampleJson = """
            {
              "leagues": [
                { "slug": "eng.1", "name": "English Premier League", "abbreviation": "EPL" }
              ],
              "events": [
                {
                  "id": "1001",
                  "date": "2026-12-21T15:00Z",
                  "uid": "s:600~l:700~e:1001",
                  "links": [
                    { "href": "https://www.espn.com/soccer/table/_/league/eng.1" }
                  ],
                  "status": { "displayClock": "62'", "type": { "state": "in", "shortDetail": "62'" } },
                  "competitions": [
                    {
                      "competitors": [
                        { "homeAway": "home", "score": "2", "team": { "id": "1", "displayName": "Arsenal", "shortDisplayName": "Arsenal", "abbreviation": "ARS" } },
                        { "homeAway": "away", "score": "1", "team": { "id": "2", "displayName": "Chelsea", "shortDisplayName": "Chelsea", "abbreviation": "CHE" } }
                      ]
                    }
                  ]
                },
                {
                  "id": "1002",
                  "date": "2026-12-21T18:00Z",
                  "league": { "slug": "esp.1", "name": "Spanish LALIGA" },
                  "status": { "displayClock": "", "type": { "state": "pre", "shortDetail": "18:00" } },
                  "competitions": [
                    {
                      "competitors": [
                        { "homeAway": "home", "team": { "id": "3", "displayName": "Real Madrid", "shortDisplayName": "Real Madrid", "abbreviation": "RMA" } },
                        { "homeAway": "away", "team": { "id": "4", "displayName": "Barcelona", "shortDisplayName": "Barcelona", "abbreviation": "BAR" } }
                      ]
                    }
                  ]
                },
                {
                  "id": "1003",
                  "date": "2026-12-21T12:00Z",
                  "uid": "s:600~l:9999~e:1003",
                  "shortName": "Cup Match - Team X vs Team Y",
                  "status": { "displayClock": "", "type": { "state": "post", "shortDetail": "FT" } },
                  "competitions": [
                    {
                      "competitors": [
                        { "homeAway": "home", "score": "0", "team": { "id": "5", "displayName": "Team X", "shortDisplayName": "Team X", "abbreviation": "TMX" } },
                        { "homeAway": "away", "score": "1", "team": { "id": "6", "displayName": "Team Y", "shortDisplayName": "Team Y", "abbreviation": "TMY" } }
                      ]
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val parsed = EspnParser.parseGlobalScoreboard(sampleJson)
        assertEquals(3, parsed.size)

        val epl = parsed.first { it.eventId == "1001" }
        assertEquals("eng.1", epl.leagueSlug)
        assertEquals("Premier League", epl.leagueName)
        assertEquals(MatchState.LIVE, epl.state)
        assertEquals(2, epl.homeTeam.score)

        val laliga = parsed.first { it.eventId == "1002" }
        assertEquals("esp.1", laliga.leagueSlug)
        assertEquals("La Liga", laliga.leagueName)
        assertEquals(MatchState.PRE, laliga.state)

        val fallback = parsed.first { it.eventId == "1003" }
        assertEquals("espn.l9999", fallback.leagueSlug)
        assertEquals(MatchState.POST, fallback.state)
        assertEquals("FT", fallback.statusLabel)
        assertTrue(fallback.leagueName.isNotBlank())
    }
}
