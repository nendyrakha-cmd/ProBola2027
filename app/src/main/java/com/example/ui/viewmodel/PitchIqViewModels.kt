package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.SavedMatchEntity
import com.example.data.model.LeagueCatalog
import com.example.data.model.LeagueInfo
import com.example.data.model.LeagueRegion
import com.example.data.model.MatchDetail
import com.example.data.model.MatchState
import com.example.data.model.MatchSummary
import com.example.data.model.StandingRow
import com.example.data.remote.ApiFootballParser
import com.example.data.repository.FootballRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class MatchStatusFilter(val label: String) {
    ALL("Semua"),
    LIVE("LIVE"),
    UPCOMING("Akan Main"),
    FINISHED("Selesai")
}

data class DateOption(
    val offsetDays: Int,
    val apiDate: String,
    val dayLabel: String,
    val shortDate: String
)

fun buildDateOptions(): List<DateOption> {
    val apiFmt = SimpleDateFormat("yyyyMMdd", Locale.US)
    val dayFmt = SimpleDateFormat("EEE", Locale.forLanguageTag("id-ID"))
    val numFmt = SimpleDateFormat("d MMM", Locale.forLanguageTag("id-ID"))
    return (-2..4).map { offset ->
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offset) }
        val label = when (offset) {
            -1 -> "Kemarin"
            0 -> "Hari Ini"
            1 -> "Besok"
            else -> dayFmt.format(cal.time).replaceFirstChar { it.uppercase() }
        }
        DateOption(
            offsetDays = offset,
            apiDate = apiFmt.format(cal.time),
            dayLabel = label,
            shortDate = numFmt.format(cal.time)
        )
    }
}

sealed interface MatchesUiState {
    data object Loading : MatchesUiState
    data class Success(
        val matches: List<MatchSummary>,
        val isLoadingMore: Boolean = false,
        val loadedLeagues: Int = 0,
        val totalLeagues: Int = 0,
        val dataSourceLabel: String = "ESPN Publik",
        val noticeMessage: String? = null
    ) : MatchesUiState
    data class Error(val message: String) : MatchesUiState
}

