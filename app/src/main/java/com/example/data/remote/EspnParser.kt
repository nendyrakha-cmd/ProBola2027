package com.example.data.remote

import com.example.data.model.H2HMatch
import com.example.data.model.LeagueCatalog
import com.example.data.model.MatchState
import com.example.data.model.MatchSummary
import com.example.data.model.PlayerStat
import com.example.data.model.StandingRow
import com.example.data.model.TeamInfo
import com.example.data.model.TeamMatchStats
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

data class ParsedSummary(
    val venue: String,
    val city: String,
    val referee: String,
    val attendance: Int?,
    val homeBoxStats: TeamMatchStats?,
    val awayBoxStats: TeamMatchStats?,
    val h2hGames: List<H2HMatch>,
    val homePlayers: List<PlayerStat>,
    val awayPlayers: List<PlayerStat>,
    val liveStatusLabel: String?,
    val liveState: MatchState?,
    val elapsedMinute: Int?,
    val homeScore: Int?,
    val awayScore: Int?,
    val espnWinProbHome: Double?,
    val espnWinProbDraw: Double?,
    val espnWinProbAway: Double?
)

object EspnParser {

    fun parseScoreboard(jsonStr: String, leagueSlug: String): List<MatchSummary> {
        val root = JSONObject(jsonStr)
        val events = root.optJSONArray("events") ?: return emptyList()
        val leagueMeta = LeagueCatalog.getLeague(leagueSlug)
        val leagueName = root.optJSONArray("leagues")
            ?.optJSONObject(0)
            ?.optString("name")
            ?.takeIf { it.isNotBlank() }
            ?: leagueMeta.name

        val result = mutableListOf<MatchSummary>()
        for (i in 0 until events.length()) {
            val event = events.optJSONObject(i) ?: continue
            parseScoreboardEvent(
                event = event,
                leagueSlug = leagueSlug,
                leagueName = leagueName,
                country = leagueMeta.country,
                countryCode = leagueMeta.countryCode
            )?.let { result.add(it) }
        }
        return result
    }

    /**
     * Parses ESPN's global catch-all feed (`apis/site/v2/sports/soccer/all/scoreboard`),
     * resolving each event's league slug, display name, and country code defensively.
     */
    fun parseGlobalScoreboard(jsonStr: String): List<MatchSummary> {
        val root = JSONObject(jsonStr)
        val events = root.optJSONArray("events") ?: return emptyList()

        // Build lookup map from root "leagues" array when provided by ESPN
        val rootLeagueNamesBySlug = mutableMapOf<String, String>()
        val rootLeagueAbbrevBySlug = mutableMapOf<String, String>()
        val rootLeagues = root.optJSONArray("leagues")
        if (rootLeagues != null) {
            for (i in 0 until rootLeagues.length()) {
                val lg = rootLeagues.optJSONObject(i) ?: continue
                val slug = lg.optString("slug").takeIf { it.isNotBlank() } ?: continue
                lg.optString("name").takeIf { it.isNotBlank() }?.let { rootLeagueNamesBySlug[slug] = it }
                lg.optString("abbreviation").takeIf { it.isNotBlank() }?.let { rootLeagueAbbrevBySlug[slug] = it }
            }
        }

        val result = mutableListOf<MatchSummary>()
        for (i in 0 until events.length()) {
            val event = events.optJSONObject(i) ?: continue
            val comp = event.optJSONArray("competitions")?.optJSONObject(0)
            val resolvedSlug = resolveLeagueSlug(event, comp)
            val catalogInfo = LeagueCatalog.bySlug[resolvedSlug]

            val rawLeagueName = event.optJSONObject("league")?.optString("name")
                ?.takeIf { it.isNotBlank() }
                ?: comp?.optJSONObject("league")?.optString("name")?.takeIf { it.isNotBlank() }
                ?: event.optJSONObject("season")?.optString("slug")?.let { rootLeagueNamesBySlug[it] }
                ?: rootLeagueNamesBySlug[resolvedSlug]
                ?: event.optString("shortName").takeIf { it.contains(" - ") }?.substringBefore(" - ")?.trim()
                ?: catalogInfo?.name
                ?: resolvedSlug.ifBlank { "Sepak Bola Dunia" }

            val leagueSlug = resolvedSlug.ifBlank { "global.soccer" }
            val leagueName = catalogInfo?.name ?: rawLeagueName
            val country = catalogInfo?.country ?: "Internasional"
            val countryCode = catalogInfo?.countryCode
                ?: rootLeagueAbbrevBySlug[leagueSlug]?.take(4)?.uppercase(Locale.US)
                ?: deriveCountryCode(leagueSlug)

            parseScoreboardEvent(
                event = event,
                leagueSlug = leagueSlug,
                leagueName = leagueName,
                country = country,
                countryCode = countryCode
            )?.let { result.add(it) }
        }
        return result
    }

