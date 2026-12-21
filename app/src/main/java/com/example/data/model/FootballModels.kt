package com.example.data.model

enum class MatchState { PRE, LIVE, POST }

enum class PickRiskTier(val label: String) {
    AMAN("Aman"),
    MENENGAH("Menengah"),
    AGRESIF("Nilai Tinggi")
}

data class TeamInfo(
    val id: String,
    val name: String,
    val shortName: String,
    val abbreviation: String,
    val logoUrl: String?,
    val score: Int? = null,
    val form: String = "",
    val record: String = "",
    val primaryColorHex: String? = null
)

data class MatchSummary(
    val eventId: String,
    val leagueSlug: String,
    val leagueName: String,
    val leagueCountry: String,
    val leagueCountryCode: String,
    val homeTeam: TeamInfo,
    val awayTeam: TeamInfo,
    val kickoffIso: String,
    val kickoffTimeDisplay: String,
    val dateDisplay: String,
    val state: MatchState,
    val statusLabel: String,
    val elapsedMinute: Int = 0,
    val venue: String = "",
    val isLive: Boolean = state == MatchState.LIVE
)

data class TeamMatchStats(
    val possessionPct: Double = 50.0,
    val totalShots: Int = 0,
    val shotsOnTarget: Int = 0,
    val wonCorners: Int = 0,
    val foulsCommitted: Int = 0,
    val yellowCards: Int = 0,
    val redCards: Int = 0,
    val saves: Int = 0,
    val offsides: Int = 0,
    val goalsForAvg: Double = 1.35,
    val goalsAgainstAvg: Double = 1.30,
    val cornersAvg: Double = 4.9,
    val foulsAvg: Double = 11.8,
    val yellowAvg: Double = 2.0,
    val redAvg: Double = 0.08,
    val shotConversionPct: Double = 11.5,
    val winRatePct: Double = 38.0,
    val recentMatchesCount: Int = 0,
    val hasLiveBoxscore: Boolean = false
)

data class PlayerStat(
    val id: String,
    val name: String,
    val jersey: String,
    val position: String,
    val positionAbbr: String,
    val isHome: Boolean,
    val starter: Boolean,
    val goals: Int = 0,
    val assists: Int = 0,
    val shots: Int = 0,
    val shotsOnTarget: Int = 0,
    val foulsCommitted: Int = 0,
    val foulsSuffered: Int = 0,
    val yellowCards: Int = 0,
    val redCards: Int = 0,
    val saves: Int = 0,
    val appearances: Int = 0,
    val photoUrl: String? = null,
    val note: String = ""
)

data class H2HMatch(
    val dateDisplay: String,
    val leagueName: String,
    val homeTeamName: String,
    val awayTeamName: String,
    val homeScore: Int,
    val awayScore: Int,
    val resultTag: String // "H", "D", "A" relative to current match home team
)

data class StandingRow(
    val rank: Int,
    val teamId: String,
    val teamName: String,
    val teamAbbr: String,
    val teamLogoUrl: String?,
    val played: Int,
    val wins: Int,
    val draws: Int,
    val losses: Int,
    val goalsFor: Int,
    val goalsAgainst: Int,
    val goalDiff: Int,
    val points: Int
)

data class ExactScoreProb(
    val score: String,
    val probabilityPct: Double
)

data class OverUnderLine(
    val line: Double,
    val overPct: Double,
    val underPct: Double
)

data class AsianHandicapLine(
    val homeLineLabel: String, // e.g., "-0.75"
    val awayLineLabel: String, // e.g., "+0.75"
    val homeWinPct: Double,
    val pushPct: Double,
    val awayWinPct: Double
)

data class EuropeanHandicapPick(
    val handicapLabel: String, // e.g., "0 : 1"
    val homePct: Double,
    val drawPct: Double,
    val awayPct: Double,
    val bestPick: String
)

