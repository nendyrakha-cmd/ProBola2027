package com.example.data.remote

import com.example.data.model.H2HMatch
import com.example.data.model.LeagueInfo
import com.example.data.model.LeagueRegion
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

data class ApiFootballFixtureMeta(
    val fixtureId: Int,
    val leagueId: Int,
    val season: Int,
    val leagueName: String,
    val country: String,
    val referee: String,
    val venue: String,
    val city: String
)

data class ApiFootballParseResult<T>(
    val data: T,
    val errorMessage: String? = null
)

object ApiFootballParser {
    const val SLUG_PREFIX = "af."
    const val EVENT_PREFIX = "af_"

    fun isApiFootballSlug(slug: String): Boolean = slug.startsWith(SLUG_PREFIX)
    fun isApiFootballEvent(eventId: String): Boolean = eventId.startsWith(EVENT_PREFIX)

    fun extractLeagueId(slug: String): Int? =
        if (isApiFootballSlug(slug)) slug.removePrefix(SLUG_PREFIX).toIntOrNull() else null

    fun extractFixtureId(eventId: String): Int? =
        if (isApiFootballEvent(eventId)) eventId.removePrefix(EVENT_PREFIX).toIntOrNull() else null

    private val popularLeagueIds = setOf(
        1, 2, 3, 4, 9, 13, 15, 16, 17, 18, // World Cup, UCL, UEL, Euro, Copa America, Libertadores, Club WC, AFC
        39, 40, 45, 48, // England PL, Championship, FA Cup, EFL Cup
        61, 66, // France Ligue 1, Coupe de France
        78, 79, 81, // Germany Bundesliga, 2.BL, DFB Pokal
        88, 94, 103, 113, 119, 144, 179, 203, // NED, POR, NOR, SWE, DEN, BEL, SCO, TUR
        135, 136, 137, // Italy Serie A, Serie B, Coppa Italia
        140, 141, 143, // Spain La Liga, La Liga 2, Copa del Rey
        98, 292, 307, 194, 274, 275, 656, 7552, // Japan J1, Korea K1, Saudi Pro, Indonesia leagues & cups
        253, 262, 71, 128, 848 // MLS, Liga MX, Brazil A, Argentina, UECL
    )

    fun isIndonesiaLeague(country: String, leagueName: String): Boolean {
        val c = country.trim()
        val ln = leagueName.lowercase(Locale.ROOT)
        return c.equals("Indonesia", ignoreCase = true) ||
            ln.contains("indonesia") ||
            ln.contains("piala presiden") ||
            ln.contains("liga nusantara")
    }

    private val europeCountries = setOf(
        "England", "Spain", "Italy", "Germany", "France", "Netherlands", "Portugal", "Turkey",
        "Belgium", "Scotland", "Switzerland", "Austria", "Greece", "Denmark", "Norway", "Sweden",
        "Poland", "Czech-Republic", "Croatia", "Serbia", "Romania", "Ukraine", "Russia", "Hungary",
        "Bulgaria", "Slovakia", "Slovenia", "Finland", "Iceland", "Ireland", "Northern-Ireland",
        "Wales", "Cyprus", "Israel", "Bosnia", "Albania", "Georgia", "Armenia", "Azerbaijan",
        "Belarus", "Estonia", "Latvia", "Lithuania", "Kazakhstan", "Moldova", "Montenegro",
        "North-Macedonia", "Luxembourg", "Malta", "Gibraltar", "Faroe-Islands", "Andorra", "Europe"
    )

    private val asiaCountries = setOf(
        "Indonesia", "Japan", "South-Korea", "Saudi-Arabia", "Qatar", "United-Arab-Emirates",
        "Iran", "Iraq", "Thailand", "Malaysia", "Singapore", "Vietnam", "China", "India",
        "Uzbekistan", "Jordan", "Bahrain", "Kuwait", "Oman", "Syria", "Lebanon", "Philippines",
        "Myanmar", "Cambodia", "Hong-Kong", "Taiwan", "Bangladesh", "Pakistan", "Asia"
    )