    private fun resolveLeagueSlug(event: JSONObject, comp: JSONObject?): String {
        // 1. Direct league object
        event.optJSONObject("league")?.optString("slug")?.takeIf { it.isNotBlank() }?.let { return it }
        comp?.optJSONObject("league")?.optString("slug")?.takeIf { it.isNotBlank() }?.let { return it }

        // 2. Links array (ESPN often embeds /soccer/league/_/name/<slug> or /soccer/table/_/league/<slug>)
        val links = event.optJSONArray("links")
        if (links != null) {
            val leagueParamRegex = Regex("/league/([a-z0-9_.]+)")
            val pathRegex = Regex("/soccer/([a-z0-9_.]+)/")
            val excluded = setOf("match", "game", "report", "commentary", "boxscore", "stats", "team", "league", "table", "all", "scoreboard", "summary", "lineups", "fixtures", "standings")
            for (i in 0 until links.length()) {
                val href = links.optJSONObject(i)?.optString("href").orEmpty()
                val fromParam = leagueParamRegex.find(href)?.groupValues?.getOrNull(1)
                if (!fromParam.isNullOrBlank() && fromParam !in excluded) {
                    return fromParam
                }
                val fromPath = pathRegex.find(href)?.groupValues?.getOrNull(1)
                if (!fromPath.isNullOrBlank() && fromPath !in excluded) {
                    return fromPath
                }
            }
        }

        // 3. Season slug (only accept if catalog match or dotted slug format)
        val seasonSlug = event.optJSONObject("season")?.optString("slug").orEmpty()
        if (seasonSlug.isNotBlank() && (LeagueCatalog.bySlug.containsKey(seasonSlug) || seasonSlug.contains('.'))) {
            return seasonSlug
        }

        // 4. Midsize/slug on event
        event.optString("leagueSlug").takeIf { it.isNotBlank() }?.let { return it }

        // 5. Fallback to UID league marker if nothing else matches
        val uid = event.optString("uid")
        val uidLeague = Regex("~l:(\\d+)").find(uid)?.groupValues?.getOrNull(1)
        if (!uidLeague.isNullOrBlank()) {
            return "espn.l$uidLeague"
        }

        return ""
    }

    private fun deriveCountryCode(slug: String): String {
        val prefix = slug.substringBefore('.').uppercase(Locale.US)
        return when {
            prefix.isBlank() || prefix == "ESPN" || prefix == "GLOBAL" -> "INT"
            prefix.length in 2..4 -> prefix
            else -> prefix.take(3)
        }
    }

