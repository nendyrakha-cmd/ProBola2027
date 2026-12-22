package com.example.data.model

enum class LeagueRegion(val labelId: String) {
    ALL("Semua"),
    POPULAR("Populer"),
    INDONESIA("Indonesia"),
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
        // === TOP POPULAR & MAJOR EUROPEAN LEAGUES ===
        LeagueInfo("eng.1", "Premier League", "Inggris", "ENG", LeagueRegion.EUROPE, isPopular = true, physicalityFactor = 1.08, avgGoalsPerGame = 2.95, avgCornersPerGame = 10.6, avgYellowPerGame = 4.2),
        LeagueInfo("esp.1", "La Liga", "Spanyol", "ESP", LeagueRegion.EUROPE, isPopular = true, physicalityFactor = 1.12, avgGoalsPerGame = 2.62, avgCornersPerGame = 9.4, avgYellowPerGame = 4.9),
        LeagueInfo("ita.1", "Serie A", "Italia", "ITA", LeagueRegion.EUROPE, isPopular = true, physicalityFactor = 1.10, avgGoalsPerGame = 2.60, avgCornersPerGame = 9.7, avgYellowPerGame = 4.5),
        LeagueInfo("ger.1", "Bundesliga", "Jerman", "GER", LeagueRegion.EUROPE, isPopular = true, physicalityFactor = 1.04, avgGoalsPerGame = 3.12, avgCornersPerGame = 10.1, avgYellowPerGame = 3.9),
        LeagueInfo("fra.1", "Ligue 1", "Prancis", "FRA", LeagueRegion.EUROPE, isPopular = true, physicalityFactor = 1.07, avgGoalsPerGame = 2.75, avgCornersPerGame = 9.6, avgYellowPerGame = 4.0),
        LeagueInfo("uefa.champions", "UEFA Champions League", "Eropa", "UCL", LeagueRegion.EUROPE, isPopular = true, physicalityFactor = 1.06, avgGoalsPerGame = 2.98, avgCornersPerGame = 10.2, avgYellowPerGame = 4.1),
        LeagueInfo("uefa.europa", "UEFA Europa League", "Eropa", "UEL", LeagueRegion.EUROPE, isPopular = true, physicalityFactor = 1.08, avgGoalsPerGame = 2.86, avgCornersPerGame = 9.9, avgYellowPerGame = 4.4),
        LeagueInfo("uefa.europa.conf", "UEFA Conference League", "Eropa", "UECL", LeagueRegion.EUROPE, isPopular = true, physicalityFactor = 1.05, avgGoalsPerGame = 2.82, avgCornersPerGame = 9.7, avgYellowPerGame = 4.2),
        LeagueInfo("uefa.wchampions", "UEFA Women's Champions League", "Eropa", "UWCL", LeagueRegion.EUROPE, physicalityFactor = 0.92, avgGoalsPerGame = 3.05, avgCornersPerGame = 9.4, avgYellowPerGame = 2.8),
        LeagueInfo("idn.1", "Liga 1 Indonesia", "Indonesia", "IDN", LeagueRegion.INDONESIA, isPopular = true, physicalityFactor = 1.18, avgGoalsPerGame = 2.65, avgCornersPerGame = 9.5, avgYellowPerGame = 4.8),
        LeagueInfo("idn.2", "Liga 2 Indonesia", "Indonesia", "IDN", LeagueRegion.INDONESIA, isPopular = true, physicalityFactor = 1.22, avgGoalsPerGame = 2.42, avgCornersPerGame = 9.2, avgYellowPerGame = 5.1),
        LeagueInfo("sau.1", "Saudi Pro League", "Arab Saudi", "KSA", LeagueRegion.ASIA_ID, isPopular = true, physicalityFactor = 1.05, avgGoalsPerGame = 2.92, avgCornersPerGame = 9.8, avgYellowPerGame = 4.3),

