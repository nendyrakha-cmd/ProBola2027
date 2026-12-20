package com.example.data.ai

import com.example.data.model.AiTacticalInsight
import com.example.data.model.MatchPrediction
import com.example.data.model.MatchSummary

/**
 * Single abstraction for generative AI tactical analysis.
 * Backed by a clearly labeled placeholder implementation until Firebase AI Logic is enabled.
 */
interface AiPredictionRepository {
    suspend fun generateTacticalInsight(
        summary: MatchSummary,
        prediction: MatchPrediction
    ): AiTacticalInsight
}

class PlaceholderAiPredictionRepository : AiPredictionRepository {
    override suspend fun generateTacticalInsight(
        summary: MatchSummary,
        prediction: MatchPrediction
    ): AiTacticalInsight {
        val home = summary.homeTeam.shortName
        val away = summary.awayTeam.shortName
        val favored = if (prediction.xg.homeXg >= prediction.xg.awayXg) home else away
        val diff = kotlin.math.abs(prediction.xg.homeXg - prediction.xg.awayXg)
        val tempoText = if (prediction.xg.totalXg >= 2.7) "terbuka dan menyerang" else "ketat dan berhati-hati"

        val headline = when {
            diff >= 0.55 -> "$favored unggul signifikan secara statistik"
            else -> "Duel berimbang antara $home dan $away"
        }

        val summaryText = "Berdasarkan model statistik lokal (contoh analisis), laga ini diproyeksikan berjalan $tempoText " +
            "dengan total xG ${prediction.xg.totalXg}. Rekomendasi utama mengarah pada ${prediction.overUnder.recommendedPick} " +
            "serta handicap ${prediction.handicap.recommendedAsianPick}. Risiko tim medis masuk lapangan berada di level " +
            "${prediction.medical.riskLevel} (estimasi ${prediction.medical.expectedEntries} kali)."

        val signals = listOf(
            "BTTS (kedua tim cetak gol): ${prediction.xg.bttsYesPct}%",
            "Disiplin kartu: ${prediction.cards.disciplineLabel} (${prediction.cards.totalExpectedYellow} kuning)",
            "Proyeksi tendangan sudut: ${prediction.corners.totalExpectedCorners} (${prediction.corners.recommendedPick})"
        )

        return AiTacticalInsight(
            headline = headline,
            tacticalSummary = summaryText,
            keySignals = signals,
            isPlaceholder = true,
            notice = "Analisis AI memerlukan Firebase. Saat ini menampilkan ringkasan contoh berbasis model statistik lokal."
        )
    }
}