    private fun parseScoreboardEvent(
        event: JSONObject,
        leagueSlug: String,
        leagueName: String,
        country: String,
        countryCode: String
    ): MatchSummary? {
        val eventId = event.optString("id").takeIf { it.isNotBlank() } ?: return null
        val comp = event.optJSONArray("competitions")?.optJSONObject(0) ?: return null
        val competitors = comp.optJSONArray("competitors") ?: return null
        if (competitors.length() < 2) return null

        var homeObj: JSONObject? = null
        var awayObj: JSONObject? = null
        for (c in 0 until competitors.length()) {
            val item = competitors.optJSONObject(c) ?: continue
            if (item.optString("homeAway") == "home") homeObj = item
            else awayObj = item
        }
        if (homeObj == null || awayObj == null) {
            homeObj = competitors.optJSONObject(0)
            awayObj = competitors.optJSONObject(1)
        }
        if (homeObj == null || awayObj == null) return null

        val statusObj = event.optJSONObject("status") ?: comp.optJSONObject("status")
        val statusType = statusObj?.optJSONObject("type")
        val stateStr = statusType?.optString("state").orEmpty()
        val state = when (stateStr) {
            "in" -> MatchState.LIVE
            "post" -> MatchState.POST
            else -> MatchState.PRE
        }
        val displayClock = statusObj?.optString("displayClock").orEmpty()
        val shortDetail = statusType?.optString("shortDetail").orEmpty()
        val elapsedMinute = parseMinute(displayClock.ifBlank { shortDetail })
        val isoDate = event.optString("date").ifBlank { comp.optString("date") }
        val (timeDisp, dateDisp) = formatIsoDate(isoDate)

        val statusLabel = when (state) {
            MatchState.LIVE -> if (displayClock.isNotBlank()) displayClock else shortDetail.ifBlank { "LIVE" }
            MatchState.POST -> when {
                shortDetail.contains("PEN", ignoreCase = true) -> "PEN"
                shortDetail.contains("AET", ignoreCase = true) -> "AET"
                else -> "FT"
            }
            MatchState.PRE -> timeDisp
        }

        val venueObj = comp.optJSONObject("venue")
        val venueName = venueObj?.optString("fullName").orEmpty()

        return MatchSummary(
            eventId = eventId,
            leagueSlug = leagueSlug,
            leagueName = leagueName,
            leagueCountry = country,
            leagueCountryCode = countryCode,
            homeTeam = parseTeam(homeObj, state != MatchState.PRE),
            awayTeam = parseTeam(awayObj, state != MatchState.PRE),
            kickoffIso = isoDate,
            kickoffTimeDisplay = timeDisp,
            dateDisplay = dateDisp,
            state = state,
            statusLabel = statusLabel,
            elapsedMinute = elapsedMinute,
            venue = venueName
        )
    }

    private fun parseTeam(obj: JSONObject, includeScore: Boolean): TeamInfo {
        val team = obj.optJSONObject("team") ?: JSONObject()
        val id = team.optString("id").ifBlank { obj.optString("id") }
        val name = team.optString("displayName")
            .ifBlank { team.optString("name") }
            .ifBlank { "Tim" }
        val shortName = team.optString("shortDisplayName")
            .ifBlank { name }
        val abbr = team.optString("abbreviation")
            .ifBlank { shortName.take(3).uppercase(Locale.US) }
        val logo = team.optString("logo")
            .takeIf { it.isNotBlank() }
            ?: team.optJSONArray("logos")?.optJSONObject(0)?.optString("href")?.takeIf { it.isNotBlank() }
        val scoreStr = obj.optString("score")
        val score = if (includeScore && scoreStr.isNotBlank()) scoreStr.toDoubleOrNull()?.toInt() else null
        val form = obj.optString("form")
        val record = obj.optJSONArray("records")?.optJSONObject(0)?.optString("summary").orEmpty()
        val color = team.optString("color").takeIf { it.isNotBlank() }

        return TeamInfo(
            id = id,
            name = name,
            shortName = shortName,
            abbreviation = abbr,
            logoUrl = logo,
            score = score,
            form = form,
            record = record,
            primaryColorHex = color
        )
    }