        // === MORE EUROPEAN LEAGUES & CUPS ===
        LeagueInfo("eng.2", "EFL Championship", "Inggris", "ENG", LeagueRegion.EUROPE, isPopular = true, physicalityFactor = 1.12, avgGoalsPerGame = 2.64, avgCornersPerGame = 10.5, avgYellowPerGame = 4.3),
        LeagueInfo("eng.3", "EFL League One", "Inggris", "ENG", LeagueRegion.EUROPE, physicalityFactor = 1.14, avgGoalsPerGame = 2.68, avgCornersPerGame = 10.3, avgYellowPerGame = 4.1),
        LeagueInfo("eng.4", "EFL League Two", "Inggris", "ENG", LeagueRegion.EUROPE, physicalityFactor = 1.15, avgGoalsPerGame = 2.62, avgCornersPerGame = 10.2, avgYellowPerGame = 4.2),
        LeagueInfo("eng.w.1", "Women's Super League", "Inggris", "ENG", LeagueRegion.EUROPE, physicalityFactor = 0.90, avgGoalsPerGame = 2.98, avgCornersPerGame = 9.6, avgYellowPerGame = 2.5),
        LeagueInfo("eng.fa", "FA Cup", "Inggris", "ENG", LeagueRegion.EUROPE, physicalityFactor = 1.14, avgGoalsPerGame = 2.85, avgCornersPerGame = 10.3, avgYellowPerGame = 4.0),
        LeagueInfo("eng.league_cup", "Carabao Cup", "Inggris", "ENG", LeagueRegion.EUROPE, physicalityFactor = 1.08, avgGoalsPerGame = 2.90, avgCornersPerGame = 10.1, avgYellowPerGame = 3.9),
        LeagueInfo("esp.2", "La Liga 2", "Spanyol", "ESP", LeagueRegion.EUROPE, physicalityFactor = 1.14, avgGoalsPerGame = 2.24, avgCornersPerGame = 9.1, avgYellowPerGame = 5.1),
        LeagueInfo("esp.copa_del_rey", "Copa del Rey", "Spanyol", "ESP", LeagueRegion.EUROPE, physicalityFactor = 1.15, avgGoalsPerGame = 2.72, avgCornersPerGame = 9.4, avgYellowPerGame = 4.7),
        LeagueInfo("ita.2", "Serie B", "Italia", "ITA", LeagueRegion.EUROPE, physicalityFactor = 1.13, avgGoalsPerGame = 2.38, avgCornersPerGame = 9.3, avgYellowPerGame = 4.8),
        LeagueInfo("ita.coppa_italia", "Coppa Italia", "Italia", "ITA", LeagueRegion.EUROPE, physicalityFactor = 1.10, avgGoalsPerGame = 2.68, avgCornersPerGame = 9.5, avgYellowPerGame = 4.3),
        LeagueInfo("ger.2", "2. Bundesliga", "Jerman", "GER", LeagueRegion.EUROPE, physicalityFactor = 1.06, avgGoalsPerGame = 2.96, avgCornersPerGame = 10.0, avgYellowPerGame = 4.2),
        LeagueInfo("ger.3", "3. Liga", "Jerman", "GER", LeagueRegion.EUROPE, physicalityFactor = 1.07, avgGoalsPerGame = 2.88, avgCornersPerGame = 9.9, avgYellowPerGame = 4.3),
        LeagueInfo("ger.dfb_pokal", "DFB-Pokal", "Jerman", "GER", LeagueRegion.EUROPE, physicalityFactor = 1.08, avgGoalsPerGame = 3.20, avgCornersPerGame = 10.2, avgYellowPerGame = 4.0),
        LeagueInfo("fra.2", "Ligue 2", "Prancis", "FRA", LeagueRegion.EUROPE, physicalityFactor = 1.10, avgGoalsPerGame = 2.38, avgCornersPerGame = 9.1, avgYellowPerGame = 4.2),
        LeagueInfo("fra.coupe_de_france", "Coupe de France", "Prancis", "FRA", LeagueRegion.EUROPE, physicalityFactor = 1.08, avgGoalsPerGame = 2.80, avgCornersPerGame = 9.5, avgYellowPerGame = 3.9),
        LeagueInfo("ned.1", "Eredivisie", "Belanda", "NED", LeagueRegion.EUROPE, isPopular = true, physicalityFactor = 0.96, avgGoalsPerGame = 3.20, avgCornersPerGame = 10.4, avgYellowPerGame = 3.5),
        LeagueInfo("ned.2", "Eerste Divisie", "Belanda", "NED", LeagueRegion.EUROPE, physicalityFactor = 0.95, avgGoalsPerGame = 3.16, avgCornersPerGame = 10.1, avgYellowPerGame = 3.4),
        LeagueInfo("por.1", "Primeira Liga", "Portugal", "POR", LeagueRegion.EUROPE, isPopular = true, physicalityFactor = 1.16, avgGoalsPerGame = 2.66, avgCornersPerGame = 9.8, avgYellowPerGame = 5.2),
        LeagueInfo("sco.1", "Scottish Premiership", "Skotlandia", "SCO", LeagueRegion.EUROPE, physicalityFactor = 1.17, avgGoalsPerGame = 2.74, avgCornersPerGame = 10.4, avgYellowPerGame = 4.3),
        LeagueInfo("tur.1", "Süper Lig", "Turki", "TUR", LeagueRegion.EUROPE, isPopular = true, physicalityFactor = 1.20, avgGoalsPerGame = 2.82, avgCornersPerGame = 9.7, avgYellowPerGame = 5.1),
        LeagueInfo("bel.1", "Belgian Pro League", "Belgia", "BEL", LeagueRegion.EUROPE, physicalityFactor = 1.05, avgGoalsPerGame = 2.86, avgCornersPerGame = 9.9, avgYellowPerGame = 4.1),
        LeagueInfo("aut.1", "Austrian Bundesliga", "Austria", "AUT", LeagueRegion.EUROPE, physicalityFactor = 1.04, avgGoalsPerGame = 2.88, avgCornersPerGame = 9.8, avgYellowPerGame = 4.0),
        LeagueInfo("sui.1", "Swiss Super League", "Swiss", "SUI", LeagueRegion.EUROPE, physicalityFactor = 1.05, avgGoalsPerGame = 2.94, avgCornersPerGame = 9.7, avgYellowPerGame = 4.2),
        LeagueInfo("gre.1", "Super League Greece", "Yunani", "GRE", LeagueRegion.EUROPE, physicalityFactor = 1.18, avgGoalsPerGame = 2.48, avgCornersPerGame = 9.2, avgYellowPerGame = 5.0),
        LeagueInfo("den.1", "Danish Superliga", "Denmark", "DEN", LeagueRegion.EUROPE, physicalityFactor = 1.00, avgGoalsPerGame = 2.78, avgCornersPerGame = 9.8, avgYellowPerGame = 3.7),
        LeagueInfo("nor.1", "Eliteserien", "Norwegia", "NOR", LeagueRegion.EUROPE, physicalityFactor = 0.99, avgGoalsPerGame = 2.96, avgCornersPerGame = 10.2, avgYellowPerGame = 3.6),
        LeagueInfo("swe.1", "Allsvenskan", "Swedia", "SWE", LeagueRegion.EUROPE, physicalityFactor = 1.00, avgGoalsPerGame = 2.76, avgCornersPerGame = 10.0, avgYellowPerGame = 3.8),
        LeagueInfo("pol.1", "Ekstraklasa", "Polandia", "POL", LeagueRegion.EUROPE, physicalityFactor = 1.13, avgGoalsPerGame = 2.66, avgCornersPerGame = 9.6, avgYellowPerGame = 4.6),
        LeagueInfo("cze.1", "Czech First League", "Ceko", "CZE", LeagueRegion.EUROPE, physicalityFactor = 1.11, avgGoalsPerGame = 2.74, avgCornersPerGame = 9.8, avgYellowPerGame = 4.4),
        LeagueInfo("rou.1", "Liga I", "Rumania", "ROU", LeagueRegion.EUROPE, physicalityFactor = 1.15, avgGoalsPerGame = 2.42, avgCornersPerGame = 9.2, avgYellowPerGame = 4.8),
        LeagueInfo("cro.1", "HNL", "Kroasia", "CRO", LeagueRegion.EUROPE, physicalityFactor = 1.12, avgGoalsPerGame = 2.54, avgCornersPerGame = 9.3, avgYellowPerGame = 4.5),
        LeagueInfo("srb.1", "Serbian SuperLiga", "Serbia", "SRB", LeagueRegion.EUROPE, physicalityFactor = 1.16, avgGoalsPerGame = 2.62, avgCornersPerGame = 9.4, avgYellowPerGame = 4.9),
        LeagueInfo("rus.1", "Russian Premier League", "Rusia", "RUS", LeagueRegion.EUROPE, physicalityFactor = 1.12, avgGoalsPerGame = 2.64, avgCornersPerGame = 9.7, avgYellowPerGame = 4.5),
        LeagueInfo("ukr.1", "Ukrainian Premier League", "Ukraina", "UKR", LeagueRegion.EUROPE, physicalityFactor = 1.14, avgGoalsPerGame = 2.52, avgCornersPerGame = 9.4, avgYellowPerGame = 4.6),
        LeagueInfo("hun.1", "NB I", "Hungaria", "HUN", LeagueRegion.EUROPE, physicalityFactor = 1.09, avgGoalsPerGame = 2.78, avgCornersPerGame = 9.5, avgYellowPerGame = 4.4),
        LeagueInfo("uefa.nations", "UEFA Nations League", "Eropa", "UNL", LeagueRegion.WORLD, physicalityFactor = 1.06, avgGoalsPerGame = 2.58, avgCornersPerGame = 9.6, avgYellowPerGame = 4.1),

