package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AiTacticalInsight
import com.example.data.model.CardsPrediction
import com.example.data.model.CornerPrediction
import com.example.data.model.HandicapPrediction
import com.example.data.model.MedicalEntryPrediction
import com.example.data.model.OverUnderPrediction
import com.example.data.model.PickRiskTier
import com.example.data.model.RecommendedPick
import com.example.data.model.SpecialMarketsPrediction
import com.example.data.model.XgPrediction
import com.example.ui.components.MetricPill
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.StatCompareBar
import com.example.ui.theme.AmberCard
import com.example.ui.theme.CrimsonLive
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MedicalTeal
import com.example.ui.theme.SkyAway
import com.example.ui.theme.StadiumLime
import com.example.ui.theme.TurfEmerald

@Composable
fun TopRecommendationsCard(picks: List<RecommendedPick>) {
    var selectedTier by remember { mutableStateOf<PickRiskTier?>(null) }
    val filtered = remember(picks, selectedTier) {
        if (selectedTier == null) picks else picks.filter { it.riskTier == selectedTier }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, TurfEmerald.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            SectionHeaderRow(
                icon = Icons.Rounded.Bolt,
                title = "Rekomendasi Pilihan (${picks.size})",
                badgeText = "TERBAIK",
                accentColor = TurfEmerald
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Pilihan otomatis terurut dari probabilitas tertinggi hingga nilai tinggi di semua pasar.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))

            // Risk tier filter chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = selectedTier == null,
                        onClick = { selectedTier = null },
                        label = { Text("Semua (${picks.size})", style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TurfEmerald.copy(alpha = 0.22f),
                            selectedLabelColor = TurfEmerald
                        )
                    )
                }
                items(PickRiskTier.entries) { tier ->
                    val count = picks.count { it.riskTier == tier }
                    val accent = tierAccentColor(tier)
                    FilterChip(
                        selected = selectedTier == tier,
                        onClick = { selectedTier = if (selectedTier == tier) null else tier },
                        label = { Text("${tier.label} ($count)", style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent.copy(alpha = 0.22f),
                            selectedLabelColor = accent
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (filtered.isEmpty()) {
                Text(
                    text = "Belum ada rekomendasi di kategori ini untuk pertandingan ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                filtered.forEachIndexed { idx, pick ->
                    val accent = tierAccentColor(pick.riskTier)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f),
                        border = BorderStroke(0.6.dp, accent.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        color = accent.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(5.dp)
                                    ) {
                                        Text(
                                            text = pick.riskTier.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = accent,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = pick.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${idx + 1}. ${pick.pickLabel}",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = pick.rationale,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = accent.copy(alpha = 0.16f),
                                border = BorderStroke(0.75.dp, accent.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "${pick.confidencePct}%",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    ),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun tierAccentColor(tier: PickRiskTier): Color = when (tier) {
    PickRiskTier.AMAN -> TurfEmerald
    PickRiskTier.MENENGAH -> SkyAway
    PickRiskTier.AGRESIF -> AmberCard
}

@Composable
fun SpecialMarketsCard(
    homeName: String,
    awayName: String,
    specials: SpecialMarketsPrediction
) {
    AnalyticsCard {
        SectionHeaderRow(
            icon = Icons.Rounded.Layers,
            title = "Pasar Spesial & Kombo",
            badgeText = "EKSTRA",
            accentColor = StadiumLime
        )
        Spacer(modifier = Modifier.height(12.dp))

        // Smart Combo highlight
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = StadiumLime.copy(alpha = 0.12f),
            border = BorderStroke(0.75.dp, StadiumLime.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kombo Cerdas Utama",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = specials.comboPickLabel,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = StadiumLime
                        )
                    )
                }
                Text(
                    text = "${specials.comboPickPct}%",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = StadiumLime
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Peluang Ganda (Double Chance)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricPill("1X (${homeName.take(6)}/S)", "${specials.doubleChance1X}%", TurfEmerald, Modifier.weight(1f))
            MetricPill("12 (No Seri)", "${specials.doubleChance12}%", StadiumLime, Modifier.weight(1f))
            MetricPill("X2 (${awayName.take(6)}/S)", "${specials.doubleChanceX2}%", SkyAway, Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Draw No Bet & Clean Sheet",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricPill("DNB ${homeName.take(6)}", "${specials.dnbHomePct}%", TurfEmerald, Modifier.weight(1f))
            MetricPill("DNB ${awayName.take(6)}", "${specials.dnbAwayPct}%", SkyAway, Modifier.weight(1f))
            MetricPill("CS ${homeName.take(6)}", "${specials.cleanSheetHomePct}%", MedicalTeal, Modifier.weight(1f))
            MetricPill("CS ${awayName.take(6)}", "${specials.cleanSheetAwayPct}%", MedicalTeal, Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Babak 1 & Rentang Total Gol",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ProbabilityMiniBar("HT O 0.5", specials.firstHalfOver05Pct, TurfEmerald, Modifier.weight(1f))
            ProbabilityMiniBar("HT O 1.5", specials.firstHalfOver15Pct, SkyAway, Modifier.weight(1f))
            ProbabilityMiniBar("0-1 Gol", specials.goals0to1Pct, AmberCard, Modifier.weight(1f))
            ProbabilityMiniBar("2-3 Gol", specials.goals2to3Pct, TurfEmerald, Modifier.weight(1f))
            ProbabilityMiniBar("4+ Gol", specials.goals4PlusPct, CrimsonLive, Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("Corner Terbanyak", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(specials.mostCornersTeam, style = MaterialTheme.typography.titleSmall.copy(color = SkyAway, fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("Kartu Terbanyak", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(specials.mostCardsTeam, style = MaterialTheme.typography.titleSmall.copy(color = AmberCard, fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun XgPredictionCard(
    homeName: String,
    awayName: String,
    xg: XgPrediction
) {
    AnalyticsCard {
        SectionHeaderRow(
            icon = Icons.Rounded.SportsSoccer,
            title = "1. Prediksi xG (Expected Goals)",
            badgeText = "Total ${xg.totalXg}",
            accentColor = TurfEmerald
        )
        Spacer(modifier = Modifier.height(14.dp))
        StatCompareBar(
            label = "xG",
            homeValue = "${xg.homeXg}",
            awayValue = "${xg.awayXg}",
            homeNumeric = xg.homeXg,
            awayNumeric = xg.awayXg,
            homeColor = TurfEmerald,
            awayColor = SkyAway
        )
        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "Probabilitas Hasil (1X2)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(999.dp)),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(xg.homeWinPct.toFloat().coerceAtLeast(2f))
                    .height(10.dp)
                    .background(TurfEmerald)
            )
            Box(
                modifier = Modifier
                    .weight(xg.drawPct.toFloat().coerceAtLeast(2f))
                    .height(10.dp)
                    .background(AmberCard)
            )
            Box(
                modifier = Modifier
                    .weight(xg.awayWinPct.toFloat().coerceAtLeast(2f))
                    .height(10.dp)
                    .background(SkyAway)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricPill(homeName.take(10), "${xg.homeWinPct}%", TurfEmerald, Modifier.weight(1f))
            MetricPill("Seri", "${xg.drawPct}%", AmberCard, Modifier.weight(1f))
            MetricPill(awayName.take(10), "${xg.awayWinPct}%", SkyAway, Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "BTTS (Kedua Tim Cetak Gol)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${xg.bttsYesPct}%",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = JetBrainsMonoFamily,
                    color = StadiumLime
                )
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Skor Paling Mungkin",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            xg.topScores.forEach { s ->
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = s.score,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = "${s.probabilityPct}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = TurfEmerald
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OverUnderPredictionCard(ou: OverUnderPrediction) {
    AnalyticsCard {
        SectionHeaderRow(
            icon = Icons.Rounded.TrendingUp,
            title = "2. Gol Over / Under",
            badgeText = "${ou.recommendedPick} (${ou.confidencePct}%)",
            accentColor = StadiumLime
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Garis", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(48.dp))
            Text("Over %", style = MaterialTheme.typography.labelSmall, color = TurfEmerald, modifier = Modifier.width(56.dp), textAlign = TextAlign.Center)
            Text("Distribusi", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            Text("Under %", style = MaterialTheme.typography.labelSmall, color = SkyAway, modifier = Modifier.width(56.dp), textAlign = TextAlign.End)
        }
        Spacer(modifier = Modifier.height(8.dp))
        ou.lines.forEach { row ->
            val highlight = row.line == 2.5
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (highlight) TurfEmerald.copy(alpha = 0.08f) else Color.Transparent,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${row.line}",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium
                        ),
                        modifier = Modifier.width(48.dp)
                    )
                    Text(
                        text = "${row.overPct}%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = TurfEmerald,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.width(56.dp),
                        textAlign = TextAlign.Center
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 6.dp)
                            .height(7.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(row.overPct.toFloat().coerceAtLeast(2f))
                                .height(7.dp)
                                .background(TurfEmerald)
                        )
                        Box(
                            modifier = Modifier
                                .weight(row.underPct.toFloat().coerceAtLeast(2f))
                                .height(7.dp)
                                .background(SkyAway)
                        )
                    }
                    Text(
                        text = "${row.underPct}%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = SkyAway,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.width(56.dp),
                        textAlign = TextAlign.End
                    )
                }
            }
        }
    }
}

@Composable
fun HandicapPredictionCard(
    homeName: String,
    awayName: String,
    handicap: HandicapPrediction
) {
    AnalyticsCard {
        SectionHeaderRow(
            icon = Icons.Rounded.Balance,
            title = "3. Handicap Asia & Eropa",
            badgeText = "${handicap.recommendedAsianConfidence}%",
            accentColor = SkyAway
        )
        Spacer(modifier = Modifier.height(10.dp))
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = SkyAway.copy(alpha = 0.12f),
            border = BorderStroke(0.75.dp, SkyAway.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Rekomendasi Asia",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = handicap.recommendedAsianPick,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = SkyAway
                    )
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(homeName.take(8), style = MaterialTheme.typography.labelSmall, color = TurfEmerald, modifier = Modifier.weight(1f))
            Text("Garis AH", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(74.dp), textAlign = TextAlign.Center)
            Text(awayName.take(8), style = MaterialTheme.typography.labelSmall, color = SkyAway, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
        }
        Spacer(modifier = Modifier.height(6.dp))
        handicap.asianLines.filter {
            it.homeLineLabel in setOf("-1.5", "-1.0", "-0.75", "-0.5", "0.0", "+0.5", "+0.75", "+1.0", "+1.5")
        }.forEach { line ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${line.homeWinPct}%",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = TurfEmerald
                    ),
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.width(74.dp)
                ) {
                    Text(
                        text = line.homeLineLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
                Text(
                    text = "${line.awayWinPct}%",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = SkyAway
                    ),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.End
                )
            }
            HorizontalDivider(thickness = 0.4.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Handicap Eropa (3-Arah • ${handicap.european.handicapLabel})",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricPill(homeName.take(9), "${handicap.european.homePct}%", TurfEmerald, Modifier.weight(1f))
            MetricPill("Seri", "${handicap.european.drawPct}%", AmberCard, Modifier.weight(1f))
            MetricPill(awayName.take(9), "${handicap.european.awayPct}%", SkyAway, Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Pilihan terbaik: ${handicap.european.bestPick}",
            style = MaterialTheme.typography.bodySmall.copy(color = SkyAway, fontWeight = FontWeight.SemiBold)
        )
    }
}

@Composable
fun MedicalPredictionCard(medical: MedicalEntryPrediction) {
    val badgeColor = when (medical.riskLevel) {
        "Sangat Tinggi" -> CrimsonLive
        "Tinggi" -> AmberCard
        "Sedang" -> MedicalTeal
        else -> TurfEmerald
    }
    AnalyticsCard {
        SectionHeaderRow(
            icon = Icons.Rounded.MedicalServices,
            title = "4. Tim Medis Masuk Lapangan",
            badgeText = medical.riskLevel,
            accentColor = badgeColor
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricPill("Estimasi", "${medical.expectedEntries}x", badgeColor, Modifier.weight(1f))
            MetricPill("Min. 1x", "${medical.probAtLeastOne}%", MedicalTeal, Modifier.weight(1f))
            MetricPill("Min. 2x", "${medical.probTwoPlus}%", AmberCard, Modifier.weight(1f))
            MetricPill("Min. 3x", "${medical.probThreePlus}%", CrimsonLive, Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Faktor Pemicu Utama",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        medical.keyFactors.forEach { f ->
            Row(
                modifier = Modifier.padding(vertical = 3.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .size(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(badgeColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = f,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun CardsPredictionCard(cards: CardsPrediction) {
    AnalyticsCard {
        SectionHeaderRow(
            icon = Icons.Rounded.Style,
            title = "5. Kartu Kuning & Merah",
            badgeText = cards.recommendedPick,
            accentColor = AmberCard
        )
        Spacer(modifier = Modifier.height(12.dp))
        StatCompareBar(
            label = "Proyeksi Kuning",
            homeValue = "${cards.homeExpectedYellow}",
            awayValue = "${cards.awayExpectedYellow}",
            homeNumeric = cards.homeExpectedYellow,
            awayNumeric = cards.awayExpectedYellow,
            homeColor = AmberCard,
            awayColor = AmberCard.copy(alpha = 0.7f)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricPill("Total Kuning", "${cards.totalExpectedYellow}", AmberCard, Modifier.weight(1f))
            MetricPill("Kartu Merah", "${cards.expectedRedTotal}", CrimsonLive, Modifier.weight(1f))
            MetricPill("Peluang Merah", "${cards.redCardProbPct}%", CrimsonLive, Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ProbabilityMiniBar("Over 3.5", cards.over35Pct, AmberCard, Modifier.weight(1f))
            ProbabilityMiniBar("Over 4.5", cards.over45Pct, AmberCard, Modifier.weight(1f))
            ProbabilityMiniBar("Over 5.5", cards.over55Pct, CrimsonLive, Modifier.weight(1f))
        }
        if (cards.riskPlayers.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Pemain Berisiko Kartu / Pelanggaran",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = cards.riskPlayers.joinToString(" • "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun CornerPredictionCard(corners: CornerPrediction) {
    AnalyticsCard {
        SectionHeaderRow(
            icon = Icons.Rounded.Flag,
            title = "6. Prediksi Corner",
            badgeText = corners.recommendedPick,
            accentColor = SkyAway
        )
        Spacer(modifier = Modifier.height(12.dp))
        StatCompareBar(
            label = "Total Ø ${corners.totalExpectedCorners}",
            homeValue = "${corners.homeExpectedCorners}",
            awayValue = "${corners.awayExpectedCorners}",
            homeNumeric = corners.homeExpectedCorners,
            awayNumeric = corners.awayExpectedCorners,
            homeColor = TurfEmerald,
            awayColor = SkyAway
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ProbabilityMiniBar("O 8.5", corners.over85Pct, TurfEmerald, Modifier.weight(1f))
            ProbabilityMiniBar("O 9.5", corners.over95Pct, SkyAway, Modifier.weight(1f))
            ProbabilityMiniBar("O 10.5", corners.over105Pct, SkyAway, Modifier.weight(1f))
            ProbabilityMiniBar("O 11.5", corners.over115Pct, AmberCard, Modifier.weight(1f))
        }
    }
}

@Composable
fun AiInsightCard(insight: AiTacticalInsight) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, StadiumLime.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            SectionHeaderRow(
                icon = Icons.Rounded.AutoAwesome,
                title = "Analisis Taktik AI",
                badgeText = if (insight.isPlaceholder) "CONTOH" else "AI",
                accentColor = StadiumLime
            )
            if (insight.isPlaceholder) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = AmberCard.copy(alpha = 0.14f),
                    border = BorderStroke(0.75.dp, AmberCard.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = AmberCard,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = insight.notice,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = insight.headline,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = insight.tacticalSummary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            insight.keySignals.forEach { sig ->
                Row(
                    modifier = Modifier.padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(StadiumLime)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = sig,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun ProbabilityMiniBar(
    label: String,
    pct: Double,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "$pct%",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    color = color
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
fun AnalyticsCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}