    fun parseSummary(jsonStr: String, homeTeamId: String, homeTeamName: String, awayTeamName: String): ParsedSummary {
        val root = JSONObject(jsonStr)
        val gameInfo = root.optJSONObject("gameInfo")
        val venueObj = gameInfo?.optJSONObject("venue")
        val venue = venueObj?.optString("fullName").orEmpty()
        val city = venueObj?.optJSONObject("address")?.optString("city").orEmpty()
        val attendance = gameInfo?.optInt("attendance")?.takeIf { it > 0 }
        val officials = gameInfo?.optJSONArray("officials")
        val referee = officials?.optJSONObject(0)?.optString("displayName").orEmpty()

        // Header status & score
        val headerComp = root.optJSONObject("header")?.optJSONArray("competitions")?.optJSONObject(0)
        val headerStatus = headerComp?.optJSONObject("status")
        val stateStr = headerStatus?.optJSONObject("type")?.optString("state")
        val liveState = when (stateStr) {
            "in" -> MatchState.LIVE
            "post" -> MatchState.POST
            "pre" -> MatchState.PRE
            else -> null
        }
        val clock = headerStatus?.optString("displayClock").orEmpty()
        val shortDetail = headerStatus?.optJSONObject("type")?.optString("shortDetail").orEmpty()
        val elapsedMinute = parseMinute(clock.ifBlank { shortDetail }).takeIf { it > 0 }
        val liveStatusLabel = when (liveState) {
            MatchState.LIVE -> clock.ifBlank { shortDetail.ifBlank { "LIVE" } }
            MatchState.POST -> "FT"
            else -> null
        }

        var homeScore: Int? = null
        var awayScore: Int? = null
        headerComp?.optJSONArray("competitors")?.let { comps ->
            for (i in 0 until comps.length()) {
                val c = comps.optJSONObject(i) ?: continue
                val s = c.optString("score").toDoubleOrNull()?.toInt()
                if (c.optString("homeAway") == "home" || c.optString("id") == homeTeamId) homeScore = s
                else awayScore = s
            }
        }

        // Boxscore team stats
        var homeBox: TeamMatchStats? = null
        var awayBox: TeamMatchStats? = null
        val boxTeams = root.optJSONObject("boxscore")?.optJSONArray("teams")
        if (boxTeams != null) {
            for (i in 0 until boxTeams.length()) {
                val bt = boxTeams.optJSONObject(i) ?: continue
                val tid = bt.optJSONObject("team")?.optString("id").orEmpty()
                val homeAway = bt.optString("homeAway")
                val statsMap = parseStatArray(bt.optJSONArray("statistics"))
                val parsed = TeamMatchStats(
                    possessionPct = statsMap["possessionPct"] ?: statsMap["possession"] ?: 50.0,
                    totalShots = (statsMap["totalShots"] ?: 0.0).toInt(),
                    shotsOnTarget = (statsMap["shotsOnTarget"] ?: 0.0).toInt(),
                    wonCorners = (statsMap["wonCorners"] ?: statsMap["cornerKicks"] ?: 0.0).toInt(),
                    foulsCommitted = (statsMap["foulsCommitted"] ?: 0.0).toInt(),
                    yellowCards = (statsMap["yellowCards"] ?: 0.0).toInt(),
                    redCards = (statsMap["redCards"] ?: 0.0).toInt(),
                    saves = (statsMap["saves"] ?: 0.0).toInt(),
                    offsides = (statsMap["offsides"] ?: 0.0).toInt(),
                    hasLiveBoxscore = statsMap.isNotEmpty()
                )
                if (tid == homeTeamId || homeAway == "home") homeBox = parsed
                else awayBox = parsed
            }
        }

        // H2H games
        val h2hList = mutableListOf<H2HMatch>()
        val h2hArray = root.optJSONArray("headToHeadGames")
        if (h2hArray != null) {
            for (i in 0 until h2hArray.length()) {
                val block = h2hArray.optJSONObject(i) ?: continue
                val events = block.optJSONArray("events") ?: continue
                for (j in 0 until events.length()) {
                    val ev = events.optJSONObject(j) ?: continue
                    val scoreStr = ev.optString("score")
                    val parsedH2h = parseH2hEvent(ev, scoreStr, homeTeamId, homeTeamName, awayTeamName)
                    if (parsedH2h != null) h2hList.add(parsedH2h)
                }
            }
        }

        // Rosters (live match players)
        val homePlayers = mutableListOf<PlayerStat>()
        val awayPlayers = mutableListOf<PlayerStat>()
        val rosters = root.optJSONArray("rosters")
        if (rosters != null) {
            for (i in 0 until rosters.length()) {
                val r = rosters.optJSONObject(i) ?: continue
                val isHome = r.optString("homeAway") == "home" || r.optJSONObject("team")?.optString("id") == homeTeamId
                val rosterEntries = r.optJSONArray("roster") ?: continue
                for (j in 0 until rosterEntries.length()) {
                    val entry = rosterEntries.optJSONObject(j) ?: continue
                    val player = parseRosterEntry(entry, isHome)
                    if (player != null) {
                        if (isHome) homePlayers.add(player) else awayPlayers.add(player)
                    }
                }
            }
        }

        // ESPN predictor / winprobability if present
        var probH: Double? = null
        var probD: Double? = null
        var probA: Double? = null
        val predictor = root.optJSONObject("predictor")
        if (predictor != null) {
            probH = predictor.optJSONObject("homeTeam")?.optString("gameProjection")?.toDoubleOrNull()
            probA = predictor.optJSONObject("awayTeam")?.optString("gameProjection")?.toDoubleOrNull()
            if (probH != null && probA != null) {
                probD = (100.0 - probH - probA).coerceAtLeast(5.0)
            }
        }

        return ParsedSummary(
            venue = venue,
            city = city,
            referee = referee,
            attendance = attendance,
            homeBoxStats = homeBox,
            awayBoxStats = awayBox,
            h2hGames = h2hList.distinctBy { "${it.dateDisplay}-${it.homeTeamName}-${it.awayTeamName}" }.take(5),
            homePlayers = homePlayers,
            awayPlayers = awayPlayers,
            liveStatusLabel = liveStatusLabel,
            liveState = liveState,
            elapsedMinute = elapsedMinute,
            homeScore = homeScore,
            awayScore = awayScore,
            espnWinProbHome = probH,
            espnWinProbDraw = probD,
            espnWinProbAway = probA
        )
    }

