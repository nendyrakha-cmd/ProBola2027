package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.LeagueCatalog
import com.example.data.model.MatchSummary
import com.example.data.model.StandingRow
import com.example.ui.components.MatchCard
import com.example.ui.components.TeamCrest
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TurfEmerald
import com.example.ui.viewmodel.LeagueDetailUiState
import com.example.ui.viewmodel.LeaguesViewModel

@Composable
fun LeagueDetailScreen(
    leagueSlug: String,
    viewModel: LeaguesViewModel,
    onBack: () -> Unit,
    onMatchClick: (MatchSummary) -> Unit,
    modifier: Modifier = Modifier
) {
    val leagueInfo = remember(leagueSlug) { LeagueCatalog.getLeague(leagueSlug) }
    val state by viewModel.leagueDetailState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(leagueSlug) {
        viewModel.loadLeagueDetail(leagueSlug)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Bar
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("league_detail_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Kembali"
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = leagueInfo.name,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${leagueInfo.country} • Jadwal 7 Hari & Klasemen",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { viewModel.loadLeagueDetail(leagueSlug) },
                    modifier = Modifier.testTag("league_detail_refresh")
                ) {
                    Icon(imageVector = Icons.Rounded.Refresh, contentDescription = "Segarkan liga")
                }
            }
        }

        // Tabs
        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = TurfEmerald
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Jadwal & Hasil") },
                modifier = Modifier.testTag("league_tab_fixtures")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Klasemen") },
                modifier = Modifier.testTag("league_tab_standings")
            )
        }

        when (val s = state) {
            is LeagueDetailUiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = TurfEmerald)
                }
            }
            is LeagueDetailUiState.Error -> {
                ErrorStateCard(
                    message = s.message,
                    onRetry = { viewModel.loadLeagueDetail(leagueSlug) }
                )
            }
            is LeagueDetailUiState.Success -> {
                if (selectedTab == 0) {
                    if (s.fixtures.isEmpty()) {
                        EmptyMatchesCard(
                            title = "Belum Ada Jadwal Aktif",
                            subtitle = "Kompetisi ${s.league.name} sedang jeda atau belum merilis jadwal terbaru.",
                            actionLabel = "Cek Klasemen",
                            onAction = { selectedTab = 1 }
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item(key = "fixtures_summary") {
                                Text(
                                    text = "${s.fixtures.size} pertandingan pekan ini (H-2 s/d H+5)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 2.dp)
                                )
                            }
                            items(s.fixtures, key = { it.eventId }) { match ->
                                MatchCard(match = match, onClick = { onMatchClick(match) })
                            }
                        }
                    }
                } else {
                    if (s.standings.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Klasemen belum tersedia untuk format turnamen ini.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        StandingsTable(rows = s.standings)
                    }
                }
            }
        }
    }
}

@Composable
private fun StandingsTable(rows: List<StandingRow>) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("#", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Tim", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("M", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(26.dp), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("W", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(24.dp), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("D", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(24.dp), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("L", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(24.dp), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("GD", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(32.dp), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("PTS", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.width(34.dp), textAlign = TextAlign.End, color = TurfEmerald)
                }
            }
        }
        items(rows, key = { it.teamId.ifBlank { it.teamName } }) { row ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = row.rank.toString(),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = JetBrainsMonoFamily,
                            color = if (row.rank <= 4) TurfEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.width(24.dp)
                    )
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TeamCrest(
                            name = row.teamName,
                            abbr = row.teamAbbr,
                            logoUrl = row.teamLogoUrl,
                            size = 24.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = row.teamName,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    StatCell(row.played.toString(), 26)
                    StatCell(row.wins.toString(), 24)
                    StatCell(row.draws.toString(), 24)
                    StatCell(row.losses.toString(), 24)
                    StatCell(
                        text = if (row.goalDiff > 0) "+${row.goalDiff}" else row.goalDiff.toString(),
                        widthDp = 32
                    )
                    Text(
                        text = row.points.toString(),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = TurfEmerald
                        ),
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(34.dp)
                    )
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
private fun StatCell(text: String, widthDp: Int) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall.copy(
            fontFamily = JetBrainsMonoFamily,
            fontFeatureSettings = "tnum"
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.width(widthDp.dp)
    )
}