        // === ASIA & INDONESIA ===
        LeagueInfo("jpn.1", "J1 League", "Jepang", "JPN", LeagueRegion.ASIA_ID, isPopular = true, physicalityFactor = 0.93, avgGoalsPerGame = 2.58, avgCornersPerGame = 9.6, avgYellowPerGame = 3.1),
        LeagueInfo("jpn.2", "J2 League", "Jepang", "JPN", LeagueRegion.ASIA_ID, physicalityFactor = 0.92, avgGoalsPerGame = 2.48, avgCornersPerGame = 9.4, avgYellowPerGame = 3.0),
        LeagueInfo("kor.1", "K League 1", "Korea Selatan", "KOR", LeagueRegion.ASIA_ID, isPopular = true, physicalityFactor = 0.98, avgGoalsPerGame = 2.54, avgCornersPerGame = 9.3, avgYellowPerGame = 3.5),
        LeagueInfo("kor.2", "K League 2", "Korea Selatan", "KOR", LeagueRegion.ASIA_ID, physicalityFactor = 0.99, avgGoalsPerGame = 2.50, avgCornersPerGame = 9.1, avgYellowPerGame = 3.6),
        LeagueInfo("qat.1", "Qatar Stars League", "Qatar", "QAT", LeagueRegion.ASIA_ID, physicalityFactor = 1.02, avgGoalsPerGame = 3.04, avgCornersPerGame = 9.7, avgYellowPerGame = 4.0),
        LeagueInfo("uae.1", "UAE Pro League", "UEA", "UAE", LeagueRegion.ASIA_ID, physicalityFactor = 1.03, avgGoalsPerGame = 2.96, avgCornersPerGame = 9.6, avgYellowPerGame = 4.1),
        LeagueInfo("irn.1", "Persian Gulf Pro League", "Iran", "IRN", LeagueRegion.ASIA_ID, physicalityFactor = 1.15, avgGoalsPerGame = 2.18, avgCornersPerGame = 8.9, avgYellowPerGame = 4.7),
        LeagueInfo("tha.1", "Thai League 1", "Thailand", "THA", LeagueRegion.ASIA_ID, physicalityFactor = 1.06, avgGoalsPerGame = 2.78, avgCornersPerGame = 9.4, avgYellowPerGame = 4.1),
        LeagueInfo("mys.1", "Malaysia Super League", "Malaysia", "MAS", LeagueRegion.ASIA_ID, physicalityFactor = 1.08, avgGoalsPerGame = 2.90, avgCornersPerGame = 9.5, avgYellowPerGame = 4.0),
        LeagueInfo("sgp.1", "Singapore Premier League", "Singapura", "SGP", LeagueRegion.ASIA_ID, physicalityFactor = 1.01, avgGoalsPerGame = 3.12, avgCornersPerGame = 9.6, avgYellowPerGame = 3.8),
        LeagueInfo("vie.1", "V.League 1", "Vietnam", "VIE", LeagueRegion.ASIA_ID, physicalityFactor = 1.14, avgGoalsPerGame = 2.58, avgCornersPerGame = 9.2, avgYellowPerGame = 4.6),
        LeagueInfo("chn.1", "Chinese Super League", "Tiongkok", "CHN", LeagueRegion.ASIA_ID, physicalityFactor = 1.07, avgGoalsPerGame = 2.86, avgCornersPerGame = 9.6, avgYellowPerGame = 4.2),
        LeagueInfo("ind.1", "Indian Super League", "India", "IND", LeagueRegion.ASIA_ID, physicalityFactor = 1.05, avgGoalsPerGame = 2.76, avgCornersPerGame = 9.4, avgYellowPerGame = 4.1),
        LeagueInfo("afc.champions", "AFC Champions League Elite", "Asia", "AFC", LeagueRegion.ASIA_ID, isPopular = true, physicalityFactor = 1.06, avgGoalsPerGame = 2.82, avgCornersPerGame = 9.6, avgYellowPerGame = 4.0),
        LeagueInfo("afc.cup", "AFC Champions League Two", "Asia", "AFC", LeagueRegion.ASIA_ID, physicalityFactor = 1.08, avgGoalsPerGame = 2.74, avgCornersPerGame = 9.3, avgYellowPerGame = 4.2),
        LeagueInfo("aff.championship", "ASEAN Championship", "Asia Tenggara", "AFF", LeagueRegion.ASIA_ID, physicalityFactor = 1.15, avgGoalsPerGame = 2.72, avgCornersPerGame = 9.5, avgYellowPerGame = 4.4),

