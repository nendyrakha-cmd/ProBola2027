package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.ai.PlaceholderAiPredictionRepository
import com.example.data.local.PitchIqDatabase
import com.example.data.remote.ApiFootballCoordinator
import com.example.data.remote.ApiFootballService
import com.example.data.remote.EspnApiService
import com.example.data.repository.FootballRepository
import com.example.ui.screens.LeagueDetailScreen
import com.example.ui.screens.LeaguesScreen
import com.example.ui.screens.MatchDetailScreen
import com.example.ui.screens.SavedScreen
import com.example.ui.screens.ScheduleScreen
import com.example.ui.theme.PitchIQTheme
import com.example.ui.theme.TurfEmerald
import com.example.ui.viewmodel.AppViewModelFactory
import com.example.ui.viewmodel.LeaguesViewModel
import com.example.ui.viewmodel.MatchDetailViewModel
import com.example.ui.viewmodel.MatchDetailViewModelFactory
import com.example.ui.viewmodel.SavedViewModel
import com.example.ui.viewmodel.ScheduleViewModel

object PitchRoutes {
    const val ROUTE_HOME = "home"
    const val ROUTE_LEAGUES = "leagues"
    const val ROUTE_SAVED = "saved"
    const val ROUTE_LEAGUE_DETAIL = "league/{slug}"
    const val ROUTE_MATCH_DETAIL = "match/{leagueSlug}/{eventId}"

    fun leagueDetail(slug: String) = "league/$slug"
    fun matchDetail(leagueSlug: String, eventId: String) = "match/$leagueSlug/$eventId"
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val bottomTabs = listOf(
    BottomNavTab(
        route = PitchRoutes.ROUTE_HOME,
        label = "Jadwal",
        selectedIcon = Icons.Rounded.SportsSoccer,
        unselectedIcon = Icons.Outlined.SportsSoccer,
        testTag = "nav_tab_home"
    ),
    BottomNavTab(
        route = PitchRoutes.ROUTE_LEAGUES,
        label = "Liga",
        selectedIcon = Icons.Rounded.Public,
        unselectedIcon = Icons.Outlined.Public,
        testTag = "nav_tab_leagues"
    ),
    BottomNavTab(
        route = PitchRoutes.ROUTE_SAVED,
        label = "Tersimpan",
        selectedIcon = Icons.Rounded.Bookmark,
        unselectedIcon = Icons.Outlined.BookmarkBorder,
        testTag = "nav_tab_saved"
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = PitchIqDatabase.getInstance(applicationContext)
        val apiFootballCoordinator = if (ApiFootballService.isKeyConfigured()) {
            ApiFootballCoordinator(ApiFootballService.create())
        } else null
        val repository = FootballRepository(
            api = EspnApiService.create(),
            savedMatchDao = db.savedMatchDao(),
            aiRepository = PlaceholderAiPredictionRepository(),
            apiFootball = apiFootballCoordinator
        )

        setContent {
            var darkTheme by rememberSaveable { mutableStateOf(true) }
            PitchIQTheme(darkTheme = darkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    PitchIqApp(
                        repository = repository,
                        darkTheme = darkTheme,
                        onToggleTheme = { darkTheme = !darkTheme }
                    )
                }
            }
        }
    }
}

@Composable
fun PitchIqApp(
    repository: FootballRepository,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit
) {
    val navController = rememberNavController()
    val factory = remember(repository) { AppViewModelFactory(repository) }
    val scheduleViewModel: ScheduleViewModel = viewModel(factory = factory)
    val leaguesViewModel: LeaguesViewModel = viewModel(factory = factory)
    val savedViewModel: SavedViewModel = viewModel(factory = factory)

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val showBottomBar = currentDestination?.route in bottomTabs.map { it.route }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    tonalElevation = 3.dp,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    bottomTabs.forEach { tab ->
                        val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = TurfEmerald,
                                selectedTextColor = TurfEmerald,
                                indicatorColor = TurfEmerald.copy(alpha = 0.16f),
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = PitchRoutes.ROUTE_HOME
            ) {
                composable(PitchRoutes.ROUTE_HOME) {
                    ScheduleScreen(
                        viewModel = scheduleViewModel,
                        darkTheme = darkTheme,
                        onToggleTheme = onToggleTheme,
                        onMatchClick = { match ->
                            navController.navigate(PitchRoutes.matchDetail(match.leagueSlug, match.eventId))
                        },
                        onLeagueClick = { slug ->
                            navController.navigate(PitchRoutes.leagueDetail(slug))
                        },
                        onExploreLeagues = {
                            navController.navigate(PitchRoutes.ROUTE_LEAGUES) {
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable(PitchRoutes.ROUTE_LEAGUES) {
                    LeaguesScreen(
                        viewModel = leaguesViewModel,
                        onLeagueClick = { slug ->
                            navController.navigate(PitchRoutes.leagueDetail(slug))
                        }
                    )
                }

                composable(PitchRoutes.ROUTE_SAVED) {
                    SavedScreen(
                        viewModel = savedViewModel,
                        onMatchClick = { eventId, leagueSlug ->
                            navController.navigate(PitchRoutes.matchDetail(leagueSlug, eventId))
                        },
                        onBrowseSchedule = {
                            navController.navigate(PitchRoutes.ROUTE_HOME) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable(
                    route = PitchRoutes.ROUTE_LEAGUE_DETAIL,
                    arguments = listOf(navArgument("slug") { type = NavType.StringType })
                ) { entry ->
                    val slug = entry.arguments?.getString("slug").orEmpty()
                    LeagueDetailScreen(
                        leagueSlug = slug,
                        viewModel = leaguesViewModel,
                        onBack = { navController.popBackStack() },
                        onMatchClick = { match ->
                            navController.navigate(PitchRoutes.matchDetail(match.leagueSlug, match.eventId))
                        }
                    )
                }

                composable(
                    route = PitchRoutes.ROUTE_MATCH_DETAIL,
                    arguments = listOf(
                        navArgument("leagueSlug") { type = NavType.StringType },
                        navArgument("eventId") { type = NavType.StringType }
                    )
                ) { entry ->
                    val leagueSlug = entry.arguments?.getString("leagueSlug").orEmpty()
                    val eventId = entry.arguments?.getString("eventId").orEmpty()
                    val detailFactory = remember(repository, eventId, leagueSlug) {
                        MatchDetailViewModelFactory(repository, eventId, leagueSlug)
                    }
                    val detailVm: MatchDetailViewModel = viewModel(
                        key = "match_${leagueSlug}_$eventId",
                        factory = detailFactory
                    )
                    MatchDetailScreen(
                        viewModel = detailVm,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
