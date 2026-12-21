package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sports
import androidx.compose.material.icons.rounded.Stadium
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.H2HMatch
import com.example.data.model.MatchDetail
import com.example.data.model.MatchState
import com.example.data.model.PlayerStat
import com.example.ui.components.LivePulseDot
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.StatCompareBar
import com.example.ui.components.TeamCrest
import com.example.ui.theme.AmberCard
import com.example.ui.theme.CrimsonLive
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PitchObsidian
import com.example.ui.theme.ScoreNumberStyle
import com.example.ui.theme.SkyAway
import com.example.ui.theme.TurfEmerald
import com.example.ui.viewmodel.MatchDetailUiState
import com.example.ui.viewmodel.MatchDetailViewModel

@Composable
fun MatchDetailScreen(
    viewModel: MatchDetailViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isSaved by viewModel.isSaved.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }
    var playerSide by remember { mutableIntStateOf(0) } // 0 = Home, 1 = Away

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        when (val s = uiState) {
            is MatchDetailUiState.Loading -> {
                SimpleDetailTopBar(
                    title = "Memuat Prediksi…",
                    isSaved = isSaved,
                    onBack = onBack,
                    onRefresh = { viewModel.loadDetail() },
                    onToggleSave = {}
                )
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = TurfEmerald)
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Menghitung xG, O/U, Handicap, Medis, Kartu, Corner & H2H…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 32.dp)
                        )
                    }
                }
            }

            is MatchDetailUiState.Error -> {
                SimpleDetailTopBar(
                    title = "Detail Pertandingan",
                    isSaved = isSaved,
                    onBack = onBack,
                    onRefresh = { viewModel.loadDetail() },
                    onToggleSave = {}
                )
                ErrorStateCard(
                    message = s.message,
                    onRetry = { viewModel.loadDetail() }
                )
            }

            is MatchDetailUiState.Success -> {
                val detail = s.detail
                MatchHeaderHero(
                    detail = detail,
                    isSaved = isSaved,
                    onBack = onBack,
                    onRefresh = { viewModel.loadDetail() },
                    onToggleSave = { viewModel.toggleBookmark() }
                )

                PrimaryTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = TurfEmerald
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Prediksi", maxLines = 1) },
                        modifier = Modifier.testTag("detail_tab_prediction")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("H2H (5)", maxLines = 1) },
                        modifier = Modifier.testTag("detail_tab_h2h")
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Stat Tim", maxLines = 1) },
                        modifier = Modifier.testTag("detail_tab_stats")
                    )
                    Tab(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        text = { Text("Pemain", maxLines = 1) },
                        modifier = Modifier.testTag("detail_tab_players")
                    )
                }

                when (selectedTab) {
                    0 -> PredictionTabContent(detail)
                    1 -> H2HTabContent(detail)
                    2 -> TeamStatsTabContent(detail)
                    3 -> PlayersTabContent(
                        detail = detail,
                        selectedSide = playerSide,
                        onSelectSide = { playerSide = it }
                    )
                }
            }
        }
    }
}

@Composable
private fun SimpleDetailTopBar(
    title: String,
    isSaved: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onToggleSave: () -> Unit
) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            IconButton(onClick = onRefresh) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Segarkan")
            }
            IconButton(onClick = onToggleSave) {
                Icon(
                    imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = if (isSaved) "Tersimpan" else "Simpan prediksi"
                )
            }
        }
    }
}