class ScheduleViewModel(
    private val repository: FootballRepository
) : ViewModel() {
    val dateOptions: List<DateOption> = buildDateOptions()

    private val _selectedDate = MutableStateFlow(dateOptions.first { it.offsetDays == 0 }) // Hari Ini
    val selectedDate: StateFlow<DateOption> = _selectedDate.asStateFlow()

    private val _selectedRegion = MutableStateFlow(LeagueRegion.ALL)
    val selectedRegion: StateFlow<LeagueRegion> = _selectedRegion.asStateFlow()

    private val _statusFilter = MutableStateFlow(MatchStatusFilter.ALL)
    val statusFilter: StateFlow<MatchStatusFilter> = _statusFilter.asStateFlow()

    private val _collapsedLeagues = MutableStateFlow<Set<String>>(emptySet())
    val collapsedLeagues: StateFlow<Set<String>> = _collapsedLeagues.asStateFlow()

    private val _matchQuery = MutableStateFlow("")
    val matchQuery: StateFlow<String> = _matchQuery.asStateFlow()

    private val _uiState = MutableStateFlow<MatchesUiState>(MatchesUiState.Loading)
    val uiState: StateFlow<MatchesUiState> = _uiState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private var loadMatchesJob: Job? = null

    init {
        loadMatches()
    }

    fun selectDate(option: DateOption) {
        if (_selectedDate.value.apiDate == option.apiDate) return
        _selectedDate.value = option
        _collapsedLeagues.value = emptySet()
        loadMatches()
    }

    fun selectRegion(region: LeagueRegion) {
        if (_selectedRegion.value == region) return
        _selectedRegion.value = region
        _collapsedLeagues.value = emptySet()
        loadMatches()
    }

    fun selectStatusFilter(filter: MatchStatusFilter) {
        _statusFilter.value = filter
    }

    fun toggleLeagueCollapse(leagueSlug: String) {
        val current = _collapsedLeagues.value
        _collapsedLeagues.value = if (leagueSlug in current) current - leagueSlug else current + leagueSlug
    }

    fun setMatchQuery(q: String) {
        _matchQuery.value = q
    }

    fun refresh() {
        loadMatches(isPullRefresh = true)
    }

    private fun loadMatches(isPullRefresh: Boolean = false) {
        loadMatchesJob?.cancel()
        loadMatchesJob = viewModelScope.launch {
            if (isPullRefresh) _isRefreshing.value = true
            else _uiState.value = MatchesUiState.Loading

            try {
                val region = _selectedRegion.value
                val targetSlugs = when (region) {
                    LeagueRegion.ALL -> LeagueCatalog.allLeagues.map { it.slug }
                    LeagueRegion.POPULAR -> LeagueCatalog.leaguesForRegion(LeagueRegion.POPULAR).map { it.slug }
                    LeagueRegion.INDONESIA -> LeagueCatalog.leaguesForRegion(LeagueRegion.INDONESIA).map { it.slug }
                    LeagueRegion.EUROPE -> LeagueCatalog.leaguesForRegion(LeagueRegion.EUROPE).map { it.slug }
                    LeagueRegion.ASIA_ID -> LeagueCatalog.leaguesForRegion(LeagueRegion.ASIA_ID).map { it.slug }
                    LeagueRegion.AMERICAS -> LeagueCatalog.leaguesForRegion(LeagueRegion.AMERICAS).map { it.slug }
                    LeagueRegion.WORLD -> LeagueCatalog.leaguesForRegion(LeagueRegion.WORLD).map { it.slug }
                }
                val includeGlobal = region == LeagueRegion.ALL
                repository.streamMatchesForDate(
                    dateYyyyMmDd = _selectedDate.value.apiDate,
                    region = region,
                    leagueSlugs = targetSlugs,
                    includeGlobalCatchAll = includeGlobal,
                    forceRefresh = isPullRefresh
                ).collect { update ->
                    _uiState.value = MatchesUiState.Success(
                        matches = update.matches,
                        isLoadingMore = update.isLoadingMore,
                        loadedLeagues = update.loadedLeagues,
                        totalLeagues = update.totalLeagues,
                        dataSourceLabel = update.dataSourceLabel,
                        noticeMessage = update.noticeMessage
                    )
                    if (_isRefreshing.value) _isRefreshing.value = false
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("ScheduleViewModel", "Failed to load matches", e)
                _uiState.value = MatchesUiState.Error(
                    e.localizedMessage ?: "Gagal memuat jadwal real-time."
                )
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun filterVisible(
        all: List<MatchSummary>,
        statusFilter: MatchStatusFilter,
        query: String = ""
    ): List<MatchSummary> {
        val byStatus = when (statusFilter) {
            MatchStatusFilter.ALL -> all
            MatchStatusFilter.LIVE -> all.filter { it.state == MatchState.LIVE }
            MatchStatusFilter.UPCOMING -> all.filter { it.state == MatchState.PRE }
            MatchStatusFilter.FINISHED -> all.filter { it.state == MatchState.POST }
        }
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) return byStatus
        return byStatus.filter {
            it.homeTeam.name.lowercase(Locale.ROOT).contains(q) ||
                it.awayTeam.name.lowercase(Locale.ROOT).contains(q) ||
                it.leagueName.lowercase(Locale.ROOT).contains(q) ||
                it.leagueCountry.lowercase(Locale.ROOT).contains(q)
        }
    }

    fun groupAndOrderLeagues(matches: List<MatchSummary>): List<Pair<String, List<MatchSummary>>> {
        return matches.groupBy { it.leagueSlug }
            .entries
            .sortedWith(
                compareByDescending<Map.Entry<String, List<MatchSummary>>> { entry ->
                    entry.value.any { it.state == MatchState.LIVE }
                }.thenByDescending { entry ->
                    val slug = entry.key
                    val first = entry.value.first()
                    val afId = ApiFootballParser.extractLeagueId(slug)
                    (afId != null && ApiFootballParser.isPopularLeague(afId, first.leagueCountry, first.leagueName)) ||
                        ApiFootballParser.isIndonesiaLeague(first.leagueCountry, first.leagueName) ||
                        LeagueCatalog.bySlug[slug]?.isPopular == true
                }.thenByDescending { entry ->
                    entry.value.size
                }.thenBy { entry ->
                    entry.value.first().leagueName
                }
            )
            .map { it.key to it.value }
    }
}

sealed interface LeagueDetailUiState {
    data object Loading : LeagueDetailUiState
    data class Success(
        val league: LeagueInfo,
        val fixtures: List<MatchSummary>,
        val standings: List<StandingRow>
    ) : LeagueDetailUiState
    data class Error(val message: String) : LeagueDetailUiState
}

class LeaguesViewModel(
    private val repository: FootballRepository
) : ViewModel() {
    private val _selectedRegion = MutableStateFlow(LeagueRegion.ALL)
    val selectedRegion: StateFlow<LeagueRegion> = _selectedRegion.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _leagueDetailState = MutableStateFlow<LeagueDetailUiState>(LeagueDetailUiState.Loading)
    val leagueDetailState: StateFlow<LeagueDetailUiState> = _leagueDetailState.asStateFlow()

    private val _dynamicIndonesiaLeagues = MutableStateFlow<List<LeagueInfo>>(emptyList())
    val dynamicIndonesiaLeagues: StateFlow<List<LeagueInfo>> = _dynamicIndonesiaLeagues.asStateFlow()

    init {
        loadIndonesiaLeaguesIfAvailable()
    }

    private fun loadIndonesiaLeaguesIfAvailable() {
        viewModelScope.launch {
            try {
                val fetched = repository.fetchIndonesiaLeaguesFromApi()
                if (fetched.isNotEmpty()) {
                    _dynamicIndonesiaLeagues.value = fetched
                }
            } catch (_: CancellationException) {
            } catch (e: Exception) {
                Log.w("LeaguesViewModel", "Dynamic Indonesia leagues failed: ${e.message}")
            }
        }
    }

    fun setRegion(region: LeagueRegion) {
        _selectedRegion.value = region
        if (region == LeagueRegion.INDONESIA && _dynamicIndonesiaLeagues.value.isEmpty()) {
            loadIndonesiaLeaguesIfAvailable()
        }
    }

    fun setQuery(query: String) {
        _searchQuery.value = query
    }

    fun getAllLeaguesCombined(dynamicIdn: List<LeagueInfo> = _dynamicIndonesiaLeagues.value): List<LeagueInfo> {
        if (dynamicIdn.isEmpty()) return LeagueCatalog.allLeagues
        val merged = LinkedHashMap<String, LeagueInfo>()
        dynamicIdn.forEach { merged[it.slug] = it }
        LeagueCatalog.allLeagues.forEach { info ->
            if (!merged.containsKey(info.slug)) {
                merged[info.slug] = info
            }
        }
        return merged.values.toList()
    }

    fun getFilteredLeagues(
        region: LeagueRegion,
        query: String,
        dynamicIdn: List<LeagueInfo> = _dynamicIndonesiaLeagues.value
    ): List<LeagueInfo> {
        val combined = getAllLeaguesCombined(dynamicIdn)
        val base = when (region) {
            LeagueRegion.ALL -> combined
            LeagueRegion.POPULAR -> combined.filter { it.isPopular }
            LeagueRegion.INDONESIA -> combined.filter {
                it.region == LeagueRegion.INDONESIA || it.country.equals("Indonesia", ignoreCase = true)
            }
            LeagueRegion.ASIA_ID -> combined.filter {
                it.region == LeagueRegion.ASIA_ID || it.region == LeagueRegion.INDONESIA
            }
            else -> combined.filter { it.region == region }
        }
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) return base
        return base.filter {
            it.name.lowercase(Locale.ROOT).contains(q) ||
                it.country.lowercase(Locale.ROOT).contains(q) ||
                it.countryCode.lowercase(Locale.ROOT).contains(q)
        }
    }

    fun getLeagueInfo(slug: String): LeagueInfo = repository.getLeagueInfo(slug)

    fun loadLeagueDetail(slug: String) {
        val info = repository.getLeagueInfo(slug)
        viewModelScope.launch {
            _leagueDetailState.value = LeagueDetailUiState.Loading
            try {
                val fixtures = repository.fetchLeagueFixtures(slug)
                val standings = repository.fetchStandings(slug)
                _leagueDetailState.value = LeagueDetailUiState.Success(
                    league = info,
                    fixtures = fixtures,
                    standings = standings
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("LeaguesViewModel", "Failed to load league $slug", e)
                _leagueDetailState.value = LeagueDetailUiState.Error(
                    e.localizedMessage ?: "Gagal memuat data liga."
                )
            }
        }
    }
}

sealed interface MatchDetailUiState {
    data object Loading : MatchDetailUiState
    data class Success(val detail: MatchDetail) : MatchDetailUiState
    data class Error(val message: String) : MatchDetailUiState
}

class MatchDetailViewModel(
    private val repository: FootballRepository,
    private val eventId: String,
    private val leagueSlug: String
) : ViewModel() {
    private val _uiState = MutableStateFlow<MatchDetailUiState>(MatchDetailUiState.Loading)
    val uiState: StateFlow<MatchDetailUiState> = _uiState.asStateFlow()

    val isSaved: StateFlow<Boolean> = repository.observeIsSaved(eventId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    init {
        loadDetail()
    }

    fun loadDetail() {
        viewModelScope.launch {
            _uiState.value = MatchDetailUiState.Loading
            try {
                val detail = repository.fetchMatchDetail(eventId, leagueSlug)
                _uiState.value = MatchDetailUiState.Success(detail)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MatchDetailViewModel", "Failed to load detail for $eventId", e)
                _uiState.value = MatchDetailUiState.Error(
                    e.localizedMessage ?: "Gagal memuat detail pertandingan."
                )
            }
        }
    }

    fun toggleBookmark() {
        val current = (_uiState.value as? MatchDetailUiState.Success)?.detail ?: return
        viewModelScope.launch {
            repository.toggleSave(current, isSaved.value)
        }
    }
}

class SavedViewModel(
    private val repository: FootballRepository
) : ViewModel() {
    val savedMatches: StateFlow<List<SavedMatchEntity>> = repository.observeSavedMatches()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun removeSaved(eventId: String) {
        viewModelScope.launch {
            repository.removeSaved(eventId)
        }
    }
}

class AppViewModelFactory(
    private val repository: FootballRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(ScheduleViewModel::class.java) -> ScheduleViewModel(repository) as T
        modelClass.isAssignableFrom(LeaguesViewModel::class.java) -> LeaguesViewModel(repository) as T
        modelClass.isAssignableFrom(SavedViewModel::class.java) -> SavedViewModel(repository) as T
        else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}

class MatchDetailViewModelFactory(
    private val repository: FootballRepository,
    private val eventId: String,
    private val leagueSlug: String
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MatchDetailViewModel::class.java)) {
            return MatchDetailViewModel(repository, eventId, leagueSlug) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