        // === AMERICAS ===
        LeagueInfo("usa.1", "MLS", "Amerika Serikat", "USA", LeagueRegion.AMERICAS, isPopular = true, physicalityFactor = 1.03, avgGoalsPerGame = 2.92, avgCornersPerGame = 10.1, avgYellowPerGame = 4.1),
        LeagueInfo("usa.nwsl", "NWSL", "Amerika Serikat", "USA", LeagueRegion.AMERICAS, physicalityFactor = 0.94, avgGoalsPerGame = 2.72, avgCornersPerGame = 9.7, avgYellowPerGame = 2.9),
        LeagueInfo("usa.usl.1", "USL Championship", "Amerika Serikat", "USA", LeagueRegion.AMERICAS, physicalityFactor = 1.06, avgGoalsPerGame = 2.78, avgCornersPerGame = 9.8, avgYellowPerGame = 4.4),
        LeagueInfo("mex.1", "Liga MX", "Meksiko", "MEX", LeagueRegion.AMERICAS, isPopular = true, physicalityFactor = 1.16, avgGoalsPerGame = 2.68, avgCornersPerGame = 9.6, avgYellowPerGame = 4.9),
        LeagueInfo("mex.2", "Liga de Expansión MX", "Meksiko", "MEX", LeagueRegion.AMERICAS, physicalityFactor = 1.15, avgGoalsPerGame = 2.52, avgCornersPerGame = 9.3, avgYellowPerGame = 4.8),
        LeagueInfo("bra.1", "Brasileirão Série A", "Brasil", "BRA", LeagueRegion.AMERICAS, isPopular = true, physicalityFactor = 1.22, avgGoalsPerGame = 2.48, avgCornersPerGame = 10.2, avgYellowPerGame = 5.4),
        LeagueInfo("bra.2", "Brasileirão Série B", "Brasil", "BRA", LeagueRegion.AMERICAS, physicalityFactor = 1.23, avgGoalsPerGame = 2.24, avgCornersPerGame = 9.9, avgYellowPerGame = 5.6),
        LeagueInfo("arg.1", "Liga Profesional", "Argentina", "ARG", LeagueRegion.AMERICAS, isPopular = true, physicalityFactor = 1.24, avgGoalsPerGame = 2.26, avgCornersPerGame = 9.4, avgYellowPerGame = 5.5),
        LeagueInfo("col.1", "Categoría Primera A", "Kolombia", "COL", LeagueRegion.AMERICAS, physicalityFactor = 1.20, avgGoalsPerGame = 2.34, avgCornersPerGame = 9.3, avgYellowPerGame = 5.3),
        LeagueInfo("chi.1", "Primera División", "Chili", "CHI", LeagueRegion.AMERICAS, physicalityFactor = 1.19, avgGoalsPerGame = 2.60, avgCornersPerGame = 9.5, avgYellowPerGame = 5.1),
        LeagueInfo("uru.1", "Primera División Uruguay", "Uruguay", "URU", LeagueRegion.AMERICAS, physicalityFactor = 1.23, avgGoalsPerGame = 2.40, avgCornersPerGame = 9.4, avgYellowPerGame = 5.6),
        LeagueInfo("per.1", "Liga 1 Peru", "Peru", "PER", LeagueRegion.AMERICAS, physicalityFactor = 1.21, avgGoalsPerGame = 2.62, avgCornersPerGame = 9.3, avgYellowPerGame = 5.4),
        LeagueInfo("ecu.1", "LigaPro Ekuador", "Ekuador", "ECU", LeagueRegion.AMERICAS, physicalityFactor = 1.18, avgGoalsPerGame = 2.54, avgCornersPerGame = 9.5, avgYellowPerGame = 5.1),
        LeagueInfo("par.1", "División Profesional", "Paraguay", "PAR", LeagueRegion.AMERICAS, physicalityFactor = 1.22, avgGoalsPerGame = 2.46, avgCornersPerGame = 9.4, avgYellowPerGame = 5.5),
        LeagueInfo("crc.1", "Primera División Kosta Rika", "Kosta Rika", "CRC", LeagueRegion.AMERICAS, physicalityFactor = 1.15, avgGoalsPerGame = 2.58, avgCornersPerGame = 9.3, avgYellowPerGame = 4.9),
        LeagueInfo("conmebol.libertadores", "Copa Libertadores", "Amerika Selatan", "LIB", LeagueRegion.AMERICAS, isPopular = true, physicalityFactor = 1.25, avgGoalsPerGame = 2.46, avgCornersPerGame = 9.6, avgYellowPerGame = 5.5),
        LeagueInfo("conmebol.sudamericana", "Copa Sudamericana", "Amerika Selatan", "SUD", LeagueRegion.AMERICAS, physicalityFactor = 1.22, avgGoalsPerGame = 2.42, avgCornersPerGame = 9.5, avgYellowPerGame = 5.2),
        LeagueInfo("concacaf.champions", "CONCACAF Champions Cup", "Amerika Utara", "CCC", LeagueRegion.AMERICAS, physicalityFactor = 1.14, avgGoalsPerGame = 2.74, avgCornersPerGame = 9.7, avgYellowPerGame = 4.6),