@Composable
private fun MatchHeaderHero(
    detail: MatchDetail,
    isSaved: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onToggleSave: () -> Unit
) {
    val m = detail.summary
    val isLive = m.state == MatchState.LIVE
    val showScore = m.state != MatchState.PRE

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(216.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_pitch_header),
            contentDescription = "Latar lapangan taktik",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            PitchObsidian.copy(alpha = 0.72f),
                            PitchObsidian.copy(alpha = 0.55f),
                            PitchObsidian.copy(alpha = 0.94f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Nav Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Kembali",
                        tint = Color.White
                    )
                }
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = m.leagueName,
                        style = MaterialTheme.typography.titleSmall.copy(color = Color.White, fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = m.dateDisplay,
                        style = MaterialTheme.typography.labelSmall.copy(color = Color.White.copy(alpha = 0.75f))
                    )
                }
                IconButton(onClick = onRefresh, modifier = Modifier.testTag("detail_refresh_button")) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Segarkan statistik", tint = Color.White)
                }
                IconButton(onClick = onToggleSave, modifier = Modifier.testTag("detail_bookmark_button")) {
                    Icon(
                        imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = if (isSaved) "Hapus dari tersimpan" else "Simpan prediksi",
                        tint = if (isSaved) TurfEmerald else Color.White
                    )
                }
            }

            // Scoreboard Center
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Home
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TeamCrest(m.homeTeam.name, m.homeTeam.abbreviation, m.homeTeam.logoUrl, size = 48.dp, accentColor = TurfEmerald)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = m.homeTeam.shortName,
                        style = MaterialTheme.typography.titleSmall.copy(color = Color.White, fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    if (detail.homeStanding != null) {
                        Text(
                            text = "Rank #${detail.homeStanding.rank} • ${detail.homeStanding.points} pts",
                            style = MaterialTheme.typography.labelSmall.copy(color = TurfEmerald)
                        )
                    }
                }

                // Center Score / Time
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    if (isLive) {
                        Surface(
                            color = CrimsonLive.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            ) {
                                LivePulseDot()
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = m.statusLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    Text(
                        text = if (showScore) "${m.homeTeam.score ?: 0} - ${m.awayTeam.score ?: 0}" else m.kickoffTimeDisplay,
                        style = ScoreNumberStyle.copy(color = Color.White)
                    )
                    Text(
                        text = if (showScore) (if (isLive) "Live Score" else "Full Time") else "WIB",
                        style = MaterialTheme.typography.labelSmall.copy(color = Color.White.copy(alpha = 0.72f))
                    )
                }

                // Away
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TeamCrest(m.awayTeam.name, m.awayTeam.abbreviation, m.awayTeam.logoUrl, size = 48.dp, accentColor = SkyAway)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = m.awayTeam.shortName,
                        style = MaterialTheme.typography.titleSmall.copy(color = Color.White, fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    if (detail.awayStanding != null) {
                        Text(
                            text = "Rank #${detail.awayStanding.rank} • ${detail.awayStanding.points} pts",
                            style = MaterialTheme.typography.labelSmall.copy(color = SkyAway)
                        )
                    }
                }
            }

            // Venue / Referee / Data Source Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Stadium,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.65f),
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                val metaText = buildList {
                    if (detail.venue.isNotBlank()) add(detail.venue)
                    if (detail.referee.isNotBlank()) add("Wasit: ${detail.referee}")
                    add(detail.prediction.dataSourceSummary)
                }.joinToString(" • ")
                Text(
                    text = metaText,
                    style = MaterialTheme.typography.labelSmall.copy(color = Color.White.copy(alpha = 0.75f)),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PredictionTabContent(detail: MatchDetail) {
    val home = detail.summary.homeTeam.shortName
    val away = detail.summary.awayTeam.shortName
    val pred = detail.prediction

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { TopRecommendationsCard(picks = pred.topPicks) }
        item { XgPredictionCard(homeName = home, awayName = away, xg = pred.xg) }
        item { OverUnderPredictionCard(ou = pred.overUnder) }
        item { HandicapPredictionCard(homeName = home, awayName = away, handicap = pred.handicap) }
        item { MedicalPredictionCard(medical = pred.medical) }
        item { CardsPredictionCard(cards = pred.cards) }
        item { CornerPredictionCard(corners = pred.corners) }
        item { SpecialMarketsCard(homeName = home, awayName = away, specials = pred.specials) }
        item { AiInsightCard(insight = detail.aiInsight) }
        item {
            Text(
                text = "Catatan: Prediksi bersifat analisis statistik & probabilistik berbasis data real-time, bukan jaminan hasil.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun H2HTabContent(detail: MatchDetail) {
    val h2h = detail.h2hLast5
    val homeWins = h2h.count { it.resultTag == "H" }
    val draws = h2h.count { it.resultTag == "D" }
    val awayWins = h2h.count { it.resultTag == "A" }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            AnalyticsCard {
                SectionHeaderRow(
                    icon = Icons.Rounded.History,
                    title = "Head to Head (5 Laga Terakhir)",
                    badgeText = "${h2h.size} Laga",
                    accentColor = TurfEmerald
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (h2h.isEmpty()) {
                    Text(
                        text = "Riwayat pertemuan head-to-head belum tersedia dari server untuk pasangan tim ini.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        H2HSummaryBox(detail.summary.homeTeam.shortName.take(10), "$homeWins Menang", TurfEmerald, Modifier.weight(1f))
                        H2HSummaryBox("Seri", "$draws Laga", AmberCard, Modifier.weight(1f))
                        H2HSummaryBox(detail.summary.awayTeam.shortName.take(10), "$awayWins Menang", SkyAway, Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    h2h.forEach { g ->
                        H2HMatchRow(g)
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }

        if (detail.homeRecentForm.isNotEmpty()) {
            item {
                AnalyticsCard {
                    SectionHeaderRow(
                        icon = Icons.Rounded.Sports,
                        title = "5 Laga Terakhir ${detail.summary.homeTeam.shortName}",
                        accentColor = TurfEmerald
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    detail.homeRecentForm.forEach { g ->
                        H2HMatchRow(g, showWdlTag = true)
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }

        if (detail.awayRecentForm.isNotEmpty()) {
            item {
                AnalyticsCard {
                    SectionHeaderRow(
                        icon = Icons.Rounded.Sports,
                        title = "5 Laga Terakhir ${detail.summary.awayTeam.shortName}",
                        accentColor = SkyAway
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    detail.awayRecentForm.forEach { g ->
                        H2HMatchRow(g, showWdlTag = true)
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun H2HSummaryBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(0.75.dp, color.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Text(value, style = MaterialTheme.typography.titleSmall.copy(color = color, fontWeight = FontWeight.Bold), maxLines = 1)
        }
    }
}

@Composable
private fun H2HMatchRow(match: H2HMatch, showWdlTag: Boolean = false) {
    val badgeColor = when (match.resultTag) {
        "W", "H" -> TurfEmerald
        "D" -> AmberCard
        "L", "A" -> CrimsonLive
        else -> SkyAway
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.width(68.dp)) {
            Text(match.dateDisplay, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(match.leagueName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(
            text = match.homeTeamName,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Text(
                text = "${match.homeScore} - ${match.awayScore}",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
        Text(
            text = match.awayTeamName,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (showWdlTag) {
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(badgeColor.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = match.resultTag,
                    style = MaterialTheme.typography.labelSmall.copy(color = badgeColor, fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun TeamStatsTabContent(detail: MatchDetail) {
    val h = detail.homeStats
    val a = detail.awayStats

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            AnalyticsCard {
                SectionHeaderRow(
                    icon = Icons.Rounded.QueryStats,
                    title = if (h.hasLiveBoxscore) "Statistik Real-Time Laga" else "Performa & Rata-rata Tim",
                    badgeText = if (h.hasLiveBoxscore) "LIVE BOX" else "MUSIM",
                    accentColor = TurfEmerald
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(detail.summary.homeTeam.shortName, style = MaterialTheme.typography.titleSmall.copy(color = TurfEmerald, fontWeight = FontWeight.Bold))
                    Text(detail.summary.awayTeam.shortName, style = MaterialTheme.typography.titleSmall.copy(color = SkyAway, fontWeight = FontWeight.Bold))
                }
                Spacer(modifier = Modifier.height(14.dp))

                if (h.hasLiveBoxscore || a.hasLiveBoxscore) {
                    StatCompareBar("Penguasaan Bola", "${h.possessionPct.toInt()}%", "${a.possessionPct.toInt()}%", h.possessionPct, a.possessionPct)
                    Spacer(modifier = Modifier.height(12.dp))
                    StatCompareBar("Total Tembakan", "${h.totalShots}", "${a.totalShots}", h.totalShots.toDouble(), a.totalShots.toDouble())
                    Spacer(modifier = Modifier.height(12.dp))
                    StatCompareBar("Tepat Sasaran", "${h.shotsOnTarget}", "${a.shotsOnTarget}", h.shotsOnTarget.toDouble(), a.shotsOnTarget.toDouble())
                    Spacer(modifier = Modifier.height(12.dp))
                    StatCompareBar("Corner", "${h.wonCorners}", "${a.wonCorners}", h.wonCorners.toDouble(), a.wonCorners.toDouble())
                    Spacer(modifier = Modifier.height(12.dp))
                    StatCompareBar("Pelanggaran", "${h.foulsCommitted}", "${a.foulsCommitted}", h.foulsCommitted.toDouble(), a.foulsCommitted.toDouble(), AmberCard, AmberCard.copy(alpha = 0.7f))
                    Spacer(modifier = Modifier.height(12.dp))
                    StatCompareBar("Kartu Kuning", "${h.yellowCards}", "${a.yellowCards}", h.yellowCards.toDouble(), a.yellowCards.toDouble(), AmberCard, AmberCard.copy(alpha = 0.7f))
                    Spacer(modifier = Modifier.height(12.dp))
                    StatCompareBar("Kartu Merah", "${h.redCards}", "${a.redCards}", h.redCards.toDouble(), a.redCards.toDouble(), CrimsonLive, CrimsonLive.copy(alpha = 0.7f))
                    Spacer(modifier = Modifier.height(12.dp))
                    StatCompareBar("Penyelamatan", "${h.saves}", "${a.saves}", h.saves.toDouble(), a.saves.toDouble())
                    Spacer(modifier = Modifier.height(12.dp))
                    StatCompareBar("Offside", "${h.offsides}", "${a.offsides}", h.offsides.toDouble(), a.offsides.toDouble())
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(14.dp))
                }

                StatCompareBar("Rata-rata Gol/Laga", String.format("%.2f", h.goalsForAvg), String.format("%.2f", a.goalsForAvg), h.goalsForAvg, a.goalsForAvg)
                Spacer(modifier = Modifier.height(12.dp))
                StatCompareBar("Kebobolan/Laga", String.format("%.2f", h.goalsAgainstAvg), String.format("%.2f", a.goalsAgainstAvg), h.goalsAgainstAvg, a.goalsAgainstAvg, CrimsonLive, AmberCard)
                Spacer(modifier = Modifier.height(12.dp))
                StatCompareBar("Rasio Menang", "${h.winRatePct.toInt()}%", "${a.winRatePct.toInt()}%", h.winRatePct, a.winRatePct)
            }
        }
    }
}

@Composable
private fun PlayersTabContent(
    detail: MatchDetail,
    selectedSide: Int,
    onSelectSide: (Int) -> Unit
) {
    val players = if (selectedSide == 0) detail.homePlayers else detail.awayPlayers

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedSide == 0,
                    onClick = { onSelectSide(0) },
                    label = { Text(detail.summary.homeTeam.shortName) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = TurfEmerald.copy(alpha = 0.2f),
                        selectedLabelColor = TurfEmerald
                    )
                )
                FilterChip(
                    selected = selectedSide == 1,
                    onClick = { onSelectSide(1) },
                    label = { Text(detail.summary.awayTeam.shortName) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SkyAway.copy(alpha = 0.2f),
                        selectedLabelColor = SkyAway
                    )
                )
            }
        }

        if (players.isEmpty()) {
            item {
                AnalyticsCard {
                    Text(
                        text = "Daftar pemain dan statistik real-time belum dirilis oleh sumber data untuk pertandingan ini.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(players, key = { "${it.isHome}_${it.id}_${it.name}" }) { player ->
                PlayerStatCard(player = player, accent = if (selectedSide == 0) TurfEmerald else SkyAway)
            }
        }
    }
}

@Composable
private fun PlayerStatCard(player: PlayerStat, accent: Color) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center
            ) {
                if (!player.photoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = player.photoUrl,
                        contentDescription = player.name,
                        modifier = Modifier.size(42.dp).clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (player.jersey.isNotBlank()) {
                        Text(
                            text = "#${player.jersey}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = accent,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = player.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = buildList {
                        add(player.position)
                        if (player.starter) add("Starter")
                        if (player.note.isNotBlank()) add(player.note)
                    }.joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (player.goals > 0 || player.assists > 0 || player.shots > 0 || player.foulsCommitted > 0 || player.yellowCards > 0 || player.redCards > 0 || player.saves > 0) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (player.goals > 0) PlayerTag("${player.goals}G", TurfEmerald)
                        if (player.assists > 0) PlayerTag("${player.assists}A", SkyAway)
                        if (player.shots > 0) PlayerTag("${player.shots} Shoot", TurfEmerald)
                        if (player.saves > 0) PlayerTag("${player.saves} Save", SkyAway)
                        if (player.foulsCommitted > 0) PlayerTag("${player.foulsCommitted} Plg", AmberCard)
                        if (player.yellowCards > 0) PlayerTag("${player.yellowCards}K", AmberCard)
                        if (player.redCards > 0) PlayerTag("${player.redCards}M", CrimsonLive)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerTag(text: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.16f),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(color = color, fontWeight = FontWeight.Bold),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
