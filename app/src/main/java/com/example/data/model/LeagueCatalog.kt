package com.example.data.model

enum class LeagueRegion(val labelId: String) {
    ALL("Semua"),
    POPULAR("Populer"),
    EUROPE("Eropa"),
    ASIA_ID("Asia & ID"),
    AMERICAS("Amerika"),
    WORLD("Dunia")
}

data class LeagueInfo(
    val slug: String,
    val name: String,
    val country: String,
    val countryCode: String,
    val region: LeagueRegion,
    val isPopular: Boolean = false,
    val physicalityFactor: Double = 1.0,
    val avgGoalsPerGame: Double = 2.68,
    val avgCornersPerGame: Double = 9.8,
    val avgYellowPerGame: Double = 4.1
)

object LeagueCatalog {
    val allLeagues: List<LeagueInfo> = listOf(
        // Top Popular & Major European Leagues
        LeagueInfo("eng.1", "Premier League", "Inggris", "ENG", LeagueRegion.EUROPE, isPopular = true, physicalityFactor = 1.08, avgGoalsPerGame = 2.95, avgCornersPerGame = 10.6, avgYellowPerGame = 4.2),
        LeagueInfo("esp.1", "La Liga", "Spanyol", "ESP", LeagueRegion.EUROPE, isPopular = true, physicalityFactor = 1.12, avgGoalsPerGame = 2.62, avgCornersPerGame = 9.4, avgYellowPerGame = 4.9),
        LeagueInfo("ita.1", "Serie A", "Italia", "ITA", LeagueRegion.EUROPE, isPopular = true, physicalityFactor = 1.10, avgGoalsPerGame = 2.60, avgCornersPerGame = 9.7, avgYellowPerGame = 4.5),
        LeagueInfo("ger.1", "Bundesliga", "Jerman", "GER", LeagueRegion.EUROPE, isPopular = true, physicalityFactor = 1.04, avgGoalsPerGame = 3.12, avgCornersPerGame = 10.1, avgYellowPerGame = 3.9),
        LeagueInfo("fra.1", "Ligue 1", "Prancis", "FRA", LeagueRegion.EUROPE, isPopular = true, physicalityFactor = 1.07, avgGoalsPerGame = 2.75, avgCornersPerGame = 9.6, avgYellowPerGame = 4.0),
        LeagueInfo("uefa.champions", "UEFA Champions League", "Eropa", "UCL", LeagueRegion.EUROPE, isPopular = true, physicalityFactor = 1.06, avgGoalsPerGame = 2.98, avgCornersPerGame = 10.2, avgYellowPerGame = 4.1),
        LeagueInfo("uefa.europa", "UEFA Europa League", "Eropa", "UEL", LeagueRegion.EUROPE, isPopular = true, physicalityFactor = 1.08, avgGoalsPerGame = 2.86, avgCornersPerGame = 9.9, avgYellowPerGame = 4.4),
        LeagueInfo("uefa.europa.conf", "UEFA Conference League", "Eropa", "UECL", LeagueRegion.EUROPE, physicalityFactor = 1.05, avgGoalsPerGame = 2.82, avgCornersPerGame = 9.7, avgYellowPerGame = 4.2),
        LeagueInfo("idn.1", "Liga 1 Indonesia", "Indonesia", "IDN", LeagueRegion.ASIA_ID, isPopular = true, physicalityFactor = 1.18, avgGoalsPerGame = 2.65, avgCornersPerGame = 9.5, avgYellowPerGame = 4.8),
        LeagueInfo("sau.1", "Saudi Pro League", "Arab Saudi", "KSA", LeagueRegion.ASIA_ID, isPopular = true, physicalityFactor = 1.05, avgGoalsPerGame = 2.92, avgCornersPerGame = 9.8, avgYellowPerGame = 4.3),

        // More European Leagues & Cups
        LeagueInfo("eng.2", "EFL Championship", "Inggris", "ENG", LeagueRegion.EUROPE, physicalityFactor = 1.12, avgGoalsPerGame = 2.64, avgCornersPerGame = 10.5, avgYellowPerGame = 4.3),
        LeagueInfo("eng.fa", "FA Cup", "Inggris", "ENG", LeagueRegion.EUROPE, physicalityFactor = 1.14, avgGoalsPerGame = 2.85, avgCornersPerGame = 10.3, avgYellowPerGame = 4.0),
        LeagueInfo("eng.league_cup", "Carabao Cup", "Inggris", "ENG", LeagueRegion.EUROPE, physicalityFactor = 1.08, avgGoalsPerGame = 2.90, avgCornersPerGame = 10.1, avgYellowPerGame = 3.9),
        LeagueInfo("esp.2", "La Liga 2", "Spanyol", "ESP", LeagueRegion.EUROPE, physicalityFactor = 1.14, avgGoalsPerGame = 2.24, avgCornersPerGame = 9.1, avgYellowPerGame = 5.1),
        LeagueInfo("esp.copa_del_rey", "Copa del Rey", "Spanyol", "ESP", LeagueRegion.EUROPE, physicalityFactor = 1.15, avgGoalsPerGame = 2.72, avgCornersPerGame = 9.4, avgYellowPerGame = 4.7),
        LeagueInfo("ita.2", "Serie B", "Italia", "ITA", LeagueRegion.EUROPE, physicalityFactor = 1.13, avgGoalsPerGame = 2.38, avgCornersPerGame = 9.3, avgYellowPerGame = 4.8),
        LeagueInfo("ita.coppa_italia", "Coppa Italia", "Italia", "ITA", LeagueRegion.EUROPE, physicalityFactor = 1.10, avgGoalsPerGame = 2.68, avgCornersPerGame = 9.5, avgYellowPerGame = 4.3),
        LeagueInfo("ger.2", "2. Bundesliga", "Jerman", "GER", LeagueRegion.EUROPE, physicalityFactor = 1.06, avgGoalsPerGame = 2.96, avgCornersPerGame = 10.0, avgYellowPerGame = 4.2),
        LeagueInfo("ger.dfb_pokal", "DFB-Pokal", "Jerman", "GER", LeagueRegion.EUROPE, physicalityFactor = 1.08, avgGoalsPerGame = 3.20, avgCornersPerGame = 10.2, avgYellowPerGame = 4.0),
        LeagueInfo("fra.coupe_de_france", "Coupe de France", "Prancis", "FRA", LeagueRegion.EUROPE, physicalityFactor = 1.08, avgGoalsPerGame = 2.80, avgCornersPerGame = 9.5, avgYellowPerGame = 3.9),
        LeagueInfo("ned.1", "Eredivisie", "Belanda", "NED", LeagueRegion.EUROPE, isPopular = true, physicalityFactor = 0.96, avgGoalsPerGame = 3.20, avgCornersPerGame = 10.4, avgYellowPerGame = 3.5),
        LeagueInfo("por.1", "Primeira Liga", "Portugal", "POR", LeagueRegion.EUROPE, isPopular = true, physicalityFactor = 1.16, avgGoalsPerGame = 2.66, avgCornersPerGame = 9.8, avgYellowPerGame = 5.2),
        LeagueInfo("sco.1", "Scottish Premiership", "Skotlandia", "SCO", LeagueRegion.EUROPE, physicalityFactor = 1.17, avgGoalsPerGame = 2.74, avgCornersPerGame = 10.4, avgYellowPerGame = 4.3),
        LeagueInfo("tur.1", "Süper Lig", "Turki", "TUR", LeagueRegion.EUROPE, physicalityFactor = 1.20, avgGoalsPerGame = 2.82, avgCornersPerGame = 9.7, avgYellowPerGame = 5.1),
        LeagueInfo("bel.1", "Belgian Pro League", "Belgia", "BEL", LeagueRegion.EUROPE, physicalityFactor = 1.05, avgGoalsPerGame = 2.86, avgCornersPerGame = 9.9, avgYellowPerGame = 4.1),
        LeagueInfo("aut.1", "Austrian Bundesliga", "Austria", "AUT", LeagueRegion.EUROPE, physicalityFactor = 1.04, avgGoalsPerGame = 2.88, avgCornersPerGame = 9.8, avgYellowPerGame = 4.0),
        LeagueInfo("sui.1", "Swiss Super League", "Swiss", "SUI", LeagueRegion.EUROPE, physicalityFactor = 1.05, avgGoalsPerGame = 2.94, avgCornersPerGame = 9.7, avgYellowPerGame = 4.2),
        LeagueInfo("gre.1", "Super League Greece", "Yunani", "GRE", LeagueRegion.EUROPE, physicalityFactor = 1.18, avgGoalsPerGame = 2.48, avgCornersPerGame = 9.2, avgYellowPerGame = 5.0),
        LeagueInfo("den.1", "Danish Superliga", "Denmark", "DEN", LeagueRegion.EUROPE, physicalityFactor = 1.00, avgGoalsPerGame = 2.78, avgCornersPerGame = 9.8, avgYellowPerGame = 3.7),
        LeagueInfo("nor.1", "Eliteserien", "Norwegia", "NOR", LeagueRegion.EUROPE, physicalityFactor = 0.99, avgGoalsPerGame = 2.96, avgCornersPerGame = 10.2, avgYellowPerGame = 3.6),
        LeagueInfo("swe.1", "Allsvenskan", "Swedia", "SWE", LeagueRegion.EUROPE, physicalityFactor = 1.00, avgGoalsPerGame = 2.76, avgCornersPerGame = 10.0, avgYellowPerGame = 3.8),
        LeagueInfo("uefa.nations", "UEFA Nations League", "Eropa", "UNL", LeagueRegion.WORLD, physicalityFactor = 1.06, avgGoalsPerGame = 2.58, avgCornersPerGame = 9.6, avgYellowPerGame = 4.1),

        // Asia & Indonesia
        LeagueInfo("jpn.1", "J1 League", "Jepang", "JPN", LeagueRegion.ASIA_ID, physicalityFactor = 0.93, avgGoalsPerGame = 2.58, avgCornersPerGame = 9.6, avgYellowPerGame = 3.1),
        LeagueInfo("kor.1", "K League 1", "Korea Selatan", "KOR", LeagueRegion.ASIA_ID, physicalityFactor = 0.98, avgGoalsPerGame = 2.54, avgCornersPerGame = 9.3, avgYellowPerGame = 3.5),
        LeagueInfo("tha.1", "Thai League 1", "Thailand", "THA", LeagueRegion.ASIA_ID, physicalityFactor = 1.06, avgGoalsPerGame = 2.78, avgCornersPerGame = 9.4, avgYellowPerGame = 4.1),
        LeagueInfo("mys.1", "Malaysia Super League", "Malaysia", "MAS", LeagueRegion.ASIA_ID, physicalityFactor = 1.08, avgGoalsPerGame = 2.90, avgCornersPerGame = 9.5, avgYellowPerGame = 4.0),
        LeagueInfo("chn.1", "Chinese Super League", "Tiongkok", "CHN", LeagueRegion.ASIA_ID, physicalityFactor = 1.07, avgGoalsPerGame = 2.86, avgCornersPerGame = 9.6, avgYellowPerGame = 4.2),
        LeagueInfo("ind.1", "Indian Super League", "India", "IND", LeagueRegion.ASIA_ID, physicalityFactor = 1.05, avgGoalsPerGame = 2.76, avgCornersPerGame = 9.4, avgYellowPerGame = 4.1),
        LeagueInfo("afc.champions", "AFC Champions League", "Asia", "AFC", LeagueRegion.ASIA_ID, isPopular = true, physicalityFactor = 1.06, avgGoalsPerGame = 2.82, avgCornersPerGame = 9.6, avgYellowPerGame = 4.0),
        LeagueInfo("aff.championship", "ASEAN Championship", "Asia Tenggara", "AFF", LeagueRegion.ASIA_ID, physicalityFactor = 1.15, avgGoalsPerGame = 2.72, avgCornersPerGame = 9.5, avgYellowPerGame = 4.4),

        // Americas
        LeagueInfo("usa.1", "MLS", "Amerika Serikat", "USA", LeagueRegion.AMERICAS, isPopular = true, physicalityFactor = 1.03, avgGoalsPerGame = 2.92, avgCornersPerGame = 10.1, avgYellowPerGame = 4.1),
        LeagueInfo("mex.1", "Liga MX", "Meksiko", "MEX", LeagueRegion.AMERICAS, physicalityFactor = 1.16, avgGoalsPerGame = 2.68, avgCornersPerGame = 9.6, avgYellowPerGame = 4.9),
        LeagueInfo("bra.1", "Brasileirão Série A", "Brasil", "BRA", LeagueRegion.AMERICAS, isPopular = true, physicalityFactor = 1.22, avgGoalsPerGame = 2.48, avgCornersPerGame = 10.2, avgYellowPerGame = 5.4),
        LeagueInfo("arg.1", "Liga Profesional", "Argentina", "ARG", LeagueRegion.AMERICAS, physicalityFactor = 1.24, avgGoalsPerGame = 2.26, avgCornersPerGame = 9.4, avgYellowPerGame = 5.5),
        LeagueInfo("col.1", "Categoría Primera A", "Kolombia", "COL", LeagueRegion.AMERICAS, physicalityFactor = 1.20, avgGoalsPerGame = 2.34, avgCornersPerGame = 9.3, avgYellowPerGame = 5.3),
        LeagueInfo("chi.1", "Primera División", "Chili", "CHI", LeagueRegion.AMERICAS, physicalityFactor = 1.19, avgGoalsPerGame = 2.60, avgCornersPerGame = 9.5, avgYellowPerGame = 5.1),
        LeagueInfo("conmebol.libertadores", "Copa Libertadores", "Amerika Selatan", "LIB", LeagueRegion.AMERICAS, isPopular = true, physicalityFactor = 1.25, avgGoalsPerGame = 2.46, avgCornersPerGame = 9.6, avgYellowPerGame = 5.5),
        LeagueInfo("conmebol.sudamericana", "Copa Sudamericana", "Amerika Selatan", "SUD", LeagueRegion.AMERICAS, physicalityFactor = 1.22, avgGoalsPerGame = 2.42, avgCornersPerGame = 9.5, avgYellowPerGame = 5.2),

        // Oceania, Africa & World
        LeagueInfo("aus.1", "A-League Men", "Australia", "AUS", LeagueRegion.WORLD, physicalityFactor = 1.02, avgGoalsPerGame = 3.04, avgCornersPerGame = 10.3, avgYellowPerGame = 3.8),
        LeagueInfo("rsa.1", "South African Premiership", "Afrika Selatan", "RSA", LeagueRegion.WORLD, physicalityFactor = 1.12, avgGoalsPerGame = 2.18, avgCornersPerGame = 9.1, avgYellowPerGame = 4.3),
        LeagueInfo("egy.1", "Egyptian Premier League", "Mesir", "EGY", LeagueRegion.WORLD, physicalityFactor = 1.14, avgGoalsPerGame = 2.30, avgCornersPerGame = 9.2, avgYellowPerGame = 4.6),
        LeagueInfo("fifa.world", "FIFA World Cup", "Internasional", "FIFA", LeagueRegion.WORLD, isPopular = true, physicalityFactor = 1.08, avgGoalsPerGame = 2.64, avgCornersPerGame = 9.8, avgYellowPerGame = 4.0),
        LeagueInfo("fifa.worldq.afc", "Kualifikasi Piala Dunia AFC", "Asia", "AFC", LeagueRegion.WORLD, physicalityFactor = 1.08, avgGoalsPerGame = 2.68, avgCornersPerGame = 9.4, avgYellowPerGame = 4.1),
        LeagueInfo("fifa.friendly", "Laga Persahabatan", "Internasional", "INT", LeagueRegion.WORLD, physicalityFactor = 0.88, avgGoalsPerGame = 2.80, avgCornersPerGame = 9.3, avgYellowPerGame = 2.8),
    )

    val bySlug: Map<String, LeagueInfo> = allLeagues.associateBy { it.slug }

    val featuredHomeSlugs: List<String> = listOf(
        "eng.1",
        "esp.1",
        "ita.1",
        "ger.1",
        "fra.1",
        "uefa.champions",
        "uefa.europa",
        "idn.1",
        "sau.1",
        "ned.1",
        "por.1",
        "usa.1",
        "bra.1",
        "afc.champions",
        "conmebol.libertadores"
    )

    fun leaguesForRegion(region: LeagueRegion): List<LeagueInfo> = when (region) {
        LeagueRegion.ALL -> allLeagues
        LeagueRegion.POPULAR -> allLeagues.filter { it.isPopular }
        else -> allLeagues.filter { it.region == region }
    }

    fun getLeague(slug: String): LeagueInfo = bySlug[slug] ?: LeagueInfo(
        slug = slug,
        name = slug.uppercase(),
        country = "Internasional",
        countryCode = "INT",
        region = LeagueRegion.WORLD
    )
}
