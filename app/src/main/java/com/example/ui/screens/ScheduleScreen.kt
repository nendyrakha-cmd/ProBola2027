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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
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
import androidx.compose.runtime.LaunchedEffect
import com.example.ui.viewmodel.DateOption
import com.example.ui.viewmodel.MatchStatusFilter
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
    val statusFilter by viewModel.statusFilter.collectAsStateWithLifecycle()
    val collapsedLeagues by viewModel.collapsedLeagues.collectAsStateWithLifecycle()
    val matchQuery by viewModel.matchQuery.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    var showSearch by remember { mutableStateOf(false) }

    val successState = uiState as? MatchesUiState.Success
    val allMatches = successState?.matches.orEmpty()
    val isLoadingMore = successState?.isLoadingMore == true
    val loadedLeagues = successState?.loadedLeagues ?: 0
    val totalLeagues = successState?.totalLeagues ?: 0
    val dataSourceLabel = successState?.dataSourceLabel ?: "ESPN Publik"
    val noticeMessage = successState?.noticeMessage

    val liveCount = remember(allMatches) { allMatches.count { it.state == MatchState.LIVE } }
    val upcomingCount = remember(allMatches) { allMatches.count { it.state == MatchState.PRE } }
    val finishedCount = remember(allMatches) { allMatches.count { it.state == MatchState.POST } }

    val visibleMatches = remember(allMatches, statusFilter, matchQuery) {
        viewModel.filterVisible(allMatches, statusFilter, matchQuery)
    }
    val orderedGroups = remember(visibleMatches) {
        viewModel.groupAndOrderLeagues(visibleMatches)
    }
    val leagueCount = remember(orderedGroups) { orderedGroups.size }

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

        // AiScore-style Status Tabs Strip (Semua / LIVE / Akan Main / Selesai)
        item(key = "status_tabs") {
            StatusFilterTabsRow(
                selected = statusFilter,
                totalCount = allMatches.size,
                liveCount = liveCount,
                upcomingCount = upcomingCount,
                finishedCount = finishedCount,
                onSelect = { viewModel.selectStatusFilter(it) }
            )
        }

        // Region Filter Chips
        item(key = "filters") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(LeagueRegion.entries, key = { it.name }) { region ->
                    val selected = selectedRegion == region
                    val accent = if (region == LeagueRegion.INDONESIA) CrimsonLive else TurfEmerald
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
                            selectedContainerColor = accent.copy(alpha = 0.2f),
                            selectedLabelColor = accent
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            selectedBorderColor = accent.copy(alpha = 0.65f),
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
                if (!noticeMessage.isNullOrBlank()) {
                    item(key = "source_notice") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .testTag("source_fallback_notice"),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.28f),
                            border = BorderStroke(0.75.dp, CrimsonLive.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = CrimsonLive,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = noticeMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                if (isLoadingMore) {
                    item(key = "loading_more_banner") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .testTag("loading_more_leagues_banner"),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(0.75.dp, TurfEmerald.copy(alpha = 0.3f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = TurfEmerald,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Memuat liga lainnya… ($loadedLeagues/$totalLeagues)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (visibleMatches.isEmpty()) {
                    item(key = "empty") {
                        val isIdnFilter = selectedRegion == LeagueRegion.INDONESIA
                        val isFiltered = statusFilter != MatchStatusFilter.ALL || matchQuery.isNotBlank()
                        val emptyTitle = when {
                            isLoadingMore -> "Mencari Laga dari $totalLeagues Liga…"
                            statusFilter == MatchStatusFilter.LIVE -> "Tidak Ada Laga LIVE Saat Ini"
                            statusFilter == MatchStatusFilter.UPCOMING -> "Belum Ada Laga Akan Main"
                            statusFilter == MatchStatusFilter.FINISHED -> "Belum Ada Laga Selesai"
                            matchQuery.isNotBlank() -> "Tidak Ada Laga Cocok"
                            isIdnFilter -> "Belum Ada Laga Indonesia Hari Ini"
                            else -> "Belum Ada Laga di Tanggal Ini"
                        }
                        val emptySubtitle = when {
                            isLoadingMore -> "Sebentar ya, kami sedang memindai seluruh liga dunia secara paralel."
                            statusFilter == MatchStatusFilter.LIVE -> "Pindah ke tab Semua atau Akan Main untuk melihat seluruh jadwal hari ini."
                            isFiltered -> "Hapus filter status atau kata kunci pencarian untuk menampilkan semua laga."
                            isIdnFilter -> "Geser tanggal 7 hari di atas atau buka tab Liga → Indonesia untuk lihat Liga 1, Liga 2 & klasemen terbaru."
                            else -> "Geser tanggal 7 hari di atas atau jelajahi 90+ liga dunia di tab Liga."
                        }
                        EmptyMatchesCard(
                            title = emptyTitle,
                            subtitle = emptySubtitle,
                            actionLabel = when {
                                isFiltered -> "Tampilkan Semua Laga"
                                isIdnFilter -> "Buka Liga Indonesia"
                                else -> "Jelajahi Semua Liga"
                            },
                            onAction = {
                                if (isFiltered) {
                                    viewModel.selectStatusFilter(MatchStatusFilter.ALL)
                                    viewModel.setMatchQuery("")
                                } else {
                                    onExploreLeagues()
                                }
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
                                    text = "$dataSourceLabel · $leagueCount liga aktif · Ketuk laga untuk 14 rekomendasi pilihan, xG, O/U, Handicap, Medis, Kartu & Corner.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    orderedGroups.forEach { (leagueSlug, leagueMatches) ->
                        val first = leagueMatches.first()
                        val isCollapsed = leagueSlug in collapsedLeagues
                        val hasLiveInLeague = leagueMatches.any { it.state == MatchState.LIVE }
                        item(key = "hdr_$leagueSlug") {
                            LeagueGroupHeader(
                                leagueSlug = leagueSlug,
                                countryCode = first.leagueCountryCode,
                                leagueName = first.leagueName,
                                matchCount = leagueMatches.size,
                                hasLive = hasLiveInLeague,
                                isCollapsed = isCollapsed,
                                onToggleCollapse = { viewModel.toggleLeagueCollapse(leagueSlug) },
                                onOpenLeague = { onLeagueClick(leagueSlug) }
                            )
                        }
                        if (!isCollapsed) {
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
private fun StatusFilterTabsRow(
    selected: MatchStatusFilter,
    totalCount: Int,
    liveCount: Int,
    upcomingCount: Int,
    finishedCount: Int,
    onSelect: (MatchStatusFilter) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(MatchStatusFilter.entries, key = { it.name }) { filter ->
            val isSelected = selected == filter
            val count = when (filter) {
                MatchStatusFilter.ALL -> totalCount
                MatchStatusFilter.LIVE -> liveCount
                MatchStatusFilter.UPCOMING -> upcomingCount
                MatchStatusFilter.FINISHED -> finishedCount
            }
            val accent = if (filter == MatchStatusFilter.LIVE) CrimsonLive else TurfEmerald
            Surface(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .testTag("status_tab_${filter.name}")
                    .clickable { onSelect(filter) },
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(
                    width = 0.85.dp,
                    color = if (isSelected) accent.copy(alpha = 0.75f) else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (filter == MatchStatusFilter.LIVE) {
                        LivePulseDot()
                    }
                    Text(
                        text = filter.label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = if (isSelected) accent else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    )
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) accent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun DateSelectorRow(
    options: List<DateOption>,
    selected: DateOption,
    onSelect: (DateOption) -> Unit
) {
    val listState = rememberLazyListState()
    LaunchedEffect(Unit) {
        val todayIndex = options.indexOfFirst { it.offsetDays == 0 }
        if (todayIndex > 0) {
            listState.scrollToItem((todayIndex - 1).coerceAtLeast(0))
        }
    }

    LazyRow(
        state = listState,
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
    leagueSlug: String,
    countryCode: String,
    leagueName: String,
    matchCount: Int,
    hasLive: Boolean,
    isCollapsed: Boolean,
    onToggleCollapse: () -> Unit,
    onOpenLeague: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onOpenLeague)
                .padding(vertical = 6.dp, horizontal = 2.dp)
                .testTag("league_header_$leagueSlug")
        ) {
            Surface(
                color = if (hasLive) CrimsonLive.copy(alpha = 0.18f) else MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = countryCode,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (hasLive) CrimsonLive else MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            if (hasLive) {
                LivePulseDot()
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = leagueName,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Buka klasemen liga",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "$matchCount laga",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFamily
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            IconButton(
                onClick = onToggleCollapse,
                modifier = Modifier.testTag("league_collapse_$leagueSlug")
            ) {
                Icon(
                    imageVector = if (isCollapsed) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                    contentDescription = if (isCollapsed) "Tampilkan laga" else "Sembunyikan laga",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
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