data class RecommendedPick(
    val id: String,
    val category: String,
    val pickLabel: String,
    val confidencePct: Double,
    val riskTier: PickRiskTier,
    val rationale: String
)

data class SpecialMarketsPrediction(
    val doubleChance1X: Double,
    val doubleChanceX2: Double,
    val doubleChance12: Double,
    val dnbHomePct: Double,
    val dnbAwayPct: Double,
    val cleanSheetHomePct: Double,
    val cleanSheetAwayPct: Double,
    val firstHalfOver05Pct: Double,
    val firstHalfOver15Pct: Double,
    val goals0to1Pct: Double,
    val goals2to3Pct: Double,
    val goals4PlusPct: Double,
    val mostCornersTeam: String,
    val mostCardsTeam: String,
    val comboPickLabel: String,
    val comboPickPct: Double
)

data class XgPrediction(
    val homeXg: Double,
    val awayXg: Double,
    val totalXg: Double,
    val homeWinPct: Double,
    val drawPct: Double,
    val awayWinPct: Double,
    val bttsYesPct: Double,
    val topScores: List<ExactScoreProb>
)

data class OverUnderPrediction(
    val recommendedLine: Double,
    val recommendedPick: String, // "Over 2.5" / "Under 2.5"
    val confidencePct: Double,
    val lines: List<OverUnderLine>
)

data class HandicapPrediction(
    val recommendedAsianPick: String, // e.g. "Arsenal -0.75"
    val recommendedAsianConfidence: Double,
    val asianLines: List<AsianHandicapLine>,
    val european: EuropeanHandicapPick
)

data class MedicalEntryPrediction(
    val expectedEntries: Double,
    val probAtLeastOne: Double,
    val probTwoPlus: Double,
    val probThreePlus: Double,
    val riskLevel: String, // "Rendah", "Sedang", "Tinggi", "Sangat Tinggi"
    val keyFactors: List<String>
)

data class CardsPrediction(
    val homeExpectedYellow: Double,
    val awayExpectedYellow: Double,
    val totalExpectedYellow: Double,
    val expectedRedTotal: Double,
    val redCardProbPct: Double,
    val over35Pct: Double,
    val over45Pct: Double,
    val over55Pct: Double,
    val disciplineLabel: String,
    val recommendedPick: String,
    val riskPlayers: List<String>
)

data class CornerPrediction(
    val homeExpectedCorners: Double,
    val awayExpectedCorners: Double,
    val totalExpectedCorners: Double,
    val over85Pct: Double,
    val over95Pct: Double,
    val over105Pct: Double,
    val over115Pct: Double,
    val recommendedPick: String
)

data class MatchPrediction(
    val xg: XgPrediction,
    val overUnder: OverUnderPrediction,
    val handicap: HandicapPrediction,
    val medical: MedicalEntryPrediction,
    val cards: CardsPrediction,
    val corners: CornerPrediction,
    val specials: SpecialMarketsPrediction,
    val topPicks: List<RecommendedPick>,
    val dataSourceSummary: String
)

data class AiTacticalInsight(
    val headline: String,
    val tacticalSummary: String,
    val keySignals: List<String>,
    val isPlaceholder: Boolean = true,
    val notice: String = "Analisis AI memerlukan Firebase. Saat ini menampilkan ringkasan contoh berbasis model statistik lokal."
)

data class MatchDetail(
    val summary: MatchSummary,
    val venue: String,
    val city: String,
    val referee: String,
    val attendance: Int?,
    val homeStats: TeamMatchStats,
    val awayStats: TeamMatchStats,
    val h2hLast5: List<H2HMatch>,
    val homeRecentForm: List<H2HMatch>,
    val awayRecentForm: List<H2HMatch>,
    val homePlayers: List<PlayerStat>,
    val awayPlayers: List<PlayerStat>,
    val homeStanding: StandingRow?,
    val awayStanding: StandingRow?,
    val prediction: MatchPrediction,
    val aiInsight: AiTacticalInsight
)