    private fun parseH2hEvent(
        ev: JSONObject,
        scoreStr: String,
        currentHomeId: String,
        currentHomeName: String,
        currentAwayName: String
    ): H2HMatch? {
        val dateIso = ev.optString("gameDate").ifBlank { ev.optString("date") }
        val (_, dateDisp) = formatIsoDate(dateIso)
        val leagueName = ev.optString("leagueName").ifBlank { "Kompetisi" }

        val competitors = ev.optJSONArray("competitors")
        if (competitors != null && competitors.length() >= 2) {
            val c0 = competitors.optJSONObject(0) ?: return null
            val c1 = competitors.optJSONObject(1) ?: return null
            val hObj = if (c0.optString("homeAway") == "home") c0 else c1
            val aObj = if (hObj === c0) c1 else c0
            val hScore = hObj.optString("score").toDoubleOrNull()?.toInt() ?: return null
            val aScore = aObj.optString("score").toDoubleOrNull()?.toInt() ?: return null
            val hName = hObj.optJSONObject("team")?.optString("shortDisplayName")
                ?: hObj.optJSONObject("team")?.optString("displayName")
                ?: currentHomeName
            val aName = aObj.optJSONObject("team")?.optString("shortDisplayName")
                ?: aObj.optJSONObject("team")?.optString("displayName")
                ?: currentAwayName
            val hId = hObj.optJSONObject("team")?.optString("id").orEmpty()
            val resultTag = when {
                hScore == aScore -> "D"
                hId == currentHomeId && hScore > aScore -> "H"
                hId != currentHomeId && aScore > hScore -> "H"
                else -> "A"
            }
            return H2HMatch(dateDisp, leagueName, hName, aName, hScore, aScore, resultTag)
        }

        // Parse simple "2-1" score string format if competitors missing
        val parts = scoreStr.split("-", "–").mapNotNull { it.trim().toIntOrNull() }
        if (parts.size == 2) {
            val atVs = ev.optString("atVs")
            val homeWon = parts[0] > parts[1]
            val draw = parts[0] == parts[1]
            val tag = if (draw) "D" else if (homeWon) "H" else "A"
            val hName = if (atVs == "@") currentAwayName else currentHomeName
            val aName = if (atVs == "@") currentHomeName else currentAwayName
            return H2HMatch(dateDisp, leagueName, hName, aName, parts[0], parts[1], tag)
        }
        return null
    }

