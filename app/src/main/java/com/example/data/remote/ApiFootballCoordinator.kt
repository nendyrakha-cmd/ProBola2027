package com.example.data.remote

import android.util.Log
import com.example.data.ai.AiPredictionRepository
import com.example.data.model.H2HMatch
import com.example.data.model.LeagueInfo
import com.example.data.model.LeagueRegion
import com.example.data.model.MatchDetail
import com.example.data.model.MatchState
import com.example.data.model.MatchSummary
import com.example.data.model.PlayerStat
import com.example.data.model.StandingRow
import com.example.data.model.TeamMatchStats
import com.example.data.prediction.PredictionEngine
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap

data class TimedEntry<T>(
    val value: T,
    val fetchedAtMs: Long
)

data class ApiFootballFetchOutcome<T>(
    val data: T?,
    val errorMessage: String? = null
)

/**
 * Coordinates API-Football v3 calls with quota-friendly TTL caching so the free plan
 * (100 requests/day) delivers maximum global league coverage without wasting requests.
 */
class ApiFootballCoordinator(
    private val api: ApiFootballService
) {
    private val dateCache = ConcurrentHashMap<String, TimedEntry<List<MatchSummary>>>()
    private val metaCache = ConcurrentHashMap<String, ApiFootballFixtureMeta>()
    private val leagueSeasonCache = ConcurrentHashMap<Int, Int>()
    private val leagueInfoCache = ConcurrentHashMap<String, LeagueInfo>()
    private val detailCache = ConcurrentHashMap<String, TimedEntry<MatchDetail>>()
    private val standingsCache = ConcurrentHashMap<String, TimedEntry<List<StandingRow>>>()
    private var indonesiaLeaguesCache: TimedEntry<List<LeagueInfo>>? = null

    private fun toIsoDate(yyyyMmDd: String): String =
        if (yyyyMmDd.length == 8 && !yyyyMmDd.contains('-')) {
            "${yyyyMmDd.substring(0, 4)}-${yyyyMmDd.substring(4, 6)}-${yyyyMmDd.substring(6, 8)}"
        } else yyyyMmDd

    private fun isToday(dateIso: String): Boolean {
        val todayIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)
        return dateIso == todayIso
    }

    suspend fun fetchDayMatches(
        dateYyyyMmDd: String,
        forceRefresh: Boolean
    ): ApiFootballFetchOutcome<List<MatchSummary>> {
        val dateIso = toIsoDate(dateYyyyMmDd)
        val ttlMs = if (isToday(dateIso)) TODAY_TTL_MS else OTHER_DAY_TTL_MS
        val now = System.currentTimeMillis()
        if (!forceRefresh) {
            dateCache[dateIso]?.let { entry ->
                if (now - entry.fetchedAtMs < ttlMs && entry.value.isNotEmpty()) {
                    return ApiFootballFetchOutcome(entry.value)
                }
            }
        }
        return try {
            val raw = api.getFixturesByDate(dateIso, TimeZone.getDefault().id).string()
            val parsed = ApiFootballParser.parseFixturesResponse(raw)
            val (matches, metas) = parsed.data
            if (parsed.errorMessage != null && matches.isEmpty()) {
                Log.w(TAG, "API-Football error ($dateIso): ${parsed.errorMessage}")
                ApiFootballFetchOutcome(null, parsed.errorMessage)
            } else if (matches.isEmpty()) {
                ApiFootballFetchOutcome(emptyList(), null)
            } else {
                metas.forEach { (eventId, meta) ->
                    metaCache[eventId] = meta
                    if (meta.leagueId > 0 && meta.season > 0) {
                        leagueSeasonCache[meta.leagueId] = meta.season
                        val slug = "${ApiFootballParser.SLUG_PREFIX}${meta.leagueId}"
                        leagueInfoCache[slug] = ApiFootballParser.buildLeagueInfoFromMeta(
                            slug = slug,
                            fallbackName = meta.leagueName,
                            country = meta.country
                        )
                    }
                }
                dateCache[dateIso] = TimedEntry(matches, now)
                ApiFootballFetchOutcome(matches, parsed.errorMessage)
            }
        } catch (e: Exception) {
            Log.w(TAG, "API-Football fetch failed ($dateIso): ${e.message}")
            ApiFootballFetchOutcome(null, e.message ?: "Gagal menghubungi API-Football")
        }
    }

    fun filterByRegion(matches: List<MatchSummary>, region: LeagueRegion): List<MatchSummary> =
        when (region) {
            LeagueRegion.ALL -> matches
            LeagueRegion.POPULAR -> matches.filter {
                val id = ApiFootballParser.extractLeagueId(it.leagueSlug)
                (id != null && ApiFootballParser.isPopularLeague(id, it.leagueCountry, it.leagueName)) ||
                    ApiFootballParser.isIndonesiaLeague(it.leagueCountry, it.leagueName)
            }
            LeagueRegion.INDONESIA -> matches.filter {
                ApiFootballParser.isIndonesiaLeague(it.leagueCountry, it.leagueName)
            }
            else -> matches.filter {
                ApiFootballParser.classifyRegion(it.leagueCountry, it.leagueName) == region
            }
        }

    suspend fun fetchIndonesiaLeagues(): List<LeagueInfo> {
        val now = System.currentTimeMillis()
        indonesiaLeaguesCache?.let { entry ->
            if (now - entry.fetchedAtMs < LEAGUES_TTL_MS && entry.value.isNotEmpty()) {
                return entry.value
            }
        }
        return try {
            val raw = api.getLeaguesByCountry("Indonesia").string()
            val (leagues, seasons) = ApiFootballParser.parseLeaguesResponse(raw)
            if (leagues.isNotEmpty()) {
                seasons.forEach { (id, season) -> leagueSeasonCache[id] = season }
                leagues.forEach { info -> leagueInfoCache[info.slug] = info }
                indonesiaLeaguesCache = TimedEntry(leagues, now)
                leagues
            } else {
                leagueInfoCache.values.filter { ApiFootballParser.isIndonesiaLeague(it.country, it.name) }
            }
        } catch (e: Exception) {
            Log.w(TAG, "API-Football Indonesia leagues failed: ${e.message}")
            indonesiaLeaguesCache?.value
                ?: leagueInfoCache.values.filter { ApiFootballParser.isIndonesiaLeague(it.country, it.name) }
        }
    }

    fun getLeagueInfo(slug: String): LeagueInfo? = leagueInfoCache[slug]

    suspend fun fetchLeagueFixtures(leagueSlug: String): List<MatchSummary> {
        val leagueId = ApiFootballParser.extractLeagueId(leagueSlug) ?: return emptyList()
        val cachedFromDates = dateCache.values
            .flatMap { it.value }
            .filter { it.leagueSlug == leagueSlug }
            .distinctBy { it.eventId }

        val season = leagueSeasonCache[leagueId] ?: Calendar.getInstance().get(Calendar.YEAR)
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val fromIso = fmt.format(Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -2) }.time)
        val toIso = fmt.format(Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 5) }.time)

        return try {
            val raw = api.getFixturesByLeagueRange(leagueId, fromIso, toIso, season).string()
            val parsed = ApiFootballParser.parseFixturesResponse(raw)
            val (matches, metas) = parsed.data
            metas.forEach { (id, m) -> metaCache[id] = m }
            if (matches.isNotEmpty()) matches else cachedFromDates
        } catch (e: Exception) {
            Log.w(TAG, "API-Football league range failed ($leagueSlug): ${e.message}")
            cachedFromDates
        }
    }

    suspend fun fetchStandings(leagueSlug: String, forceRefresh: Boolean): List<StandingRow> {
        val leagueId = ApiFootballParser.extractLeagueId(leagueSlug) ?: return emptyList()
        val now = System.currentTimeMillis()
        if (!forceRefresh) {
            standingsCache[leagueSlug]?.let { entry ->
                if (now - entry.fetchedAtMs < STANDINGS_TTL_MS && entry.value.isNotEmpty()) {
                    return entry.value
                }
            }
        }
        val season = leagueSeasonCache[leagueId] ?: Calendar.getInstance().get(Calendar.YEAR)
        return try {
            val raw = api.getStandings(leagueId, season).string()
            val rows = ApiFootballParser.parseStandingsResponse(raw)
            if (rows.isNotEmpty()) {
                standingsCache[leagueSlug] = TimedEntry(rows, now)
            }
            rows
        } catch (e: Exception) {
            Log.w(TAG, "API-Football standings failed ($leagueSlug): ${e.message}")
            standingsCache[leagueSlug]?.value.orEmpty()
        }
    }

    suspend fun fetchMatchDetail(
        eventId: String,
        leagueSlug: String,
        cachedSummary: MatchSummary?,
        aiRepository: AiPredictionRepository
    ): MatchDetail {
        val now = System.currentTimeMillis()
        detailCache[eventId]?.let { entry ->
            if (now - entry.fetchedAtMs < DETAIL_TTL_MS) {
                return entry.value
            }
        }

        val fixtureId = ApiFootballParser.extractFixtureId(eventId)
            ?: throw IllegalStateException("ID pertandingan API-Football tidak valid: $eventId")

        val baseSummary = cachedSummary ?: run {
            val raw = api.getFixtureById(fixtureId).string()
            val parsed = ApiFootballParser.parseFixturesResponse(raw)
            parsed.data.second.forEach { (id, m) -> metaCache[id] = m }
            parsed.data.first.firstOrNull()
        } ?: throw IllegalStateException("Data pertandingan tidak ditemukan untuk ID $eventId")

        val meta = metaCache[eventId]
        val homeId = baseSummary.homeTeam.id
        val awayId = baseSummary.awayTeam.id

        // Fetch statistics, H2H (last 5), and lineups in parallel = 3 quota requests max
        val (statsPair, h2hList, lineupsPair) = coroutineScope {
            val statsJob = async {
                if (baseSummary.state == MatchState.PRE) null to null
                else try {
                    val raw = api.getFixtureStatistics(fixtureId).string()
                    ApiFootballParser.parseStatisticsResponse(raw, homeId)
                } catch (e: Exception) {
                    Log.w(TAG, "API-Football stats failed ($fixtureId): ${e.message}")
                    null to null
                }
            }
            val h2hJob = async {
                if (homeId.isBlank() || awayId.isBlank()) emptyList<H2HMatch>()
                else try {
                    val raw = api.getHeadToHead("$homeId-$awayId", last = 5).string()
                    ApiFootballParser.parseH2HResponse(raw, homeId)
                } catch (e: Exception) {
                    Log.w(TAG, "API-Football H2H failed ($homeId-$awayId): ${e.message}")
                    emptyList()
                }
            }
            val lineupsJob = async {
                try {
                    val raw = api.getFixtureLineups(fixtureId).string()
                    ApiFootballParser.parseLineupsResponse(raw, homeId)
                } catch (e: Exception) {
                    Log.w(TAG, "API-Football lineups failed ($fixtureId): ${e.message}")
                    emptyList<PlayerStat>() to emptyList()
                }
            }
            Triple(statsJob.await(), h2hJob.await(), lineupsJob.await())
        }

        // Reuse cached standings without burning extra quota when opening match details
        val cachedStandings = standingsCache[leagueSlug]?.value.orEmpty()
        val homeStanding = cachedStandings.firstOrNull { it.teamId == homeId }
        val awayStanding = cachedStandings.firstOrNull { it.teamId == awayId }

        val homeStats = enrichWithStanding(statsPair.first ?: TeamMatchStats(), homeStanding)
        val awayStats = enrichWithStanding(statsPair.second ?: TeamMatchStats(), awayStanding)

        val prediction = PredictionEngine.computePrediction(
            summary = baseSummary,
            homeStats = homeStats,
            awayStats = awayStats,
            h2hLast5 = h2hList,
            homeStanding = homeStanding,
            awayStanding = awayStanding,
            allPlayers = lineupsPair.first + lineupsPair.second
        )
        val aiInsight = aiRepository.generateTacticalInsight(baseSummary, prediction)

        val detail = MatchDetail(
            summary = baseSummary,
            venue = meta?.venue?.ifBlank { baseSummary.venue } ?: baseSummary.venue,
            city = meta?.city.orEmpty(),
            referee = meta?.referee.orEmpty(),
            attendance = null,
            homeStats = homeStats,
            awayStats = awayStats,
            h2hLast5 = h2hList,
            homeRecentForm = emptyList(),
            awayRecentForm = emptyList(),
            homePlayers = lineupsPair.first,
            awayPlayers = lineupsPair.second,
            homeStanding = homeStanding,
            awayStanding = awayStanding,
            prediction = prediction,
            aiInsight = aiInsight
        )
        detailCache[eventId] = TimedEntry(detail, now)
        return detail
    }

    private fun enrichWithStanding(base: TeamMatchStats, standing: StandingRow?): TeamMatchStats {
        if (standing == null || standing.played <= 0) return base
        return base.copy(
            goalsForAvg = standing.goalsFor.toDouble() / standing.played,
            goalsAgainstAvg = standing.goalsAgainst.toDouble() / standing.played,
            winRatePct = (standing.wins.toDouble() / standing.played) * 100.0,
            recentMatchesCount = standing.played
        )
    }

    companion object {
        private const val TAG = "ApiFootballCoord"
        private const val TODAY_TTL_MS = 90_000L // 90 seconds
        private const val OTHER_DAY_TTL_MS = 15 * 60_000L // 15 minutes
        private const val DETAIL_TTL_MS = 2 * 60_000L // 2 minutes
        private const val STANDINGS_TTL_MS = 30 * 60_000L // 30 minutes
        private const val LEAGUES_TTL_MS = 24 * 60 * 60_000L // 24 hours
    }
}
