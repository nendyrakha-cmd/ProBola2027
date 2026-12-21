package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import com.example.R
import com.example.data.model.LeagueRegion
import com.example.data.model.MatchState
import com.example.data.model.MatchSummary
import com.example.ui.components.LivePulseDot
import com.example.ui.components.MatchCard
import com.example.ui.theme.CrimsonLive
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PitchObsidian
import com.example.ui.theme.StadiumLime
import com.example.ui.theme.TurfEmerald
import com.example.ui.viewmodel.DateOption
import com.example.ui.viewmodel.MatchesUiState
import com.example.ui.viewmodel.ScheduleViewModel

@Composable
fun ScheduleScreen(
    viewModel: ScheduleViewModel,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onMatchClick: (MatchSummary) -> Unit,
    onLeagueClick: (String) -> Unit,
    onExploreLeagues: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val selectedRegion by viewModel.selectedRegion.collectAsStateWithLifecycle()
    val liveOnly by viewModel.liveOnly.collectAsStateWithLifecycle()
    val matchQuery by viewModel.matchQuery.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    var showSearch by remember { mutableStateOf(false) }

    val allMatches = (uiState as? MatchesUiState.Success)?.matches.orEmpty()
    val liveCount = remember(allMatches) { allMatches.count { it.state == MatchState.LIVE } }
    val visibleMatches = remember(allMatches, liveOnly, matchQuery) {
        viewModel.filterVisible(allMatches, liveOnly, matchQuery)
    }
    val grouped = remember(visibleMatches) { visibleMatches.groupBy { it.leagueSlug } }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Banner Header
        item(key = "hero") {
            HeroStadiumBanner(
                liveCount = liveCount,
                totalCount = allMatches.size,
                darkTheme = darkTheme,
                isRefreshing = isRefreshing,
                showSearch = showSearch,
                onToggleSearch = {
                    showSearch = !showSearch
                    if (!showSearch) viewModel.setMatchQuery("")
                },
                onToggleTheme = onToggleTheme,
                onRefresh = { viewModel.refresh() }
            )
        }

        if (showSearch) {
            item(key = "search_bar") {
                OutlinedTextField(
                    value = matchQuery,
                    onValueChange = { viewModel.setMatchQuery(it) },
                    placeholder = { Text("Filter cepat nama tim, liga, atau negara…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (matchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setMatchQuery("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Hapus filter")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        focusedBorderColor = TurfEmerald,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("schedule_search_input")
                )
            }
        }

        // Date Selector Strip
        item(key = "dates") {
            DateSelectorRow(
                options = viewModel.dateOptions,
                selected = selectedDate,
                onSelect = { viewModel.selectDate(it) }
            )
        }

        // Region Filter Chips + LIVE Toggle
        item(key = "filters") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item(key = "live_toggle") {
                    FilterChip(
                        selected = liveOnly,
                        onClick = { viewModel.toggleLiveOnly() },
                        modifier = Modifier.testTag("filter_live_chip"),
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                LivePulseDot()
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (liveCount > 0) "LIVE ($liveCount)" else "LIVE",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CrimsonLive.copy(alpha = 0.2f),
                            selectedLabelColor = CrimsonLive
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = liveOnly,
                            selectedBorderColor = CrimsonLive.copy(alpha = 0.7f),
                            borderColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    )
                }
                items(LeagueRegion.entries, key = { it.name }) { region ->
                    val selected = selectedRegion == region
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.selectRegion(region) },
                        modifier = Modifier.testTag("region_chip_${region.name}"),
                        label = {
                            Text(
                                text = region.labelId,
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TurfEmerald.copy(alpha = 0.2f),
                            selectedLabelColor = TurfEmerald
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            selectedBorderColor = TurfEmerald.copy(alpha = 0.65f),
                            borderColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    )
                }
            }
        }

        // Body States
        when (uiState) {
            is MatchesUiState.Loading -> {
                item(key = "loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 64.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = TurfEmerald)
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Memuat jadwal sepak bola real-time…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            is MatchesUiState.Error -> {
                val msg = (uiState as MatchesUiState.Error).message
                item(key = "error") {
                    ErrorStateCard(
                        message = msg,
                        onRetry = { viewModel.refresh() }
                    )
                }
            }

            is MatchesUiState.Success -> {
                if (visibleMatches.isEmpty()) {
                    item(key = "empty") {
                        EmptyMatchesCard(
                            title = if (liveOnly) "Tidak Ada Laga LIVE Saat Ini" else "Belum Ada Laga di Tanggal Ini",
                            subtitle = if (liveOnly) {
                                "Matikan filter LIVE untuk melihat semua jadwal yang bisa diprediksi hari ini."
                            } else {
                                "Geser tanggal ke atas/bawah atau jelajahi 90+ liga dunia di tab Liga."
                            },
                            actionLabel = if (liveOnly) "Tampilkan Semua Laga" else "Jelajahi Semua Liga",
                            onAction = {
                                if (liveOnly) viewModel.toggleLiveOnly() else onExploreLeagues()
                            }
                        )
                    }
                } else {
                    // Quick Tap Hint Pill
                    item(key = "hint") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = TurfEmerald.copy(alpha = 0.1f),
                            border = BorderStroke(0.75.dp, TurfEmerald.copy(alpha = 0.3f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TouchApp,
                                    contentDescription = null,
                                    tint = TurfEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Ketuk langsung pertandingan mana saja untuk 14 rekomendasi pilihan, xG, O/U, Handicap, Medis, Kartu, Corner & Kombo.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    grouped.forEach { (leagueSlug, leagueMatches) ->
                        val first = leagueMatches.first()
                        item(key = "hdr_$leagueSlug") {
                            LeagueGroupHeader(
                                countryCode = first.leagueCountryCode,
                                leagueName = first.leagueName,
                                matchCount = leagueMatches.size,
                                onClick = { onLeagueClick(leagueSlug) }
                            )
                        }
                        items(leagueMatches, key = { it.eventId }) { match ->
                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                MatchCard(
                                    match = match,
                                    onClick = { onMatchClick(match) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroStadiumBanner(
    liveCount: Int,
    totalCount: Int,
    darkTheme: Boolean,
    isRefreshing: Boolean,
    showSearch: Boolean,
    onToggleSearch: () -> Unit,
    onToggleTheme: () -> Unit,
    onRefresh: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(188.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_stadium),
            contentDescription = "Stadion sepak bola malam",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            PitchObsidian.copy(alpha = 0.55f),
                            PitchObsidian.copy(alpha = 0.35f),
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_probola_icon),
                        contentDescription = "Logo ProBola2027",
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "ProBola2027",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                        Text(
                            text = "Prediksi Real-Time Liga Dunia",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleSearch,
                        modifier = Modifier.testTag("toggle_schedule_search_button")
                    ) {
                        Icon(
                            imageVector = if (showSearch) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = "Cari laga atau tim",
                            tint = if (showSearch) TurfEmerald else Color.White
                        )
                    }
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("refresh_schedule_button")
                    ) {
                        if (isRefreshing) {
                            CircularProgressIndicator(
                                color = TurfEmerald,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Segarkan jadwal",
                                tint = Color.White
                            )
                        }
                    }
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.testTag("theme_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (darkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "Ganti tema",
                            tint = Color.White
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HeroStatBadge(
                    label = "Total Laga",
                    value = totalCount.toString(),
                    accent = TurfEmerald,
                    modifier = Modifier.weight(1f)
                )
                HeroStatBadge(
                    label = "Sedang LIVE",
                    value = liveCount.toString(),
                    accent = if (liveCount > 0) CrimsonLive else StadiumLime,
                    modifier = Modifier.weight(1f)
                )
                HeroStatBadge(
                    label = "Rekomendasi",
                    value = "14 Pilihan",
                    accent = StadiumLime,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HeroStatBadge(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = PitchObsidian.copy(alpha = 0.72f),
        border = BorderStroke(0.75.dp, accent.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.7f),
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    color = accent
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DateSelectorRow(
    options: List<DateOption>,
    selected: DateOption,
    onSelect: (DateOption) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(options, key = { it.apiDate }) { option ->
            val isSelected = option.apiDate == selected.apiDate
            Surface(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .testTag("date_pill_${option.offsetDays}")
                    .clickable { onSelect(option) },
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) TurfEmerald else MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(
                    width = 0.75.dp,
                    color = if (isSelected) TurfEmerald else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = option.dayLabel,
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = if (isSelected) PitchObsidian else MaterialTheme.colorScheme.onSurface
                        )
                    )
                    Text(
                        text = option.shortDate,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (isSelected) PitchObsidian.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun LeagueGroupHeader(
    countryCode: String,
    leagueName: String,
    matchCount: Int,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = countryCode,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = leagueName,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "$matchCount laga",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Buka klasemen liga",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun EmptyMatchesCard(
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_empty_matches),
            contentDescription = "Ilustrasi globe radar sepak bola",
            modifier = Modifier
                .fillMaxWidth(0.75f)
                .height(170.dp)
                .clip(RoundedCornerShape(18.dp)),
            contentScale = ContentScale.Crop
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onAction,
            colors = ButtonDefaults.buttonColors(containerColor = TurfEmerald, contentColor = PitchObsidian),
            modifier = Modifier.testTag("empty_state_action_button")
        ) {
            Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun ErrorStateCard(
    message: String,
    onRetry: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, CrimsonLive.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = CrimsonLive,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = TurfEmerald, contentColor = PitchObsidian),
                modifier = Modifier.testTag("retry_button")
            ) {
                Text("Coba Lagi")
            }
        }
    }
}
