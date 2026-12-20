package com.example.data.prediction

import com.example.data.model.AsianHandicapLine
import com.example.data.model.CardsPrediction
import com.example.data.model.CornerPrediction
import com.example.data.model.EuropeanHandicapPick
import com.example.data.model.ExactScoreProb
import com.example.data.model.H2HMatch
import com.example.data.model.HandicapPrediction
import com.example.data.model.LeagueCatalog
import com.example.data.model.MatchPrediction
import com.example.data.model.MatchState
import com.example.data.model.MatchSummary
import com.example.data.model.MedicalEntryPrediction
import com.example.data.model.OverUnderLine
import com.example.data.model.OverUnderPrediction
import com.example.data.model.PlayerStat
import com.example.data.model.StandingRow
import com.example.data.model.TeamMatchStats
import com.example.data.model.XgPrediction
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.round

object PredictionEngine {

    fun computePrediction(
        summary: MatchSummary,
        homeStats: TeamMatchStats,
        awayStats: TeamMatchStats,
        h2hLast5: List<H2HMatch>,
        homeStanding: StandingRow?,
        awayStanding: StandingRow?,
        allPlayers: List<PlayerStat>
    ): MatchPrediction {
        val league = LeagueCatalog.getLeague(summary.leagueSlug)
        val leagueAvgTeamGoals = (league.avgGoalsPerGame / 2.0).coerceIn(0.95, 1.85)
        val homeAdvantage = 1.14

        // Attack & defense strength from standings + recent form schedules
        val homeAttackStand = homeStanding?.takeIf { it.played >= 3 }
            ?.let { (it.goalsFor.toDouble() / it.played) / leagueAvgTeamGoals }
        val homeDefStand = homeStanding?.takeIf { it.played >= 3 }
            ?.let { (it.goalsAgainst.toDouble() / it.played) / leagueAvgTeamGoals }
        val awayAttackStand = awayStanding?.takeIf { it.played >= 3 }
            ?.let { (it.goalsFor.toDouble() / it.played) / leagueAvgTeamGoals }
        val awayDefStand = awayStanding?.takeIf { it.played >= 3 }
            ?.let { (it.goalsAgainst.toDouble() / it.played) / leagueAvgTeamGoals }

        val homeAttackForm = (homeStats.goalsForAvg / leagueAvgTeamGoals).coerceIn(0.55, 2.1)
        val homeDefForm = (homeStats.goalsAgainstAvg / leagueAvgTeamGoals).coerceIn(0.50, 2.1)
        val awayAttackForm = (awayStats.goalsForAvg / leagueAvgTeamGoals).coerceIn(0.55, 2.1)
        val awayDefForm = (awayStats.goalsAgainstAvg / leagueAvgTeamGoals).coerceIn(0.50, 2.1)

        val homeAttack = if (homeAttackStand != null) (homeAttackStand * 0.55 + homeAttackForm * 0.45) else homeAttackForm
        val homeDef = if (homeDefStand != null) (homeDefStand * 0.55 + homeDefForm * 0.45) else homeDefForm
        val awayAttack = if (awayAttackStand != null) (awayAttackStand * 0.55 + awayAttackForm * 0.45) else awayAttackForm
        val awayDef = if (awayDefStand != null) (awayDefStand * 0.55 + awayDefForm * 0.45) else awayDefForm

        var homeXg = (leagueAvgTeamGoals * homeAttack * awayDef * homeAdvantage).coerceIn(0.45, 3.65)
        var awayXg = (leagueAvgTeamGoals * awayAttack * homeDef * 0.94).coerceIn(0.35, 3.25)

        // Blend H2H last 5 goal averages if available
        if (h2hLast5.isNotEmpty()) {
            val h2hTotalAvg = h2hLast5.map { it.homeScore + it.awayScore }.average()
            val currentTotal = homeXg + awayXg
            val blendedTotal = currentTotal * 0.78 + h2hTotalAvg * 0.22
            val scale = if (currentTotal > 0.1) blendedTotal / currentTotal else 1.0
            homeXg = (homeXg * scale).coerceIn(0.40, 3.70)
            awayXg = (awayXg * scale).coerceIn(0.30, 3.30)
        }

        // Incorporate live match state & boxscore in real-time
        val currentHomeGoals = if (summary.state != MatchState.PRE) summary.homeTeam.score ?: 0 else 0
        val currentAwayGoals = if (summary.state != MatchState.PRE) summary.awayTeam.score ?: 0 else 0
        val elapsedFrac = when (summary.state) {
            MatchState.PRE -> 0.0
            MatchState.LIVE -> (summary.elapsedMinute.coerceIn(5, 88) / 90.0)
            MatchState.POST -> 1.0
        }
        val remainingFrac = (1.0 - elapsedFrac).coerceAtLeast(0.0)

        val liveHomeXgProxy = if (homeStats.hasLiveBoxscore) {
            (homeStats.shotsOnTarget * 0.29 + (homeStats.totalShots - homeStats.shotsOnTarget).coerceAtLeast(0) * 0.065)
                .coerceAtLeast(currentHomeGoals * 0.45)
        } else 0.0
        val liveAwayXgProxy = if (awayStats.hasLiveBoxscore) {
            (awayStats.shotsOnTarget * 0.29 + (awayStats.totalShots - awayStats.shotsOnTarget).coerceAtLeast(0) * 0.065)
                .coerceAtLeast(currentAwayGoals * 0.45)
        } else 0.0

        val finalHomeXg: Double
        val finalAwayXg: Double
        val remHomeLambda: Double
        val remAwayLambda: Double

        when (summary.state) {
            MatchState.POST -> {
                finalHomeXg = if (homeStats.hasLiveBoxscore) maxOf(liveHomeXgProxy, 0.25) else homeXg
                finalAwayXg = if (awayStats.hasLiveBoxscore) maxOf(liveAwayXgProxy, 0.20) else awayXg
                remHomeLambda = 0.0
                remAwayLambda = 0.0
            }
            MatchState.LIVE -> {
                val paceHome = if (elapsedFrac > 0.15 && homeStats.hasLiveBoxscore) {
                    (liveHomeXgProxy / elapsedFrac) * 0.55 + homeXg * 0.45
                } else homeXg
                val paceAway = if (elapsedFrac > 0.15 && awayStats.hasLiveBoxscore) {
                    (liveAwayXgProxy / elapsedFrac) * 0.55 + awayXg * 0.45
                } else awayXg
                remHomeLambda = (paceHome * remainingFrac).coerceAtLeast(0.05)
                remAwayLambda = (paceAway * remainingFrac).coerceAtLeast(0.05)
                finalHomeXg = (liveHomeXgProxy + remHomeLambda).coerceAtLeast(0.25)
                finalAwayXg = (liveAwayXgProxy + remAwayLambda).coerceAtLeast(0.20)
            }
            MatchState.PRE -> {
                finalHomeXg = homeXg
                finalAwayXg = awayXg
                remHomeLambda = homeXg
                remAwayLambda = awayXg
            }
        }

        // Build exact score matrix (0..7 x 0..7)
        val maxG = 7
        val matrix = Array(maxG + 1) { DoubleArray(maxG + 1) }
        var homeWin = 0.0
        var draw = 0.0
        var awayWin = 0.0
        var btts = 0.0
        val scoreList = mutableListOf<ExactScoreProb>()

        if (summary.state == MatchState.POST) {
            val hs = currentHomeGoals.coerceIn(0, maxG)
            val ascore = currentAwayGoals.coerceIn(0, maxG)
            matrix[hs][ascore] = 1.0
            when {
                hs > ascore -> homeWin = 1.0
                hs == ascore -> draw = 1.0
                else -> awayWin = 1.0
            }
            btts = if (hs > 0 && ascore > 0) 1.0 else 0.0
            scoreList.add(ExactScoreProb("$currentHomeGoals - $currentAwayGoals", 100.0))
        } else {
            var sum = 0.0
            for (hAdd in 0..maxG) {
                val pH = poisson(remHomeLambda, hAdd)
                for (aAdd in 0..maxG) {
                    val pA = poisson(remAwayLambda, aAdd)
                    val totalH = (currentHomeGoals + hAdd).coerceAtMost(maxG)
                    val totalA = (currentAwayGoals + aAdd).coerceAtMost(maxG)
                    val prob = pH * pA
                    matrix[totalH][totalA] += prob
                    sum += prob
                }
            }
            val norm = if (sum > 0.0) sum else 1.0
            for (h in 0..maxG) {
                for (a in 0..maxG) {
                    matrix[h][a] /= norm
                    val p = matrix[h][a]
                    when {
                        h > a -> homeWin += p
                        h == a -> draw += p
                        else -> awayWin += p
                    }
                    if (h > 0 && a > 0) btts += p
                    scoreList.add(ExactScoreProb("$h - $a", round1(p * 100.0)))
                }
            }
        }

        val xgPrediction = XgPrediction(
            homeXg = round2(finalHomeXg),
            awayXg = round2(finalAwayXg),
            totalXg = round2(finalHomeXg + finalAwayXg),
            homeWinPct = round1(homeWin * 100.0),
            drawPct = round1(draw * 100.0),
            awayWinPct = round1(awayWin * 100.0),
            bttsYesPct = round1(btts * 100.0),
            topScores = scoreList.sortedByDescending { it.probabilityPct }.take(3)
        )

        // 2. Over / Under lines
        val ouThresholds = listOf(0.5, 1.5, 2.5, 3.5, 4.5)
        val ouLines = ouThresholds.map { line ->
            var over = 0.0
            for (h in 0..maxG) {
                for (a in 0..maxG) {
                    if (h + a > line) over += matrix[h][a]
                }
            }
            val overPct = round1(over * 100.0)
            OverUnderLine(line = line, overPct = overPct, underPct = round1(100.0 - overPct))
        }
        val line25 = ouLines.firstOrNull { it.line == 2.5 } ?: ouLines[2]
        val recOuLine = if (finalHomeXg + finalAwayXg >= 2.65) 2.5 else if (finalHomeXg + finalAwayXg <= 1.85) 2.5 else 2.5
        val recOuPick = if (line25.overPct >= 50.0) "Over $recOuLine" else "Under $recOuLine"
        val recOuConf = maxOf(line25.overPct, line25.underPct)
        val overUnderPrediction = OverUnderPrediction(
            recommendedLine = recOuLine,
            recommendedPick = recOuPick,
            confidencePct = recOuConf,
            lines = ouLines
        )

        // 3. Asian & European Handicap
        val ahValues = listOf(-1.5, -1.0, -0.75, -0.5, -0.25, 0.0, 0.25, 0.5, 0.75, 1.0, 1.5)
        val asianLines = ahValues.map { hLine ->
            val (hw, push, aw) = evaluateAsianHandicap(matrix, hLine)
            AsianHandicapLine(
                homeLineLabel = formatHandicap(hLine),
                awayLineLabel = formatHandicap(-hLine),
                homeWinPct = round1(hw * 100.0),
                pushPct = round1(push * 100.0),
                awayWinPct = round1(aw * 100.0)
            )
        }
        // Choose most balanced / highest-value Asian handicap line closest to expected goal diff
        val xgDiff = finalHomeXg - finalAwayXg
        val bestAhLine = asianLines.minByOrNull { abs((it.homeLineLabel.toDoubleOrNull() ?: 0.0) + xgDiff) }
            ?: asianLines[5]
        val pickHome = (bestAhLine.homeWinPct >= bestAhLine.awayWinPct)
        val recAhPick = if (pickHome) {
            "${summary.homeTeam.shortName} (${bestAhLine.homeLineLabel})"
        } else {
            "${summary.awayTeam.shortName} (${bestAhLine.awayLineLabel})"
        }
        val recAhConf = maxOf(bestAhLine.homeWinPct, bestAhLine.awayWinPct)

        // European Handicap (3-way integer handicap)
        val euroInt = when {
            xgDiff >= 1.1 -> -1
            xgDiff <= -0.9 -> 1
            xgDiff >= 0.35 -> -1
            xgDiff <= -0.35 -> 1
            else -> -1
        }
        val euroLabel = when (euroInt) {
            -1 -> "0 : 1"
            1 -> "1 : 0"
            else -> "0 : 0"
        }
        var eHome = 0.0
        var eDraw = 0.0
        var eAway = 0.0
        for (h in 0..maxG) {
            for (a in 0..maxG) {
                val adj = (h + euroInt) - a
                when {
                    adj > 0 -> eHome += matrix[h][a]
                    adj == 0 -> eDraw += matrix[h][a]
                    else -> eAway += matrix[h][a]
                }
            }
        }
        val eH = round1(eHome * 100.0)
        val eD = round1(eDraw * 100.0)
        val eA = round1(eAway * 100.0)
        val ePick = when {
            eH >= eD && eH >= eA -> "${summary.homeTeam.shortName} ($euroLabel)"
            eA >= eH && eA >= eD -> "${summary.awayTeam.shortName} ($euroLabel)"
            else -> "Seri ($euroLabel)"
        }
        val handicapPrediction = HandicapPrediction(
            recommendedAsianPick = recAhPick,
            recommendedAsianConfidence = recAhConf,
            asianLines = asianLines,
            european = EuropeanHandicapPick(
                handicapLabel = euroLabel,
                homePct = eH,
                drawPct = eD,
                awayPct = eA,
                bestPick = ePick
            )
        )

        // 5. Cards (Yellow & Red)
        val baseHomeYellow = (league.avgYellowPerGame * 0.48)
        val baseAwayYellow = (league.avgYellowPerGame * 0.52)
        val closenessFactor = when {
            abs(xgDiff) < 0.45 -> 1.16 // tight match = more tactical fouls
            abs(xgDiff) < 0.90 -> 1.05
            else -> 0.96
        }
        val liveYellowH = if (homeStats.hasLiveBoxscore) homeStats.yellowCards else 0
        val liveYellowA = if (awayStats.hasLiveBoxscore) awayStats.yellowCards else 0
        val liveFoulsTotal = if (homeStats.hasLiveBoxscore && awayStats.hasLiveBoxscore) {
            homeStats.foulsCommitted + awayStats.foulsCommitted
        } else 0
        val liveRedTotal = (if (homeStats.hasLiveBoxscore) homeStats.redCards else 0) +
            (if (awayStats.hasLiveBoxscore) awayStats.redCards else 0)

        val expectedHomeY: Double
        val expectedAwayY: Double
        if (summary.state == MatchState.LIVE && elapsedFrac > 0.12 && homeStats.hasLiveBoxscore) {
            val paceH = (liveYellowH / elapsedFrac) * 0.45 + (baseHomeYellow * closenessFactor) * 0.55
            val paceA = (liveYellowA / elapsedFrac) * 0.45 + (baseAwayYellow * closenessFactor) * 0.55
            expectedHomeY = (liveYellowH + paceH * remainingFrac).coerceIn(0.6, 5.5)
            expectedAwayY = (liveYellowA + paceA * remainingFrac).coerceIn(0.6, 5.5)
        } else if (summary.state == MatchState.POST && homeStats.hasLiveBoxscore) {
            expectedHomeY = liveYellowH.toDouble()
            expectedAwayY = liveYellowA.toDouble()
        } else {
            expectedHomeY = (baseHomeYellow * closenessFactor * (0.9 + (homeStats.foulsAvg / 12.0) * 0.1)).coerceIn(0.8, 4.2)
            expectedAwayY = (baseAwayYellow * closenessFactor * (0.9 + (awayStats.foulsAvg / 12.0) * 0.1)).coerceIn(0.9, 4.5)
        }

        val totalYellow = (expectedHomeY + expectedAwayY).coerceAtLeast(0.5)
        val expectedRed = (
            if (summary.state != MatchState.PRE && liveRedTotal > 0) liveRedTotal.toDouble()
            else (league.physicalityFactor * closenessFactor * 0.14 + (totalYellow - 4.0).coerceAtLeast(0.0) * 0.04)
        ).coerceIn(0.06, 1.4)
        val redProbPct = round1(((1.0 - exp(-expectedRed)) * 100.0).coerceIn(6.0, 99.0))
        val cOver35 = round1(poissonOver(totalYellow, 3.5) * 100.0)
        val cOver45 = round1(poissonOver(totalYellow, 4.5) * 100.0)
        val cOver55 = round1(poissonOver(totalYellow, 5.5) * 100.0)
        val disciplineLabel = when {
            totalYellow >= 5.2 -> "Tinggi (Laga Panas)"
            totalYellow >= 4.0 -> "Sedang-Tinggi"
            totalYellow >= 3.1 -> "Sedang"
            else -> "Disiplin Baik"
        }
        val cardRec = if (cOver45 >= 52.0) "Over 4.5 Kartu" else if (cOver35 >= 58.0) "Over 3.5 Kartu" else "Under 4.5 Kartu"
        val riskPlayers = allPlayers
            .sortedByDescending { it.yellowCards * 4 + it.redCards * 10 + it.foulsCommitted * 2 + if (it.positionAbbr.contains("D") || it.positionAbbr.contains("M")) 1 else 0 }
            .take(4)
            .map { p ->
                val tag = if (p.yellowCards > 0 || p.foulsCommitted > 0) {
                    "${p.name} (${p.yellowCards}K, ${p.foulsCommitted}P)"
                } else {
                    "${p.name} (${p.positionAbbr})"
                }
                tag
            }

        val cardsPrediction = CardsPrediction(
            homeExpectedYellow = round1(expectedHomeY),
            awayExpectedYellow = round1(expectedAwayY),
            totalExpectedYellow = round1(totalYellow),
            expectedRedTotal = round2(expectedRed),
            redCardProbPct = redProbPct,
            over35Pct = cOver35,
            over45Pct = cOver45,
            over55Pct = cOver55,
            disciplineLabel = disciplineLabel,
            recommendedPick = cardRec,
            riskPlayers = riskPlayers
        )

        // 4. Medical Team Entering Pitch (Tim Medis Masuk Lapangan)
        val foulIntensity = if (summary.state == MatchState.LIVE && elapsedFrac > 0.12 && liveFoulsTotal > 0) {
            (liveFoulsTotal / elapsedFrac) / 23.0
        } else {
            ((homeStats.foulsAvg + awayStats.foulsAvg) / 23.0) * league.physicalityFactor
        }
        val expectedMedical = (
            1.65 * league.physicalityFactor * closenessFactor *
                foulIntensity.coerceIn(0.75, 1.55) *
                (0.85 + (totalYellow / 4.2) * 0.25)
        ).coerceIn(0.9, 5.2)

        val probMed1 = round1(((1.0 - exp(-expectedMedical)) * 100.0).coerceIn(45.0, 99.0))
        val probMed2 = round1((poissonOver(expectedMedical, 1.5) * 100.0).coerceIn(18.0, 95.0))
        val probMed3 = round1((poissonOver(expectedMedical, 2.5) * 100.0).coerceIn(6.0, 86.0))
        val medRisk = when {
            expectedMedical >= 3.1 -> "Sangat Tinggi"
            expectedMedical >= 2.4 -> "Tinggi"
            expectedMedical >= 1.7 -> "Sedang"
            else -> "Rendah"
        }
        val medFactors = buildList {
            if (league.physicalityFactor >= 1.15) add("Intensitas fisik ${league.name} tergolong tinggi")
            if (abs(xgDiff) < 0.5) add("Duel seimbang meningkatkan risiko benturan & taktik ulur waktu")
            if (totalYellow >= 4.4) add("Proyeksi kartu tinggi (${round1(totalYellow)}) memicu lebih banyak pelanggaran keras")
            if (summary.state == MatchState.LIVE && liveFoulsTotal >= 12) add("Terjadi $liveFoulsTotal pelanggaran sejauh ini (laga live)")
            if (isEmpty()) add("Tempo pertandingan relatif terkendali dengan risiko cedera sedang")
        }
        val medicalPrediction = MedicalEntryPrediction(
            expectedEntries = round1(expectedMedical),
            probAtLeastOne = probMed1,
            probTwoPlus = probMed2,
            probThreePlus = probMed3,
            riskLevel = medRisk,
            keyFactors = medFactors
        )

        // 6. Corners
        val possShareHome = if (homeStats.hasLiveBoxscore) (homeStats.possessionPct / 100.0).coerceIn(0.32, 0.72) else 0.53
        val liveCornH = if (homeStats.hasLiveBoxscore) homeStats.wonCorners else 0
        val liveCornA = if (awayStats.hasLiveBoxscore) awayStats.wonCorners else 0
        val baseTotalCorners = league.avgCornersPerGame * (0.88 + (finalHomeXg + finalAwayXg) / 14.0)
        val expCornH: Double
        val expCornA: Double
        when {
            summary.state == MatchState.POST && homeStats.hasLiveBoxscore -> {
                expCornH = liveCornH.toDouble()
                expCornA = liveCornA.toDouble()
            }
            summary.state == MatchState.LIVE && elapsedFrac > 0.12 && homeStats.hasLiveBoxscore -> {
                val paceH = (liveCornH / elapsedFrac) * 0.5 + (baseTotalCorners * possShareHome) * 0.5
                val paceA = (liveCornA / elapsedFrac) * 0.5 + (baseTotalCorners * (1.0 - possShareHome)) * 0.5
                expCornH = (liveCornH + paceH * remainingFrac).coerceIn(1.0, 14.0)
                expCornA = (liveCornA + paceA * remainingFrac).coerceIn(1.0, 14.0)
            }
            else -> {
                val hRatio = (possShareHome * 0.55 + (homeAttack / (homeAttack + awayAttack)) * 0.45).coerceIn(0.35, 0.68)
                expCornH = (baseTotalCorners * hRatio).coerceIn(2.6, 8.8)
                expCornA = (baseTotalCorners * (1.0 - hRatio)).coerceIn(2.2, 8.0)
            }
        }
        val totalCorn = (expCornH + expCornA).coerceAtLeast(1.0)
        val c85 = round1(poissonOver(totalCorn, 8.5) * 100.0)
        val c95 = round1(poissonOver(totalCorn, 9.5) * 100.0)
        val c105 = round1(poissonOver(totalCorn, 10.5) * 100.0)
        val c115 = round1(poissonOver(totalCorn, 11.5) * 100.0)
        val cornerRec = when {
            c105 >= 54.0 -> "Over 10.5 Corner"
            c95 >= 52.0 -> "Over 9.5 Corner"
            else -> "Under 9.5 Corner"
        }
        val cornerPrediction = CornerPrediction(
            homeExpectedCorners = round1(expCornH),
            awayExpectedCorners = round1(expCornA),
            totalExpectedCorners = round1(totalCorn),
            over85Pct = c85,
            over95Pct = c95,
            over105Pct = c105,
            over115Pct = c115,
            recommendedPick = cornerRec
        )

        val sources = buildList {
            if (homeStats.hasLiveBoxscore) add("Statistik Live")
            if (h2hLast5.isNotEmpty()) add("H2H (${h2hLast5.size})")
            if (homeStanding != null || awayStanding != null) add("Klasemen")
            if (homeStats.recentMatchesCount > 0 || awayStats.recentMatchesCount > 0) add("Form Terkini")
            if (isEmpty()) add("Baseline ${league.name}")
        }.joinToString(" • ")

        return MatchPrediction(
            xg = xgPrediction,
            overUnder = overUnderPrediction,
            handicap = handicapPrediction,
            medical = medicalPrediction,
            cards = cardsPrediction,
            corners = cornerPrediction,
            dataSourceSummary = sources
        )
    }