        // === OCEANIA, AFRICA & WORLD ===
        LeagueInfo("aus.1", "A-League Men", "Australia", "AUS", LeagueRegion.WORLD, physicalityFactor = 1.02, avgGoalsPerGame = 3.04, avgCornersPerGame = 10.3, avgYellowPerGame = 3.8),
        LeagueInfo("aus.w.1", "A-League Women", "Australia", "AUS", LeagueRegion.WORLD, physicalityFactor = 0.90, avgGoalsPerGame = 2.92, avgCornersPerGame = 9.5, avgYellowPerGame = 2.6),
        LeagueInfo("rsa.1", "South African Premiership", "Afrika Selatan", "RSA", LeagueRegion.WORLD, physicalityFactor = 1.12, avgGoalsPerGame = 2.18, avgCornersPerGame = 9.1, avgYellowPerGame = 4.3),
        LeagueInfo("egy.1", "Egyptian Premier League", "Mesir", "EGY", LeagueRegion.WORLD, physicalityFactor = 1.14, avgGoalsPerGame = 2.30, avgCornersPerGame = 9.2, avgYellowPerGame = 4.6),
        LeagueInfo("mar.1", "Botola Pro", "Maroko", "MAR", LeagueRegion.WORLD, physicalityFactor = 1.15, avgGoalsPerGame = 2.24, avgCornersPerGame = 9.1, avgYellowPerGame = 4.7),
        LeagueInfo("tun.1", "Ligue 1 Tunisia", "Tunisia", "TUN", LeagueRegion.WORLD, physicalityFactor = 1.16, avgGoalsPerGame = 2.16, avgCornersPerGame = 8.9, avgYellowPerGame = 4.8),
        LeagueInfo("alg.1", "Ligue 1 Aljazair", "Aljazair", "ALG", LeagueRegion.WORLD, physicalityFactor = 1.17, avgGoalsPerGame = 2.20, avgCornersPerGame = 9.0, avgYellowPerGame = 4.9),
        LeagueInfo("caf.champions", "CAF Champions League", "Afrika", "CAF", LeagueRegion.WORLD, isPopular = true, physicalityFactor = 1.18, avgGoalsPerGame = 2.28, avgCornersPerGame = 9.2, avgYellowPerGame = 4.6),
        LeagueInfo("caf.nations", "Africa Cup of Nations", "Afrika", "AFCON", LeagueRegion.WORLD, physicalityFactor = 1.16, avgGoalsPerGame = 2.34, avgCornersPerGame = 9.1, avgYellowPerGame = 4.4),
        LeagueInfo("fifa.world", "FIFA World Cup", "Internasional", "FIFA", LeagueRegion.WORLD, isPopular = true, physicalityFactor = 1.08, avgGoalsPerGame = 2.64, avgCornersPerGame = 9.8, avgYellowPerGame = 4.0),
        LeagueInfo("fifa.cwc", "FIFA Club World Cup", "Internasional", "CWC", LeagueRegion.WORLD, isPopular = true, physicalityFactor = 1.07, avgGoalsPerGame = 2.84, avgCornersPerGame = 9.9, avgYellowPerGame = 4.1),
        LeagueInfo("fifa.worldq.uefa", "Kualifikasi Piala Dunia UEFA", "Eropa", "UEFA", LeagueRegion.WORLD, physicalityFactor = 1.05, avgGoalsPerGame = 2.82, avgCornersPerGame = 9.8, avgYellowPerGame = 3.9),
        LeagueInfo("fifa.worldq.conmebol", "Kualifikasi Piala Dunia CONMEBOL", "Amerika Selatan", "CONM", LeagueRegion.WORLD, physicalityFactor = 1.24, avgGoalsPerGame = 2.36, avgCornersPerGame = 9.3, avgYellowPerGame = 5.4),
        LeagueInfo("fifa.worldq.afc", "Kualifikasi Piala Dunia AFC", "Asia", "AFC", LeagueRegion.WORLD, physicalityFactor = 1.08, avgGoalsPerGame = 2.68, avgCornersPerGame = 9.4, avgYellowPerGame = 4.1),
        LeagueInfo("fifa.worldq.caf", "Kualifikasi Piala Dunia CAF", "Afrika", "CAF", LeagueRegion.WORLD, physicalityFactor = 1.15, avgGoalsPerGame = 2.32, avgCornersPerGame = 9.0, avgYellowPerGame = 4.3),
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
        "uefa.europa.conf",
        "eng.2",
        "idn.1",
        "idn.2",
        "sau.1",
        "ned.1",
        "por.1",
        "tur.1",
        "jpn.1",
        "kor.1",
        "usa.1",
        "mex.1",
        "bra.1",
        "arg.1",
        "afc.champions",
        "conmebol.libertadores"
    )

    fun leaguesForRegion(region: LeagueRegion): List<LeagueInfo> = when (region) {
        LeagueRegion.ALL -> allLeagues
        LeagueRegion.POPULAR -> allLeagues.filter { it.isPopular }
        LeagueRegion.INDONESIA -> allLeagues.filter { it.region == LeagueRegion.INDONESIA || it.country.equals("Indonesia", ignoreCase = true) }
        LeagueRegion.ASIA_ID -> allLeagues.filter { it.region == LeagueRegion.ASIA_ID || it.region == LeagueRegion.INDONESIA }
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
