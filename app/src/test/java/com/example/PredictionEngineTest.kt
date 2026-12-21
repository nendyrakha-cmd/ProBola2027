package com.example

import com.example.data.model.H2HMatch
import com.example.data.model.MatchState
import com.example.data.model.MatchSummary
import com.example.data.model.PlayerStat
import com.example.data.model.StandingRow
import com.example.data.model.TeamInfo
import com.example.data.model.TeamMatchStats
import com.example.data.prediction.PredictionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PredictionEngineTest {

    private fun sampleSummary(state: MatchState = MatchState.PRE, minute: Int = 0, hs: Int? = null, ascore: Int? = null) =
        MatchSummary(
            eventId = "999",
            leagueSlug = "eng.1",
            leagueName = "Premier League",
            leagueCountry = "Inggris",
            leagueCountryCode = "ENG",
            homeTeam = TeamInfo("1", "Arsenal", "Arsenal", "ARS", null, score = hs),
            awayTeam = TeamInfo("2", "Liverpool", "Liverpool", "LIV", null, score = ascore),
            kickoffIso = "2026-12-20T19:00Z",
            kickoffTimeDisplay = "02:00",
            dateDisplay = "21 Des 26",
            state = state,
            statusLabel = if (state == MatchState.LIVE) "$minute'" else "02:00",
            elapsedMinute = minute
        )

    @Test
    fun preMatchPrediction_producesAllSixMarketsAndExpandedPicks() {
        val pred = PredictionEngine.computePrediction(
            summary = sampleSummary(MatchState.PRE),
            homeStats = TeamMatchStats(goalsForAvg = 2.1, goalsAgainstAvg = 0.9, foulsAvg = 10.5, recentMatchesCount = 5),
            awayStats = TeamMatchStats(goalsForAvg = 1.9, goalsAgainstAvg = 1.1, foulsAvg = 11.8, recentMatchesCount = 5),
            h2hLast5 = listOf(
                H2HMatch("10 Okt", "PL", "Arsenal", "Liverpool", 2, 1, "H"),
                H2HMatch("04 Feb", "PL", "Liverpool", "Arsenal", 1, 1, "D")
            ),
            homeStanding = StandingRow(1, "1", "Arsenal", "ARS", null, 15, 11, 3, 1, 32, 12, 20, 36),
            awayStanding = StandingRow(2, "2", "Liverpool", "LIV", null, 15, 10, 3, 2, 29, 15, 14, 33),
            allPlayers = listOf(
                PlayerStat("p1", "Declan Rice", "41", "Midfielder", "M", true, true, foulsCommitted = 3, yellowCards = 1)
            )
        )

        assertTrue(pred.xg.totalXg in 0.8..7.0)
        val total1x2 = pred.xg.homeWinPct + pred.xg.drawPct + pred.xg.awayWinPct
        assertEquals(100.0, total1x2, 1.5)
        assertEquals(5, pred.overUnder.lines.size)
        assertTrue(pred.handicap.asianLines.isNotEmpty())
        assertTrue(pred.medical.expectedEntries > 0.0 && pred.medical.probAtLeastOne in 0.0..100.0)
        assertTrue(pred.cards.totalExpectedYellow > 0.0 && pred.cards.redCardProbPct in 0.0..100.0)
        assertTrue(pred.corners.totalExpectedCorners > 4.0)
        assertTrue("Expected >= 12 recommended picks, got ${pred.topPicks.size}", pred.topPicks.size >= 12)
        assertTrue(pred.specials.doubleChance1X in 0.0..100.0)
        assertTrue(pred.specials.dnbHomePct in 0.0..100.0)
        assertTrue(pred.specials.firstHalfOver05Pct in 0.0..100.0)
    }

    @Test
    fun liveMatchPrediction_scalesWithLiveBoxscore() {
        val pred = PredictionEngine.computePrediction(
            summary = sampleSummary(MatchState.LIVE, minute = 65, hs = 2, ascore = 1),
            homeStats = TeamMatchStats(possessionPct = 58.0, totalShots = 14, shotsOnTarget = 7, wonCorners = 6, foulsCommitted = 9, yellowCards = 2, hasLiveBoxscore = true),
            awayStats = TeamMatchStats(possessionPct = 42.0, totalShots = 9, shotsOnTarget = 4, wonCorners = 4, foulsCommitted = 11, yellowCards = 3, hasLiveBoxscore = true),
            h2hLast5 = emptyList(),
            homeStanding = null,
            awayStanding = null,
            allPlayers = emptyList()
        )
        assertTrue(pred.corners.totalExpectedCorners >= 10.0)
        assertTrue(pred.cards.totalExpectedYellow >= 5.0)
        assertTrue(pred.medical.expectedEntries >= 1.5)
        assertTrue(pred.overUnder.lines.first { it.line == 2.5 }.overPct == 100.0)
        assertTrue(pred.topPicks.size >= 12)
    }
}
