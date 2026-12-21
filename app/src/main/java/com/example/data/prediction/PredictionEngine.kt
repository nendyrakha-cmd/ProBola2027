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
import com.example.data.model.PickRiskTier
import com.example.data.model.PlayerStat
import com.example.data.model.RecommendedPick
import com.example.data.model.SpecialMarketsPrediction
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
        var csHome = 0.0
        var csAway = 0.0
        var goals01 = 0.0
        var goals23 = 0.0
        var goals4p = 0.0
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
            csHome = if (ascore == 0) 1.0 else 0.0
            csAway = if (hs == 0) 1.0 else 0.0
            when {
                hs + ascore <= 1 -> goals01 = 1.0
                hs + ascore <= 3 -> goals23 = 1.0
                else -> goals4p = 1.0
            }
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
                    if (a == 0) csHome += p
                    if (h == 0) csAway += p
                    when {
                        h + a <= 1 -> goals01 += p
                        h + a <= 3 -> goals23 += p
                        else -> goals4p += p
                    }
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
        val line15 = ouLines.first { it.line == 1.5 }
        val line25 = ouLines.first { it.line == 2.5 }
        val line35 = ouLines.first { it.line == 3.5 }
        val recOuPick = if (line25.overPct >= 50.0) "Over 2.5" else "Under 2.5"
        val recOuConf = maxOf(line25.overPct, line25.underPct)
        val overUnderPrediction = OverUnderPrediction(
            recommendedLine = 2.5,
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

        // Safe Asian Handicap (+0.5 or +1.0 for underdog, 0.0 for favorite)
        val safeAhPickLabel: String
        val safeAhProb: Double
        if (xgDiff >= 0) {
            val line0 = asianLines.firstOrNull { it.homeLineLabel == "0.0" } ?: bestAhLine
            safeAhPickLabel = "${summary.homeTeam.shortName} (0.0 DNB)"
            safeAhProb = round1(line0.homeWinPct + line0.pushPct)
        } else {
            val line05 = asianLines.firstOrNull { it.homeLineLabel == "-0.5" } ?: bestAhLine
            safeAhPickLabel = "${summary.awayTeam.shortName} (+0.5)"
            safeAhProb = line05.awayWinPct
        }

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
            abs(xgDiff) < 0.45 -> 1.16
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
        val cardRecPct = when (cardRec) {
            "Over 4.5 Kartu" -> cOver45
            "Over 3.5 Kartu" -> cOver35
            else -> round1(100.0 - cOver45)
        }
        val riskPlayers = allPlayers
            .sortedByDescending { it.yellowCards * 4 + it.redCards * 10 + it.foulsCommitted * 2 + if (it.positionAbbr.contains("D") || it.positionAbbr.contains("M")) 1 else 0 }
            .take(4)
            .map { p ->
                if (p.yellowCards > 0 || p.foulsCommitted > 0) {
                    "${p.name} (${p.yellowCards}K, ${p.foulsCommitted}P)"
                } else {
                    "${p.name} (${p.positionAbbr})"
                }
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

        // 4. Medical Team Entering Pitch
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
        val cornerRecPct = when (cornerRec) {
            "Over 10.5 Corner" -> c105
            "Over 9.5 Corner" -> c95
            else -> round1(100.0 - c95)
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

        // Special Markets (Double Chance, DNB, Clean Sheet, HT Goals, Goal Bands, Combos)
        val dc1X = round1((homeWin + draw) * 100.0)
        val dcX2 = round1((draw + awayWin) * 100.0)
        val dc12 = round1((homeWin + awayWin) * 100.0)
        val nonDraw = (homeWin + awayWin).coerceAtLeast(0.01)
        val dnbHome = round1((homeWin / nonDraw) * 100.0)
        val dnbAway = round1((awayWin / nonDraw) * 100.0)
        val htLambda = (finalHomeXg + finalAwayXg) * 0.44
        val htOver05 = round1(poissonOver(htLambda, 0.5) * 100.0)
        val htOver15 = round1(poissonOver(htLambda, 1.5) * 100.0)

        val mostCornersTeam = when {
            expCornH - expCornA >= 0.4 -> summary.homeTeam.shortName
            expCornA - expCornH >= 0.4 -> summary.awayTeam.shortName
            else -> "Seimbang"
        }
        val mostCardsTeam = when {
            expectedHomeY - expectedAwayY >= 0.25 -> summary.homeTeam.shortName
            expectedAwayY - expectedHomeY >= 0.25 -> summary.awayTeam.shortName
            else -> "Seimbang"
        }

        // Smart Combo Pick
        var combo1XOver15 = 0.0
        var comboX2Over15 = 0.0
        var comboBttsOver25 = 0.0
        for (h in 0..maxG) {
            for (a in 0..maxG) {
                val p = matrix[h][a]
                if (h >= a && h + a >= 2) combo1XOver15 += p
                if (a >= h && h + a >= 2) comboX2Over15 += p
                if (h > 0 && a > 0 && h + a >= 3) comboBttsOver25 += p
            }
        }
        val comboCandidates = listOf(
            "${summary.homeTeam.shortName}/Seri + Over 1.5" to round1(combo1XOver15 * 100.0),
            "${summary.awayTeam.shortName}/Seri + Over 1.5" to round1(comboX2Over15 * 100.0),
            "BTTS Ya + Over 2.5" to round1(comboBttsOver25 * 100.0)
        ).maxByOrNull { it.second } ?: ("BTTS Ya + Over 2.5" to round1(comboBttsOver25 * 100.0))

        val specials = SpecialMarketsPrediction(
            doubleChance1X = dc1X,
            doubleChanceX2 = dcX2,
            doubleChance12 = dc12,
            dnbHomePct = dnbHome,
            dnbAwayPct = dnbAway,
            cleanSheetHomePct = round1(csHome * 100.0),
            cleanSheetAwayPct = round1(csAway * 100.0),
            firstHalfOver05Pct = htOver05,
            firstHalfOver15Pct = htOver15,
            goals0to1Pct = round1(goals01 * 100.0),
            goals2to3Pct = round1(goals23 * 100.0),
            goals4PlusPct = round1(goals4p * 100.0),
            mostCornersTeam = mostCornersTeam,
            mostCardsTeam = mostCardsTeam,
            comboPickLabel = comboCandidates.first,
            comboPickPct = comboCandidates.second
        )

        // Expanded Top Recommended Picks (12 ranked recommendations across ALL markets!)
        val best1x2Label: String
        val best1x2Pct: Double
        when {
            xgPrediction.homeWinPct >= xgPrediction.awayWinPct && xgPrediction.homeWinPct >= xgPrediction.drawPct -> {
                best1x2Label = "${summary.homeTeam.shortName} Menang"
                best1x2Pct = xgPrediction.homeWinPct
            }
            xgPrediction.awayWinPct >= xgPrediction.homeWinPct && xgPrediction.awayWinPct >= xgPrediction.drawPct -> {
                best1x2Label = "${summary.awayTeam.shortName} Menang"
                best1x2Pct = xgPrediction.awayWinPct
            }
            else -> {
                best1x2Label = "Seri (Draw)"
                best1x2Pct = xgPrediction.drawPct
            }
        }
        val bestDcLabel = if (dc1X >= dcX2) "1X (${summary.homeTeam.shortName}/Seri)" else "X2 (${summary.awayTeam.shortName}/Seri)"
        val bestDcPct = maxOf(dc1X, dcX2)
        val bttsPickLabel = if (xgPrediction.bttsYesPct >= 50.0) "BTTS Ya" else "BTTS Tidak"
        val bttsPickPct = maxOf(xgPrediction.bttsYesPct, round1(100.0 - xgPrediction.bttsYesPct))
        val altOuLabel = if (line15.overPct >= 72.0) "Over 1.5 Gol" else "Under 3.5 Gol"
        val altOuPct = if (line15.overPct >= 72.0) line15.overPct else line35.underPct
        val topScore = xgPrediction.topScores.firstOrNull()

        val topPicks = listOf(
            RecommendedPick(
                id = "dc",
                category = "Peluang Ganda",
                pickLabel = bestDcLabel,
                confidencePct = bestDcPct,
                riskTier = tierFor(bestDcPct),
                rationale = "Melindungi dua hasil sekaligus berdasarkan proyeksi xG ${xgPrediction.homeXg} - ${xgPrediction.awayXg}"
            ),
            RecommendedPick(
                id = "ou_safe",
                category = "Gol Alternatif",
                pickLabel = altOuLabel,
                confidencePct = altOuPct,
                riskTier = tierFor(altOuPct),
                rationale = "Pilihan lebih aman dengan total ekspektasi ${xgPrediction.totalXg} gol"
            ),
            RecommendedPick(
                id = "med",
                category = "Tim Medis",
                pickLabel = "Tim Medis ≥1x Masuk",
                confidencePct = probMed1,
                riskTier = tierFor(probMed1),
                rationale = "Estimasi ${medicalPrediction.expectedEntries}x masuk (risiko ${medicalPrediction.riskLevel})"
            ),
            RecommendedPick(
                id = "ht_ou",
                category = "Babak 1",
                pickLabel = "Babak 1 Over 0.5 Gol",
                confidencePct = htOver05,
                riskTier = tierFor(htOver05),
                rationale = "Laju gol babak pertama diproyeksikan ${round2(htLambda)} gol"
            ),
            RecommendedPick(
                id = "dnb",
                category = "Draw No Bet",
                pickLabel = if (dnbHome >= dnbAway) "DNB ${summary.homeTeam.shortName}" else "DNB ${summary.awayTeam.shortName}",
                confidencePct = maxOf(dnbHome, dnbAway),
                riskTier = tierFor(maxOf(dnbHome, dnbAway)),
                rationale = "Jika berakhir seri, taruhan dikembalikan (tanpa risiko seri)"
            ),
            RecommendedPick(
                id = "ou_main",
                category = "Over / Under",
                pickLabel = recOuPick,
                confidencePct = recOuConf,
                riskTier = tierFor(recOuConf),
                rationale = "Garis utama 2.5 gol selaras dengan tren H2H dan rata-rata liga"
            ),
            RecommendedPick(
                id = "ah_safe",
                category = "Handicap Aman",
                pickLabel = safeAhPickLabel,
                confidencePct = safeAhProb,
                riskTier = tierFor(safeAhProb),
                rationale = "Proteksi handicap Asia pada tim unggulan/underdog"
            ),
            RecommendedPick(
                id = "ah_main",
                category = "Handicap Asia",
                pickLabel = recAhPick,
                confidencePct = recAhConf,
                riskTier = tierFor(recAhConf),
                rationale = "Garis paling seimbang terhadap selisih xG (${round2(xgDiff)})"
            ),
            RecommendedPick(
                id = "cards",
                category = "Kartu",
                pickLabel = cardRec,
                confidencePct = cardRecPct,
                riskTier = tierFor(cardRecPct),
                rationale = "Proyeksi ${cardsPrediction.totalExpectedYellow} kartu kuning • merah ${cardsPrediction.redCardProbPct}%"
            ),
            RecommendedPick(
                id = "corners",
                category = "Corner",
                pickLabel = cornerRec,
                confidencePct = cornerRecPct,
                riskTier = tierFor(cornerRecPct),
                rationale = "Estimasi ${cornerPrediction.totalExpectedCorners} corner (${cornerPrediction.homeExpectedCorners} - ${cornerPrediction.awayExpectedCorners})"
            ),
            RecommendedPick(
                id = "btts",
                category = "BTTS",
                pickLabel = bttsPickLabel,
                confidencePct = bttsPickPct,
                riskTier = tierFor(bttsPickPct),
                rationale = "Berdasarkan kekuatan serang dan clean sheet kedua tim"
            ),
            RecommendedPick(
                id = "combo",
                category = "Kombo Cerdas",
                pickLabel = comboCandidates.first,
                confidencePct = comboCandidates.second,
                riskTier = tierFor(comboCandidates.second),
                rationale = "Gabungan hasil pertandingan dan jumlah gol dalam 1 pilihan"
            ),
            RecommendedPick(
                id = "1x2",
                category = "Hasil 1X2",
                pickLabel = best1x2Label,
                confidencePct = best1x2Pct,
                riskTier = tierFor(best1x2Pct),
                rationale = "Prediksi pemenang utama waktu normal 90 menit"
            ),
            RecommendedPick(
                id = "score",
                category = "Skor Tepat",
                pickLabel = "Skor ${topScore?.score ?: "1 - 1"}",
                confidencePct = topScore?.probabilityPct ?: 12.0,
                riskTier = PickRiskTier.AGRESIF,
                rationale = "Skor tunggal dengan probabilitas Poisson tertinggi"
            )
        ).sortedByDescending { it.confidencePct }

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
            specials = specials,
            topPicks = topPicks,
            dataSourceSummary = sources
        )
    }

    private fun tierFor(pct: Double): PickRiskTier = when {
        pct >= 68.0 -> PickRiskTier.AMAN
        pct >= 52.0 -> PickRiskTier.MENENGAH
        else -> PickRiskTier.AGRESIF
    }

    private fun evaluateAsianHandicap(matrix: Array<DoubleArray>, line: Double): Triple<Double, Double, Double> {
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
