package com.example.data.repository

import android.util.Log
import com.example.data.ai.AiPredictionRepository
import com.example.data.ai.PlaceholderAiPredictionRepository
import com.example.data.local.SavedMatchDao
import com.example.data.local.SavedMatchEntity
import com.example.data.model.H2HMatch
import com.example.data.model.LeagueCatalog
import com.example.data.model.LeagueInfo
import com.example.data.model.LeagueRegion
import com.example.data.model.MatchDetail
import com.example.data.model.MatchState
import com.example.data.model.MatchSummary
import com.example.data.model.PlayerStat
import com.example.data.model.StandingRow
import com.example.data.model.TeamMatchStats
import com.example.data.prediction.PredictionEngine
import com.example.data.remote.ApiFootballCoordinator
import com.example.data.remote.ApiFootballParser
import com.example.data.remote.EspnApiService
import com.example.data.remote.EspnParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class ProgressiveMatchesUpdate(
    val matches: List<MatchSummary>,
    val isLoadingMore: Boolean,
    val loadedLeagues: Int,
    val totalLeagues: Int,
    val dataSourceLabel: String = "ESPN Publik",
    val noticeMessage: String? = null
)

class FootballRepository(
    private val api: EspnApiService,
    private val savedMatchDao: SavedMatchDao,
    private val aiRepository: AiPredictionRepository = PlaceholderAiPredictionRepository(),
    private val apiFootball: ApiFootballCoordinator? = null
) {
    private val matchCache = ConcurrentHashMap<String, MatchSummary>()
    private val standingsCache = ConcurrentHashMap<String, List<StandingRow>>()

    fun getLeagueInfo(slug: String): LeagueInfo =
        apiFootball?.getLeagueInfo(slug) ?: LeagueCatalog.getLeague(slug)

    suspend fun fetchIndonesiaLeaguesFromApi(): List<LeagueInfo> =
        apiFootball?.fetchIndonesiaLeagues().orEmpty()

    private fun apiLeagueSlug(leagueSlug: String): String =
        if (leagueSlug == "global.soccer" || leagueSlug.startsWith("espn.l")) "all" else leagueSlug

    private fun sortMatches(list: List<MatchSummary>): List<MatchSummary> =
        list.sortedWith(
            compareBy<MatchSummary> {
                when (it.state) {
                    MatchState.LIVE -> 0
                    MatchState.PRE -> 1
                    MatchState.POST -> 2
                }
            }.thenBy { it.kickoffIso }
        )

    private fun isBetterLeagueTag(candidate: MatchSummary, existing: MatchSummary): Boolean {
        val existingIsGeneric = existing.leagueSlug == "global.soccer" || existing.leagueSlug.startsWith("espn.l")
        val candidateIsGeneric = candidate.leagueSlug == "global.soccer" || candidate.leagueSlug.startsWith("espn.l")
        if (existingIsGeneric && !candidateIsGeneric) return true
        val existingInCatalog = LeagueCatalog.bySlug.containsKey(existing.leagueSlug)
        val candidateInCatalog = LeagueCatalog.bySlug.containsKey(candidate.leagueSlug)
        return !existingInCatalog && candidateInCatalog
    }

    /**
     * Streams fixtures progressively:
     * - When API-Football key is configured, fetches ALL 1,000+ leagues in 1 quota-cached call first.
     * - Falls back seamlessly to ESPN's global feed + 90+ leagues if unconfigured, quota-limited, or failing.
     */
    fun streamMatchesForDate(
        dateYyyyMmDd: String,
        region: LeagueRegion = LeagueRegion.ALL,
        leagueSlugs: List<String> = LeagueCatalog.allLeagues.map { it.slug },
        includeGlobalCatchAll: Boolean = true,
        forceRefresh: Boolean = false
    ): Flow<ProgressiveMatchesUpdate> = flow {
        var fallbackNotice: String? = null
        if (apiFootball != null) {
            val outcome = apiFootball.fetchDayMatches(dateYyyyMmDd, forceRefresh = forceRefresh)
            val afMatches = outcome.data
            if (afMatches != null && afMatches.isNotEmpty()) {
                afMatches.forEach { matchCache[it.eventId] = it }
                val filtered = sortMatches(apiFootball.filterByRegion(afMatches, region))
                val uniqueLeagues = filtered.map { it.leagueSlug }.distinct().size
                emit(
                    ProgressiveMatchesUpdate(
                        matches = filtered,
                        isLoadingMore = false,
                        loadedLeagues = uniqueLeagues,
                        totalLeagues = uniqueLeagues,
                        dataSourceLabel = "API-Football v3",
                        noticeMessage = null
                    )
                )
                return@flow
            } else if (!outcome.errorMessage.isNullOrBlank()) {
                fallbackNotice = "API-Football: ${outcome.errorMessage.take(90)}. Menampilkan data cadangan ESPN."
            }
        }

        val orderedSlugs = leagueSlugs.distinct().let { slugs ->
            val featuredSet = LeagueCatalog.featuredHomeSlugs.toSet()
            val priority = slugs.filter { it in featuredSet }
            val rest = slugs.filter { it !in featuredSet }
            priority to rest
        }
        val prioritySlugs = orderedSlugs.first
        val remainingSlugs = orderedSlugs.second
        val totalLeagues = prioritySlugs.size + remainingSlugs.size
        var loadedCount = 0
        val mergedById = LinkedHashMap<String, MatchSummary>()
        val semaphore = Semaphore(12)

        fun mergeAndSort(incoming: List<MatchSummary>): List<MatchSummary> {
            for (m in incoming) {
                val prev = mergedById[m.eventId]
                if (prev == null || isBetterLeagueTag(m, prev)) {
                    mergedById[m.eventId] = m
                    matchCache[m.eventId] = m
                }
            }
            return sortMatches(mergedById.values.toList())
        }

        // Batch 1: global catch-all + popular priority leagues so UI renders fast
        val firstBatchSlugs = if (prioritySlugs.isNotEmpty()) prioritySlugs else remainingSlugs.take(15)
        val leftoverAfterFirst = if (prioritySlugs.isNotEmpty()) remainingSlugs else remainingSlugs.drop(15)

        val firstBatchResults = coroutineScope {
            val globalJob = if (includeGlobalCatchAll) {
                async {
                    try {
                        val raw = api.getScoreboard("all", dateYyyyMmDd, limit = 200).string()
                        EspnParser.parseGlobalScoreboard(raw)
                    } catch (e: Exception) {
                        Log.w(TAG, "Global scoreboard fetch failed ($dateYyyyMmDd): ${e.message}")
                        emptyList()
                    }
                }
            } else null

            val leagueJobs = firstBatchSlugs.map { slug ->
                async {
                    semaphore.withPermit {
                        try {
                            val raw = api.getScoreboard(slug, dateYyyyMmDd).string()
                            EspnParser.parseScoreboard(raw, slug)
                        } catch (e: Exception) {
                            Log.w(TAG, "Scoreboard fetch failed for $slug ($dateYyyyMmDd): ${e.message}")
                            emptyList()
                        }
                    }
                }
            }
            buildList {
                globalJob?.let { addAll(it.await()) }
                addAll(leagueJobs.awaitAll().flatten())
            }
        }
        loadedCount += firstBatchSlugs.size
        val afterFirst = mergeAndSort(firstBatchResults)
        emit(
            ProgressiveMatchesUpdate(
                matches = afterFirst,
                isLoadingMore = leftoverAfterFirst.isNotEmpty(),
                loadedLeagues = loadedCount,
                totalLeagues = totalLeagues,
                dataSourceLabel = "ESPN Publik",
                noticeMessage = fallbackNotice
            )
        )

        // Remaining batches: stream all other leagues in chunks of 15
        val chunks = leftoverAfterFirst.chunked(15)
        chunks.forEachIndexed { idx, chunk ->
            val chunkResults = coroutineScope {
                chunk.map { slug ->
                    async {
                        semaphore.withPermit {
                            try {
                                val raw = api.getScoreboard(slug, dateYyyyMmDd).string()
                                EspnParser.parseScoreboard(raw, slug)
                            } catch (e: Exception) {
                                Log.w(TAG, "Scoreboard fetch failed for $slug ($dateYyyyMmDd): ${e.message}")
                                emptyList()
                            }
                        }
                    }
                }.awaitAll().flatten()
            }
            loadedCount += chunk.size
            val snapshot = mergeAndSort(chunkResults)
            emit(
                ProgressiveMatchesUpdate(
                    matches = snapshot,
                    isLoadingMore = idx < chunks.lastIndex,
                    loadedLeagues = loadedCount,
                    totalLeagues = totalLeagues,
                    dataSourceLabel = "ESPN Publik",
                    noticeMessage = fallbackNotice
                )
            )
        }
    }.flowOn(Dispatchers.IO)

    suspend fun fetchMatchesForDate(
        dateYyyyMmDd: String,
        leagueSlugs: List<String> = LeagueCatalog.featuredHomeSlugs
    ): List<MatchSummary> = withContext(Dispatchers.IO) {
        val semaphore = Semaphore(12)
        val batches = coroutineScope {
            leagueSlugs.map { slug ->
                async {
                    semaphore.withPermit {
                        try {
                            val raw = api.getScoreboard(slug, dateYyyyMmDd).string()
                            EspnParser.parseScoreboard(raw, slug)
                        } catch (e: Exception) {
                            Log.w(TAG, "Scoreboard fetch failed for $slug ($dateYyyyMmDd): ${e.message}")
                            emptyList()
                        }
                    }
                }
            }.awaitAll()
        }
        val all = sortMatches(batches.flatten().distinctBy { it.eventId })
        all.forEach { matchCache[it.eventId] = it }
        all
    }

    suspend fun fetchLeagueFixtures(leagueSlug: String): List<MatchSummary> = withContext(Dispatchers.IO) {
        if (ApiFootballParser.isApiFootballSlug(leagueSlug) && apiFootball != null) {
            val afList = apiFootball.fetchLeagueFixtures(leagueSlug)
            afList.forEach { matchCache[it.eventId] = it }
            return@withContext sortMatches(afList.distinctBy { it.eventId })
        }
        val apiSlug = apiLeagueSlug(leagueSlug)
        val fmt = SimpleDateFormat("yyyyMMdd", Locale.US)
        val startCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -2) }
        val endCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 5) }
        val dateRange = "${fmt.format(startCal.time)}-${fmt.format(endCal.time)}"

        val rangedList = try {
            val raw = api.getScoreboard(apiSlug, dateRange, limit = 100).string()
            EspnParser.parseScoreboard(raw, leagueSlug)
        } catch (e: Exception) {
            Log.w(TAG, "Ranged league fixtures failed for $leagueSlug ($dateRange): ${e.message}")
            emptyList()
        }

        val finalList = if (rangedList.isNotEmpty()) {
            rangedList
        } else {
            try {
                val raw = api.getScoreboard(apiSlug, null).string()
                EspnParser.parseScoreboard(raw, leagueSlug)
            } catch (e: Exception) {
                Log.w(TAG, "League fixtures fallback failed for $leagueSlug: ${e.message}")
                emptyList()
            }
        }
        finalList.forEach { matchCache[it.eventId] = it }
        sortMatches(finalList.distinctBy { it.eventId })
    }

    suspend fun fetchStandings(leagueSlug: String, forceRefresh: Boolean = false): List<StandingRow> =
        withContext(Dispatchers.IO) {
            if (ApiFootballParser.isApiFootballSlug(leagueSlug) && apiFootball != null) {
                return@withContext apiFootball.fetchStandings(leagueSlug, forceRefresh)
            }
            val apiSlug = apiLeagueSlug(leagueSlug)
            if (apiSlug == "all") return@withContext emptyList()
            if (!forceRefresh) {
                standingsCache[leagueSlug]?.let { if (it.isNotEmpty()) return@withContext it }
            }
            try {
                val raw = api.getStandings(apiSlug).string()
                val rows = EspnParser.parseStandings(raw)
                if (rows.isNotEmpty()) standingsCache[leagueSlug] = rows
                rows
            } catch (e: Exception) {
                Log.w(TAG, "Standings failed for $leagueSlug: ${e.message}")
                standingsCache[leagueSlug].orEmpty()
            }
        }

    fun getCachedMatch(eventId: String): MatchSummary? = matchCache[eventId]

    suspend fun fetchMatchDetail(eventId: String, leagueSlug: String): MatchDetail = withContext(Dispatchers.IO) {
        if (ApiFootballParser.isApiFootballEvent(eventId) && apiFootball != null) {
            val detail = apiFootball.fetchMatchDetail(eventId, leagueSlug, matchCache[eventId], aiRepository)
            matchCache[eventId] = detail.summary
            return@withContext detail
        }
        val apiSlug = apiLeagueSlug(leagueSlug)
        // Resolve base summary (from cache or fresh league scoreboard)
        val cached = matchCache[eventId] ?: run {
            fetchLeagueFixtures(leagueSlug)
            matchCache[eventId]
        } ?: throw IllegalStateException("Data pertandingan tidak ditemukan untuk ID $eventId")

        val homeId = cached.homeTeam.id
        val awayId = cached.awayTeam.id

        // Load summary, both team schedules, standings in parallel
        val (summaryParsed, homeFormPair, awayFormPair, standings) = coroutineScope {
            val summaryJob = async {
                try {
                    val raw = api.getMatchSummary(apiSlug, eventId).string()
                    EspnParser.parseSummary(raw, homeId, cached.homeTeam.shortName, cached.awayTeam.shortName)
                } catch (e: Exception) {
                    Log.w(TAG, "Match summary failed: ${e.message}")
                    null
                }
            }
            val homeSchedJob = async {
                if (homeId.isBlank()) emptyList<H2HMatch>() to TeamMatchStats()
                else try {
                    val raw = api.getTeamSchedule(apiSlug, homeId).string()
                    EspnParser.parseTeamScheduleForm(raw, homeId)
                } catch (e: Exception) {
                    Log.w(TAG, "Home schedule failed: ${e.message}")
                    emptyList<H2HMatch>() to TeamMatchStats()
                }
            }
            val awaySchedJob = async {
                if (awayId.isBlank()) emptyList<H2HMatch>() to TeamMatchStats()
                else try {
                    val raw = api.getTeamSchedule(apiSlug, awayId).string()
                    EspnParser.parseTeamScheduleForm(raw, awayId)
                } catch (e: Exception) {
                    Log.w(TAG, "Away schedule failed: ${e.message}")
                    emptyList<H2HMatch>() to TeamMatchStats()
                }
            }
            val standingsJob = async { fetchStandings(leagueSlug) }
            Quad(summaryJob.await(), homeSchedJob.await(), awaySchedJob.await(), standingsJob.await())
        }

        // Fallback to squad roster API if match summary has no live lineup yet (PRE matches)
        val homePlayers: List<PlayerStat>
        val awayPlayers: List<PlayerStat>
        if (summaryParsed != null && (summaryParsed.homePlayers.isNotEmpty() || summaryParsed.awayPlayers.isNotEmpty())) {
            homePlayers = summaryParsed.homePlayers
            awayPlayers = summaryParsed.awayPlayers
        } else {
            val (hp, ap) = coroutineScope {
                val hJob = async {
                    if (homeId.isBlank()) emptyList()
                    else try {
                        EspnParser.parseTeamRoster(api.getTeamRoster(apiSlug, homeId).string(), true)
                    } catch (_: Exception) {
                        emptyList()
                    }
                }
                val aJob = async {
                    if (awayId.isBlank()) emptyList()
                    else try {
                        EspnParser.parseTeamRoster(api.getTeamRoster(apiSlug, awayId).string(), false)
                    } catch (_: Exception) {
                        emptyList()
                    }
                }
                hJob.await() to aJob.await()
            }
            homePlayers = hp
            awayPlayers = ap
        }

        val updatedSummary = cached.copy(
            state = summaryParsed?.liveState ?: cached.state,
            statusLabel = summaryParsed?.liveStatusLabel ?: cached.statusLabel,
            elapsedMinute = summaryParsed?.elapsedMinute ?: cached.elapsedMinute,
            homeTeam = cached.homeTeam.copy(score = summaryParsed?.homeScore ?: cached.homeTeam.score),
            awayTeam = cached.awayTeam.copy(score = summaryParsed?.awayScore ?: cached.awayTeam.score),
            venue = summaryParsed?.venue?.ifBlank { cached.venue } ?: cached.venue
        )
        matchCache[eventId] = updatedSummary

        val homeStanding = standings.firstOrNull { it.teamId == homeId }
        val awayStanding = standings.firstOrNull { it.teamId == awayId }

        val mergedHomeStats = mergeStats(homeFormPair.second, summaryParsed?.homeBoxStats, homeStanding)
        val mergedAwayStats = mergeStats(awayFormPair.second, summaryParsed?.awayBoxStats, awayStanding)

        val h2hList = summaryParsed?.h2hGames.orEmpty()
        val prediction = PredictionEngine.computePrediction(
            summary = updatedSummary,
            homeStats = mergedHomeStats,
            awayStats = mergedAwayStats,
            h2hLast5 = h2hList,
            homeStanding = homeStanding,
            awayStanding = awayStanding,
            allPlayers = homePlayers + awayPlayers
        )

        val aiInsight = aiRepository.generateTacticalInsight(updatedSummary, prediction)

        MatchDetail(
            summary = updatedSummary,
            venue = summaryParsed?.venue?.ifBlank { updatedSummary.venue } ?: updatedSummary.venue,
            city = summaryParsed?.city.orEmpty(),
            referee = summaryParsed?.referee.orEmpty(),
            attendance = summaryParsed?.attendance,
            homeStats = mergedHomeStats,
            awayStats = mergedAwayStats,
            h2hLast5 = h2hList,
            homeRecentForm = homeFormPair.first,
            awayRecentForm = awayFormPair.first,
            homePlayers = homePlayers,
            awayPlayers = awayPlayers,
            homeStanding = homeStanding,
            awayStanding = awayStanding,
            prediction = prediction,
            aiInsight = aiInsight
        )
    }

    private fun mergeStats(
        formStats: TeamMatchStats,
        liveBox: TeamMatchStats?,
        standing: StandingRow?
    ): TeamMatchStats {
        val gfAvg = when {
            standing != null && standing.played > 0 -> standing.goalsFor.toDouble() / standing.played
            formStats.recentMatchesCount > 0 -> formStats.goalsForAvg
            else -> formStats.goalsForAvg
        }
        val gaAvg = when {
            standing != null && standing.played > 0 -> standing.goalsAgainst.toDouble() / standing.played
            formStats.recentMatchesCount > 0 -> formStats.goalsAgainstAvg
            else -> formStats.goalsAgainstAvg
        }
        val winRate = when {
            standing != null && standing.played > 0 -> (standing.wins.toDouble() / standing.played) * 100.0
            else -> formStats.winRatePct
        }
        return if (liveBox != null) {
            liveBox.copy(
                goalsForAvg = gfAvg,
                goalsAgainstAvg = gaAvg,
                winRatePct = winRate,
                recentMatchesCount = formStats.recentMatchesCount
            )
        } else {
            formStats.copy(
                goalsForAvg = gfAvg,
                goalsAgainstAvg = gaAvg,
                winRatePct = winRate
            )
        }
    }

    fun observeSavedMatches(): Flow<List<SavedMatchEntity>> = savedMatchDao.observeAll()

    fun observeIsSaved(eventId: String): Flow<Boolean> = savedMatchDao.observeIsSaved(eventId)

    suspend fun toggleSave(detail: MatchDetail, currentlySaved: Boolean) {
        if (currentlySaved) {
            savedMatchDao.deleteById(detail.summary.eventId)
        } else {
            savedMatchDao.upsert(
                SavedMatchEntity(
                    eventId = detail.summary.eventId,
                    leagueSlug = detail.summary.leagueSlug,
                    leagueName = detail.summary.leagueName,
                    homeName = detail.summary.homeTeam.name,
                    homeShort = detail.summary.homeTeam.shortName,
                    homeLogo = detail.summary.homeTeam.logoUrl,
                    awayName = detail.summary.awayTeam.name,
                    awayShort = detail.summary.awayTeam.shortName,
                    awayLogo = detail.summary.awayTeam.logoUrl,
                    kickoffTimeDisplay = detail.summary.kickoffTimeDisplay,
                    dateDisplay = detail.summary.dateDisplay,
                    statusLabel = detail.summary.statusLabel,
                    homeXg = detail.prediction.xg.homeXg,
                    awayXg = detail.prediction.xg.awayXg,
                    ouPick = detail.prediction.overUnder.recommendedPick,
                    ahPick = detail.prediction.handicap.recommendedAsianPick,
                    cornerPick = detail.prediction.corners.recommendedPick,
                    cardPick = detail.prediction.cards.recommendedPick,
                    medicalEntries = detail.prediction.medical.expectedEntries,
                    savedAtMs = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun removeSaved(eventId: String) {
        savedMatchDao.deleteById(eventId)
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

    companion object {
        private const val TAG = "FootballRepository"
    }
}