    private fun evaluateAsianHandicap(matrix: Array<DoubleArray>, line: Double): Triple<Double, Double, Double> {
        // Split quarter lines into average of two adjacent half/full lines
        val remainder = abs(line * 4.0) % 2.0
        if (abs(remainder - 1.0) < 0.01) {
            val l1 = line - 0.25
            val l2 = line + 0.25
            val (w1, p1, a1) = evaluateSingleAh(matrix, l1)
            val (w2, p2, a2) = evaluateSingleAh(matrix, l2)
            return Triple((w1 + w2) / 2.0, (p1 + p2) / 2.0, (a1 + a2) / 2.0)
        }
        return evaluateSingleAh(matrix, line)
    }

    private fun evaluateSingleAh(matrix: Array<DoubleArray>, line: Double): Triple<Double, Double, Double> {
        var win = 0.0
        var push = 0.0
        var lose = 0.0
        for (h in matrix.indices) {
            for (a in matrix[h].indices) {
                val adj = (h + line) - a
                when {
                    adj > 0.001 -> win += matrix[h][a]
                    adj < -0.001 -> lose += matrix[h][a]
                    else -> push += matrix[h][a]
                }
            }
        }
        return Triple(win, push, lose)
    }

    private fun formatHandicap(v: Double): String = when {
        v == 0.0 -> "0.0"
        v > 0 -> "+$v"
        else -> "$v"
    }

    private fun poisson(lambda: Double, k: Int): Double {
        if (lambda <= 0.0) return if (k == 0) 1.0 else 0.0
        var fact = 1.0
        for (i in 2..k) fact *= i.toDouble()
        return (exp(-lambda) * lambda.pow(k)) / fact
    }

    private fun poissonOver(lambda: Double, threshold: Double): Double {
        val maxK = kotlin.math.floor(threshold).toInt()
        var cdf = 0.0
        for (k in 0..maxK) cdf += poisson(lambda, k)
        return (1.0 - cdf).coerceIn(0.0, 1.0)
    }

    private fun round1(v: Double): Double = round(v * 10.0) / 10.0
    private fun round2(v: Double): Double = round(v * 100.0) / 100.0
}