    private fun parseRosterEntry(entry: JSONObject, isHome: Boolean): PlayerStat? {
        val athlete = entry.optJSONObject("athlete") ?: return null
        val id = athlete.optString("id").ifBlank { athlete.optString("displayName") }
        val name = athlete.optString("displayName").ifBlank { return null }
        val jersey = entry.optString("jersey").ifBlank { athlete.optString("jersey") }
        val posObj = entry.optJSONObject("position") ?: athlete.optJSONObject("position")
        val posName = posObj?.optString("displayName").orEmpty().ifBlank { "Pemain" }
        val posAbbr = posObj?.optString("abbreviation").orEmpty().ifBlank { "P" }
        val starter = entry.optBoolean("starter", false)
        val photo = athlete.optJSONObject("headshot")?.optString("href")?.takeIf { it.isNotBlank() }
        val stats = parseStatArray(entry.optJSONArray("stats"))

        return PlayerStat(
            id = id,
            name = name,
            jersey = jersey,
            position = posName,
            positionAbbr = posAbbr,
            isHome = isHome,
            starter = starter,
            goals = (stats["totalGoals"] ?: stats["goals"] ?: 0.0).toInt(),
            assists = (stats["goalAssists"] ?: stats["assists"] ?: 0.0).toInt(),
            shots = (stats["totalShots"] ?: 0.0).toInt(),
            shotsOnTarget = (stats["shotsOnTarget"] ?: 0.0).toInt(),
            foulsCommitted = (stats["foulsCommitted"] ?: 0.0).toInt(),
            foulsSuffered = (stats["foulsSuffered"] ?: 0.0).toInt(),
            yellowCards = (stats["yellowCards"] ?: 0.0).toInt(),
            redCards = (stats["redCards"] ?: 0.0).toInt(),
            saves = (stats["saves"] ?: 0.0).toInt(),
            appearances = (stats["appearances"] ?: 0.0).toInt(),
            photoUrl = photo
        )
    }