    private val americasCountries = setOf(
        "USA", "Mexico", "Brazil", "Argentina", "Colombia", "Chile", "Uruguay", "Peru",
        "Ecuador", "Paraguay", "Venezuela", "Bolivia", "Canada", "Costa-Rica", "Honduras",
        "Panama", "Jamaica", "El-Salvador", "Guatemala", "Trinidad-And-Tobago", "Cuba"
    )

    fun classifyRegion(country: String, leagueName: String): LeagueRegion {
        val c = country.trim()
        val ln = leagueName.lowercase(Locale.ROOT)
        return when {
            c in asiaCountries || ln.contains("afc") || ln.contains("asean") || ln.contains("liga 1") && c == "Indonesia" -> LeagueRegion.ASIA_ID
            c in americasCountries || ln.contains("conmebol") || ln.contains("concacaf") || ln.contains("libertadores") || ln.contains("sudamericana") -> LeagueRegion.AMERICAS
            c in europeCountries || ln.contains("uefa") || ln.contains("champions league") && c == "World" -> LeagueRegion.EUROPE
            else -> LeagueRegion.WORLD
        }
    }

    fun isPopularLeague(leagueId: Int, country: String = "", leagueName: String = ""): Boolean =
        leagueId in popularLeagueIds || isIndonesiaLeague(country, leagueName)