    fun parseTeamScheduleForm(jsonStr: String, teamId: String): Pair<List<H2HMatch>, TeamMatchStats> {
        val root = JSONObject(jsonStr)
        val events = root.optJSONArray("events") ?: return emptyList<H2HMatch>() to TeamMatchStats()
        val completed = mutableListOf<H2HMatch>()
        var gfTotal = 0
        var gaTotal = 0
        var wins = 0

        for (i in 0 until events.length()) {
            val ev = events.optJSONObject(i) ?: continue
            val comp = ev.optJSONArray("competitions")?.optJSONObject(0) ?: continue
            val state = comp.optJSONObject("status")?.optJSONObject("type")?.optString("state")
            if (state != "post") continue
            val competitors = comp.optJSONArray("competitors") ?: continue
            if (competitors.length() < 2) continue

            val c0 = competitors.optJSONObject(0) ?: continue
            val c1 = competitors.optJSONObject(1) ?: continue
            val hObj = if (c0.optString("homeAway") == "home") c0 else c1
            val aObj = if (hObj === c0) c1 else c0

            val hs = hObj.optJSONObject("score")?.optDouble("value")?.toInt()
                ?: hObj.optString("score").toDoubleOrNull()?.toInt() ?: continue
            val ascore = aObj.optJSONObject("score")?.optDouble("value")?.toInt()
                ?: aObj.optString("score").toDoubleOrNull()?.toInt() ?: continue

            val hName = hObj.optJSONObject("team")?.optString("shortDisplayName")
                ?: hObj.optJSONObject("team")?.optString("displayName") ?: "Home"
            val aName = aObj.optJSONObject("team")?.optString("shortDisplayName")
                ?: aObj.optJSONObject("team")?.optString("displayName") ?: "Away"

            val isTeamHome = hObj.optJSONObject("team")?.optString("id") == teamId || hObj.optString("id") == teamId
            val teamScore = if (isTeamHome) hs else ascore
            val oppScore = if (isTeamHome) ascore else hs
            gfTotal += teamScore
            gaTotal += oppScore
            if (teamScore > oppScore) wins++

            val tag = when {
                teamScore > oppScore -> "W"
                teamScore == oppScore -> "D"
                else -> "L"
            }
            val (_, dateDisp) = formatIsoDate(ev.optString("date"))
            val leagueName = ev.optJSONObject("league")?.optString("name")
                ?: ev.optString("seasonType")
                ?: "Liga"

            completed.add(H2HMatch(dateDisp, leagueName, hName, aName, hs, ascore, tag))
        }

        val recent5 = completed.takeLast(5).reversed()
        val sampleCount = completed.takeLast(10).size.coerceAtLeast(1)
        val gfAvg = gfTotal.toDouble() / completed.size.coerceAtLeast(1)
        val gaAvg = gaTotal.toDouble() / completed.size.coerceAtLeast(1)
        val winRate = (wins.toDouble() / completed.size.coerceAtLeast(1)) * 100.0

        val derivedStats = TeamMatchStats(
            goalsForAvg = if (completed.isNotEmpty()) gfAvg else 1.35,
            goalsAgainstAvg = if (completed.isNotEmpty()) gaAvg else 1.30,
            winRatePct = if (completed.isNotEmpty()) winRate else 38.0,
            recentMatchesCount = completed.size.coerceAtMost(sampleCount)
        )
        return recent5 to derivedStats
    }

    fun parseTeamRoster(jsonStr: String, isHome: Boolean): List<PlayerStat> {
        val root = JSONObject(jsonStr)
        val athletes = root.optJSONArray("athletes") ?: return emptyList()
        val list = mutableListOf<PlayerStat>()
        for (i in 0 until athletes.length()) {
            val a = athletes.optJSONObject(i) ?: continue
            // Some ESPN responses group athletes by position via "items"
            val nested = a.optJSONArray("items")
            if (nested != null) {
                for (j in 0 until nested.length()) {
                    val p = nested.optJSONObject(j) ?: continue
                    parseSquadAthlete(p, isHome)?.let { list.add(it) }
                }
            } else {
                parseSquadAthlete(a, isHome)?.let { list.add(it) }
            }
        }
        return list.take(26)
    }

    private fun parseSquadAthlete(a: JSONObject, isHome: Boolean): PlayerStat? {
        val id = a.optString("id").ifBlank { a.optString("displayName") }
        val name = a.optString("displayName").ifBlank { a.optString("fullName") }.ifBlank { return null }
        val jersey = a.optString("jersey")
        val posObj = a.optJSONObject("position")
        val posName = posObj?.optString("displayName").orEmpty().ifBlank { "Pemain" }
        val posAbbr = posObj?.optString("abbreviation").orEmpty().ifBlank { "P" }
        val photo = a.optJSONObject("headshot")?.optString("href")?.takeIf { it.isNotBlank() }
        val citizenship = a.optString("citizenship").ifBlank { a.optJSONObject("flag")?.optString("alt").orEmpty() }
        return PlayerStat(
            id = id,
            name = name,
            jersey = jersey,
            position = posName,
            positionAbbr = posAbbr,
            isHome = isHome,
            starter = false,
            photoUrl = photo,
            note = citizenship
        )
    }

    fun parseStandings(jsonStr: String): List<StandingRow> {
        val root = JSONObject(jsonStr)
        val children = root.optJSONArray("children")
        val entries: JSONArray? = children?.optJSONObject(0)
            ?.optJSONObject("standings")
            ?.optJSONArray("entries")
            ?: root.optJSONObject("standings")?.optJSONArray("entries")

        if (entries == null) return emptyList()
        val rows = mutableListOf<StandingRow>()
        for (i in 0 until entries.length()) {
            val e = entries.optJSONObject(i) ?: continue
            val team = e.optJSONObject("team") ?: continue
            val statsArr = e.optJSONArray("stats") ?: JSONArray()
            val statsMap = mutableMapOf<String, Double>()
            for (s in 0 until statsArr.length()) {
                val st = statsArr.optJSONObject(s) ?: continue
                val key = st.optString("name")
                val v = st.optDouble("value")
                if (key.isNotBlank() && !v.isNaN()) statsMap[key] = v
            }
            val logo = team.optJSONArray("logos")?.optJSONObject(0)?.optString("href")?.takeIf { it.isNotBlank() }
            rows.add(
                StandingRow(
                    rank = (statsMap["rank"] ?: (i + 1).toDouble()).toInt(),
                    teamId = team.optString("id"),
                    teamName = team.optString("displayName").ifBlank { team.optString("name") },
                    teamAbbr = team.optString("abbreviation"),
                    teamLogoUrl = logo,
                    played = (statsMap["gamesPlayed"] ?: 0.0).toInt(),
                    wins = (statsMap["wins"] ?: 0.0).toInt(),
                    draws = (statsMap["ties"] ?: 0.0).toInt(),
                    losses = (statsMap["losses"] ?: 0.0).toInt(),
                    goalsFor = (statsMap["pointsFor"] ?: 0.0).toInt(),
                    goalsAgainst = (statsMap["pointsAgainst"] ?: 0.0).toInt(),
                    goalDiff = (statsMap["pointDifferential"] ?: 0.0).toInt(),
                    points = (statsMap["points"] ?: 0.0).toInt()
                )
            )
        }
        return rows.sortedBy { it.rank }
    }

    private fun parseStatArray(arr: JSONArray?): Map<String, Double> {
        if (arr == null) return emptyMap()
        val map = mutableMapOf<String, Double>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val name = obj.optString("name").ifBlank { continue }
            val valueStr = obj.optString("displayValue").ifBlank { obj.optString("value") }
            val numeric = valueStr.replace("%", "").trim().toDoubleOrNull()
            if (numeric != null) map[name] = numeric
            else if (obj.has("value") && !obj.isNull("value")) {
                val dv = obj.optDouble("value")
                if (!dv.isNaN()) map[name] = dv
            }
        }
        return map
    }

    private fun parseMinute(clock: String): Int {
        val match = Regex("(\\d+)").find(clock)
        return match?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 120) ?: 0
    }

    fun formatIsoDate(iso: String): Pair<String, String> {
        if (iso.isBlank()) return "TBD" to ""
        val patterns = listOf("yyyy-MM-dd'T'HH:mm'Z'", "yyyy-MM-dd'T'HH:mm:ss'Z'", "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'")
        for (p in patterns) {
            try {
                val inFmt = SimpleDateFormat(p, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val date = inFmt.parse(iso) ?: continue
                val timeFmt = SimpleDateFormat("HH:mm", Locale.forLanguageTag("id-ID")).apply {
                    timeZone = TimeZone.getDefault()
                }
                val dateFmt = SimpleDateFormat("dd MMM yy", Locale.forLanguageTag("id-ID")).apply {
                    timeZone = TimeZone.getDefault()
                }
                return timeFmt.format(date) to dateFmt.format(date)
            } catch (_: Exception) {
            }
        }
        return iso.take(5) to ""
    }
}