    fun extractError(root: JSONObject): String? {
        val errorsObj = root.optJSONObject("errors")
        if (errorsObj != null && errorsObj.length() > 0) {
            val keys = errorsObj.keys()
            val msgs = mutableListOf<String>()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = errorsObj.optString(k)
                if (v.isNotBlank()) msgs.add(v)
            }
            if (msgs.isNotEmpty()) return msgs.joinToString(" • ")
        }
        val errorsArr = root.optJSONArray("errors")
        if (errorsArr != null && errorsArr.length() > 0) {
            val msgs = mutableListOf<String>()
            for (i in 0 until errorsArr.length()) {
                val v = errorsArr.optString(i)
                if (v.isNotBlank()) msgs.add(v)
            }
            if (msgs.isNotEmpty()) return msgs.joinToString(" • ")
        }
        return null
    }

    fun parseFixturesResponse(jsonStr: String): ApiFootballParseResult<Pair<List<MatchSummary>, Map<String, ApiFootballFixtureMeta>>> {
        val root = JSONObject(jsonStr)
        val err = extractError(root)
        val response = root.optJSONArray("response")
            ?: return ApiFootballParseResult(emptyList<MatchSummary>() to emptyMap(), err)

        val matches = mutableListOf<MatchSummary>()
        val metas = mutableMapOf<String, ApiFootballFixtureMeta>()

        for (i in 0 until response.length()) {
            val item = response.optJSONObject(i) ?: continue
            val fixture = item.optJSONObject("fixture") ?: continue
            val league = item.optJSONObject("league") ?: continue
            val teams = item.optJSONObject("teams") ?: continue
            val goals = item.optJSONObject("goals")
            val homeObj = teams.optJSONObject("home") ?: continue
            val awayObj = teams.optJSONObject("away") ?: continue

            val fixtureId = fixture.optInt("id").takeIf { it > 0 } ?: continue
            val leagueId = league.optInt("id")
            val season = league.optInt("season", 2026)
            val leagueName = league.optString("name").ifBlank { "Liga Dunia" }
            val country = league.optString("country").ifBlank { "Internasional" }
            val countryCode = deriveCountryCode(country)

            val statusObj = fixture.optJSONObject("status")
            val shortStatus = statusObj?.optString("short").orEmpty().uppercase(Locale.US)
            val elapsed = statusObj?.optInt("elapsed", 0) ?: 0
            val state = mapStatusState(shortStatus)

            val isoDate = fixture.optString("date")
            val (timeDisp, dateDisp) = formatIsoOffsetDate(isoDate)
            val statusLabel = when (state) {
                MatchState.LIVE -> when {
                    shortStatus == "HT" -> "HT"
                    shortStatus == "BT" -> "BT"
                    elapsed > 0 -> "$elapsed'"
                    else -> shortStatus.ifBlank { "LIVE" }
                }
                MatchState.POST -> when (shortStatus) {
                    "PEN" -> "PEN"
                    "AET" -> "AET"
                    "CANC", "ABD", "AWD", "WO" -> shortStatus
                    else -> "FT"
                }
                MatchState.PRE -> when (shortStatus) {
                    "PST" -> "Tunda"
                    "TBD" -> "TBD"
                    else -> timeDisp
                }
            }

            val homeScore = if (state != MatchState.PRE && goals != null && !goals.isNull("home")) goals.optInt("home") else null
            val awayScore = if (state != MatchState.PRE && goals != null && !goals.isNull("away")) goals.optInt("away") else null

            val eventId = "$EVENT_PREFIX$fixtureId"
            val leagueSlug = "$SLUG_PREFIX$leagueId"
            val venueObj = fixture.optJSONObject("venue")
            val venueName = venueObj?.optString("name").orEmpty()
            val city = venueObj?.optString("city").orEmpty()
            val referee = fixture.optString("referee").takeUnless { it == "null" }.orEmpty()

            matches.add(
                MatchSummary(
                    eventId = eventId,
                    leagueSlug = leagueSlug,
                    leagueName = if (country != "World" && country != "Internasional" && !leagueName.contains(country, ignoreCase = true)) {
                        "$leagueName ($country)"
                    } else leagueName,
                    leagueCountry = country,
                    leagueCountryCode = countryCode,
                    homeTeam = parseTeamObj(homeObj, homeScore),
                    awayTeam = parseTeamObj(awayObj, awayScore),
                    kickoffIso = isoDate,
                    kickoffTimeDisplay = timeDisp,
                    dateDisplay = dateDisp,
                    state = state,
                    statusLabel = statusLabel,
                    elapsedMinute = elapsed,
                    venue = venueName
                )
            )
            metas[eventId] = ApiFootballFixtureMeta(
                fixtureId = fixtureId,
                leagueId = leagueId,
                season = season,
                leagueName = leagueName,
                country = country,
                referee = referee,
                venue = venueName,
                city = city
            )
        }
        return ApiFootballParseResult(matches to metas, err)
    }

    fun parseStatisticsResponse(jsonStr: String, homeTeamId: String): Pair<TeamMatchStats?, TeamMatchStats?> {
        val root = JSONObject(jsonStr)
        val response = root.optJSONArray("response") ?: return null to null
        var homeStats: TeamMatchStats? = null
        var awayStats: TeamMatchStats? = null

        for (i in 0 until response.length()) {
            val teamEntry = response.optJSONObject(i) ?: continue
            val tid = teamEntry.optJSONObject("team")?.optInt("id")?.toString().orEmpty()
            val statsArr = teamEntry.optJSONArray("statistics") ?: continue
            val map = mutableMapOf<String, Double>()
            for (j in 0 until statsArr.length()) {
                val st = statsArr.optJSONObject(j) ?: continue
                val type = st.optString("type").lowercase(Locale.ROOT)
                val rawVal = st.opt("value")
                val num = when (rawVal) {
                    is Number -> rawVal.toDouble()
                    is String -> rawVal.replace("%", "").trim().toDoubleOrNull()
                    else -> null
                }
                if (num != null) map[type] = num
            }

            val parsed = TeamMatchStats(
                possessionPct = map["ball possession"] ?: 50.0,
                totalShots = (map["total shots"] ?: 0.0).toInt(),
                shotsOnTarget = (map["shots on goal"] ?: 0.0).toInt(),
                wonCorners = (map["corner kicks"] ?: 0.0).toInt(),
                foulsCommitted = (map["fouls"] ?: 0.0).toInt(),
                yellowCards = (map["yellow cards"] ?: 0.0).toInt(),
                redCards = (map["red cards"] ?: 0.0).toInt(),
                saves = (map["goalkeeper saves"] ?: 0.0).toInt(),
                offsides = (map["offsides"] ?: 0.0).toInt(),
                hasLiveBoxscore = map.isNotEmpty()
            )
            if (tid == homeTeamId || (i == 0 && homeStats == null && tid.isBlank())) {
                homeStats = parsed
            } else {
                awayStats = parsed
            }
        }
        return homeStats to awayStats
    }

    fun parseH2HResponse(jsonStr: String, currentHomeTeamId: String): List<H2HMatch> {
        val root = JSONObject(jsonStr)
        val response = root.optJSONArray("response") ?: return emptyList()
        val list = mutableListOf<H2HMatch>()
        for (i in 0 until response.length()) {
            val item = response.optJSONObject(i) ?: continue
            val fixture = item.optJSONObject("fixture") ?: continue
            val leagueName = item.optJSONObject("league")?.optString("name").orEmpty().ifBlank { "Kompetisi" }
            val teams = item.optJSONObject("teams") ?: continue
            val goals = item.optJSONObject("goals") ?: continue
            if (goals.isNull("home") || goals.isNull("away")) continue

            val homeObj = teams.optJSONObject("home") ?: continue
            val awayObj = teams.optJSONObject("away") ?: continue
            val hId = homeObj.optInt("id").toString()
            val hName = homeObj.optString("name").ifBlank { "Home" }
            val aName = awayObj.optString("name").ifBlank { "Away" }
            val hScore = goals.optInt("home")
            val aScore = goals.optInt("away")
            val (_, dateDisp) = formatIsoOffsetDate(fixture.optString("date"))

            val tag = when {
                hScore == aScore -> "D"
                hId == currentHomeTeamId && hScore > aScore -> "H"
                hId != currentHomeTeamId && aScore > hScore -> "H"
                else -> "A"
            }
            list.add(H2HMatch(dateDisp, leagueName, hName, aName, hScore, aScore, tag))
        }
        return list.take(5)
    }

    fun parseLineupsResponse(jsonStr: String, homeTeamId: String): Pair<List<PlayerStat>, List<PlayerStat>> {
        val root = JSONObject(jsonStr)
        val response = root.optJSONArray("response") ?: return emptyList<PlayerStat>() to emptyList()
        val homePlayers = mutableListOf<PlayerStat>()
        val awayPlayers = mutableListOf<PlayerStat>()

        for (i in 0 until response.length()) {
            val entry = response.optJSONObject(i) ?: continue
            val tid = entry.optJSONObject("team")?.optInt("id")?.toString().orEmpty()
            val isHome = tid == homeTeamId || (i == 0 && homePlayers.isEmpty())

            val startXI = entry.optJSONArray("startXI") ?: JSONArray()
            for (j in 0 until startXI.length()) {
                val p = startXI.optJSONObject(j)?.optJSONObject("player") ?: continue
                parseLineupPlayer(p, isHome, starter = true)?.let {
                    if (isHome) homePlayers.add(it) else awayPlayers.add(it)
                }
            }
            val subs = entry.optJSONArray("substitutes") ?: JSONArray()
            for (j in 0 until subs.length()) {
                val p = subs.optJSONObject(j)?.optJSONObject("player") ?: continue
                parseLineupPlayer(p, isHome, starter = false)?.let {
                    if (isHome) homePlayers.add(it) else awayPlayers.add(it)
                }
            }
        }
        return homePlayers to awayPlayers
    }

    private fun parseLineupPlayer(p: JSONObject, isHome: Boolean, starter: Boolean): PlayerStat? {
        val name = p.optString("name").takeIf { it.isNotBlank() } ?: return null
        val id = p.optInt("id").takeIf { it > 0 }?.toString() ?: name
        val number = if (!p.isNull("number")) p.optInt("number").toString() else ""
        val posAbbr = p.optString("pos").ifBlank { "P" }
        val posName = when (posAbbr.uppercase(Locale.US)) {
            "G" -> "Penjaga Gawang"
            "D" -> "Bek"
            "M" -> "Gelandang"
            "F" -> "Penyerang"
            else -> "Pemain"
        }
        return PlayerStat(
            id = id,
            name = name,
            jersey = number,
            position = posName,
            positionAbbr = posAbbr,
            isHome = isHome,
            starter = starter
        )
    }

    fun parseStandingsResponse(jsonStr: String): List<StandingRow> {
        val root = JSONObject(jsonStr)
        val response = root.optJSONArray("response") ?: return emptyList()
        val leagueObj = response.optJSONObject(0)?.optJSONObject("league") ?: return emptyList()
        val standingsGroups = leagueObj.optJSONArray("standings") ?: return emptyList()
        val group0 = standingsGroups.optJSONArray(0) ?: return emptyList()

        val rows = mutableListOf<StandingRow>()
        for (i in 0 until group0.length()) {
            val row = group0.optJSONObject(i) ?: continue
            val team = row.optJSONObject("team") ?: continue
            val all = row.optJSONObject("all") ?: JSONObject()
            val goals = all.optJSONObject("goals") ?: JSONObject()
            val name = team.optString("name").ifBlank { "Tim" }
            rows.add(
                StandingRow(
                    rank = row.optInt("rank", i + 1),
                    teamId = team.optInt("id").toString(),
                    teamName = name,
                    teamAbbr = name.take(3).uppercase(Locale.US),
                    teamLogoUrl = team.optString("logo").takeIf { it.isNotBlank() },
                    played = all.optInt("played"),
                    wins = all.optInt("win"),
                    draws = all.optInt("draw"),
                    losses = all.optInt("lose"),
                    goalsFor = goals.optInt("for"),
                    goalsAgainst = goals.optInt("against"),
                    goalDiff = row.optInt("goalsDiff"),
                    points = row.optInt("points")
                )
            )
        }
        return rows.sortedBy { it.rank }
    }

    fun parseLeaguesResponse(jsonStr: String): Pair<List<LeagueInfo>, Map<Int, Int>> {
        val root = JSONObject(jsonStr)
        val response = root.optJSONArray("response") ?: return emptyList<LeagueInfo>() to emptyMap()
        val list = mutableListOf<LeagueInfo>()
        val seasonsById = mutableMapOf<Int, Int>()

        for (i in 0 until response.length()) {
            val item = response.optJSONObject(i) ?: continue
            val leagueObj = item.optJSONObject("league") ?: continue
            val id = leagueObj.optInt("id").takeIf { it > 0 } ?: continue
            val name = leagueObj.optString("name").ifBlank { continue }
            val countryObj = item.optJSONObject("country")
            val countryName = countryObj?.optString("name").orEmpty().ifBlank { "Indonesia" }
            val seasons = item.optJSONArray("seasons")
            var latestSeason: Int? = null
            if (seasons != null) {
                for (s in 0 until seasons.length()) {
                    val se = seasons.optJSONObject(s) ?: continue
                    val year = se.optInt("year")
                    val current = se.optBoolean("current", false)
                    if (current && year > 0) {
                        latestSeason = year
                        break
                    }
                    if (year > (latestSeason ?: 0)) latestSeason = year
                }
            }
            if (latestSeason != null && latestSeason > 0) {
                seasonsById[id] = latestSeason
            }
            val isIdn = isIndonesiaLeague(countryName, name)
            val slug = "$SLUG_PREFIX$id"
            list.add(
                LeagueInfo(
                    slug = slug,
                    name = name,
                    country = countryName,
                    countryCode = deriveCountryCode(countryName),
                    region = if (isIdn) LeagueRegion.INDONESIA else classifyRegion(countryName, name),
                    isPopular = isPopularLeague(id, countryName, name),
                    physicalityFactor = if (isIdn) 1.20 else 1.0,
                    avgGoalsPerGame = if (isIdn) 2.58 else 2.68,
                    avgCornersPerGame = if (isIdn) 9.4 else 9.8,
                    avgYellowPerGame = if (isIdn) 4.9 else 4.1
                )
            )
        }
        return list.sortedBy { it.name } to seasonsById
    }

    fun buildLeagueInfoFromMeta(slug: String, fallbackName: String = "", country: String = ""): LeagueInfo {
        val leagueId = extractLeagueId(slug) ?: 0
        val cleanCountry = country.ifBlank { "Internasional" }
        val cleanName = fallbackName.ifBlank { "Liga #$leagueId" }
        val isIdn = isIndonesiaLeague(cleanCountry, cleanName)
        return LeagueInfo(
            slug = slug,
            name = cleanName,
            country = cleanCountry,
            countryCode = deriveCountryCode(cleanCountry),
            region = if (isIdn) LeagueRegion.INDONESIA else classifyRegion(cleanCountry, cleanName),
            isPopular = isPopularLeague(leagueId, cleanCountry, cleanName),
            physicalityFactor = if (isIdn) 1.20 else 1.0,
            avgGoalsPerGame = if (isIdn) 2.58 else 2.68,
            avgCornersPerGame = if (isIdn) 9.4 else 9.8,
            avgYellowPerGame = if (isIdn) 4.9 else 4.1
        )
    }

    private fun parseTeamObj(obj: JSONObject, score: Int?): TeamInfo {
        val id = obj.optInt("id").toString()
        val name = obj.optString("name").ifBlank { "Tim" }
        val abbr = name.filter { it.isLetterOrDigit() }.take(3).uppercase(Locale.US).ifBlank { "TIM" }
        val logo = obj.optString("logo").takeIf { it.isNotBlank() }
        return TeamInfo(
            id = id,
            name = name,
            shortName = name,
            abbreviation = abbr,
            logoUrl = logo,
            score = score
        )
    }

    private fun mapStatusState(shortStatus: String): MatchState = when (shortStatus) {
        "1H", "HT", "2H", "ET", "BT", "P", "SUSP", "INT", "LIVE" -> MatchState.LIVE
        "FT", "AET", "PEN", "CANC", "ABD", "AWD", "WO" -> MatchState.POST
        else -> MatchState.PRE
    }

    private fun deriveCountryCode(country: String): String {
        return when (country.trim()) {
            "England" -> "ENG"
            "Spain" -> "ESP"
            "Italy" -> "ITA"
            "Germany" -> "GER"
            "France" -> "FRA"
            "Netherlands" -> "NED"
            "Portugal" -> "POR"
            "Indonesia" -> "IDN"
            "Saudi-Arabia" -> "KSA"
            "Japan" -> "JPN"
            "South-Korea" -> "KOR"
            "Brazil" -> "BRA"
            "Argentina" -> "ARG"
            "Mexico" -> "MEX"
            "USA" -> "USA"
            "Turkey" -> "TUR"
            "Belgium" -> "BEL"
            "Scotland" -> "SCO"
            "World" -> "INT"
            else -> country.filter { it.isLetter() }.take(3).uppercase(Locale.US).ifBlank { "INT" }
        }
    }

    private fun formatIsoOffsetDate(iso: String): Pair<String, String> {
        if (iso.isBlank()) return "TBD" to ""
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm'Z'"
        )
        for (p in patterns) {
            try {
                val inFmt = SimpleDateFormat(p, Locale.US).apply {
                    if (p.endsWith("'Z'")) timeZone = TimeZone.getTimeZone("UTC")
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
        return EspnParser.formatIsoDate(iso)
    }
}
