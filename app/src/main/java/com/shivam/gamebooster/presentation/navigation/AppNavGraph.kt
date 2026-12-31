package com.shivam.gamebooster.presentation.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.shivam.gamebooster.core.di.AppContainer
import com.shivam.gamebooster.core.icons.AppIcons
import com.shivam.gamebooster.core.theme.*
import com.shivam.gamebooster.presentation.boost.BoostingScreen
import com.shivam.gamebooster.presentation.boost.ReadyReportScreen
import com.shivam.gamebooster.presentation.focus.FocusScreen
import com.shivam.gamebooster.presentation.games.GameDetailScreen
import com.shivam.gamebooster.presentation.games.GamesScreen
import com.shivam.gamebooster.presentation.home.HomeScreen
import com.shivam.gamebooster.presentation.onboarding.*
import com.shivam.gamebooster.presentation.overlay.CrosshairScreen
import com.shivam.gamebooster.presentation.overlay.HudSettingsScreen
import com.shivam.gamebooster.presentation.paywall.PaywallScreen
import com.shivam.gamebooster.presentation.settings.SettingsScreen
import com.shivam.gamebooster.presentation.stats.GamingScoreScreen
import com.shivam.gamebooster.presentation.stats.StatsScreen
import com.shivam.gamebooster.presentation.tools.*

object Routes {
    const val SPLASH = "splash"
    const val LANGUAGE = "language"
    const val ONBOARDING = "onboarding"
    const val CHOOSE_GAMES = "choose_games"
    const val PHONE_STYLE = "phone_style"
    const val PERMISSIONS = "permissions"
    const val HOME = "home"
    const val GAMES = "games"
    const val TOOLS = "tools"
    const val PROFILE = "profile"
    const val GAME_DETAIL = "game/{pkg}"
    const val BOOSTING = "boosting?pkg={pkg}"
    const val READY = "ready?pkg={pkg}&before={before}&after={after}"
    const val FOCUS = "focus"
    const val HUD = "hud"
    const val CROSSHAIR = "crosshair"
    const val SENSITIVITY = "sensitivity"
    const val PING = "ping"
    const val NAME = "stylish_name"
    const val AIM = "aim_trainer"
    const val STATS = "stats"
    const val SCORE = "gaming_score"
    const val PAYWALL = "paywall"
    fun gameDetail(pkg: String) = "game/$pkg"
    fun boosting(pkg: String?) = if (pkg.isNullOrBlank()) "boosting" else "boosting?pkg=$pkg"
    fun ready(pkg: String?, before: Int, after: Int) =
        "ready?pkg=${pkg ?: ""}&before=$before&after=$after"
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)
private val tabs = listOf(
    Tab(Routes.HOME, "Home", AppIcons.Home),
    Tab(Routes.GAMES, "Games", AppIcons.Grid),
    Tab(Routes.TOOLS, "Tools", AppIcons.Wrench),
    Tab(Routes.PROFILE, "Profile", AppIcons.User)
)
private val mainRoutes = tabs.map { it.route }.toSet()

@Composable
fun AppNavGraph(container: AppContainer) {
    val nav = rememberNavController()
    val prefs by container.prefs.prefs.collectAsStateWithLifecycle(initialValue = null)
    val backEntry by nav.currentBackStackEntryAsState()
    val currentRoute = backEntry?.destination?.route
    val showBottomBar = currentRoute in mainRoutes

    Scaffold(
        containerColor = Bg,
        bottomBar = {
            if (showBottomBar) {
                Box(
                    Modifier.fillMaxWidth().background(Card).navigationBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        tabs.take(2).forEach { tab ->
                            TabItem(tab, currentRoute == tab.route, Modifier.weight(1f)) {
                                nav.navigate(tab.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true; restoreState = true
                                }
                            }
                        }
                        Box(
                            Modifier.size(58.dp).clip(CircleShape)
                                .background(Brush.linearGradient(listOf(PrimaryGreen, AccentCyan)))
                                .clickable { nav.navigate(Routes.boosting(null)) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(AppIcons.Bolt, contentDescription = "Boost", tint = Color(0xFF04140A), modifier = Modifier.size(30.dp))
                        }
                        tabs.drop(2).forEach { tab ->
                            TabItem(tab, currentRoute == tab.route, Modifier.weight(1f)) {
                                nav.navigate(tab.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true; restoreState = true
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            NavHost(navController = nav, startDestination = Routes.SPLASH) {
                composable(Routes.SPLASH) {
                    SplashScreen(onDone = {
                        val p = prefs
                        val dest = when {
                            p == null -> Routes.LANGUAGE
                            !p.languageChosen -> Routes.LANGUAGE
                            !p.onboardingDone -> Routes.ONBOARDING
                            !p.setupDone -> Routes.CHOOSE_GAMES
                            else -> Routes.HOME
                        }
                        nav.navigate(dest) { popUpTo(Routes.SPLASH) { inclusive = true } }
                    })
                }
                composable(Routes.LANGUAGE) {
                    LanguageScreen(container, onContinue = {
                        val p = prefs
                        if (p?.setupDone == true) {
                            nav.navigate(Routes.HOME) { popUpTo(Routes.LANGUAGE) { inclusive = true } }
                        } else nav.navigate(Routes.ONBOARDING)
                    })
                }
                composable(Routes.ONBOARDING) {
                    OnboardingScreen(container, onDone = { nav.navigate(Routes.CHOOSE_GAMES) })
                }
                composable(Routes.CHOOSE_GAMES) {
                    ChooseGamesScreen(container, onContinue = { nav.navigate(Routes.PHONE_STYLE) })
                }
                composable(Routes.PHONE_STYLE) {
                    PhoneStyleScreen(container, onContinue = { nav.navigate(Routes.PERMISSIONS) })
                }
                composable(Routes.PERMISSIONS) {
                    PermissionsScreen(container, onContinue = {
                        nav.navigate(Routes.HOME) {
                            popUpTo(Routes.SPLASH) { inclusive = true }
                            launchSingleTop = true
                        }
                    })
                }
                composable(Routes.HOME) {
                    HomeScreen(
                        container = container,
                        onOpenGames = { nav.navigate(Routes.GAMES) },
                        onOpenGame = { nav.navigate(Routes.gameDetail(it)) },
                        onBoost = { nav.navigate(Routes.boosting(it)) },
                        onOpenFocus = { nav.navigate(Routes.FOCUS) }
                    )
                }
                composable(Routes.GAMES) {
                    GamesScreen(container, onOpenGame = { nav.navigate(Routes.gameDetail(it)) })
                }
                composable(Routes.TOOLS) {
                    ToolsScreen(
                        container = container,
                        onSensitivity = { nav.navigate(Routes.SENSITIVITY) },
                        onPing = { nav.navigate(Routes.PING) },
                        onName = { nav.navigate(Routes.NAME) },
                        onAim = { nav.navigate(Routes.AIM) },
                        onHud = { nav.navigate(Routes.HUD) },
                        onCrosshair = { nav.navigate(Routes.CROSSHAIR) },
                        onStats = { nav.navigate(Routes.STATS) },
                        onScore = { nav.navigate(Routes.SCORE) },
                        onFocus = { nav.navigate(Routes.FOCUS) }
                    )
                }
                composable(Routes.PROFILE) {
                    SettingsScreen(
                        container = container,
                        onLanguage = { nav.navigate(Routes.LANGUAGE) },
                        onPaywall = { nav.navigate(Routes.PAYWALL) },
                        onPermissions = { nav.navigate(Routes.PERMISSIONS) }
                    )
                }
                composable(
                    Routes.GAME_DETAIL,
                    arguments = listOf(navArgument("pkg") { type = NavType.StringType })
                ) { entry ->
                    val pkg = entry.arguments?.getString("pkg") ?: ""
                    GameDetailScreen(container, pkg, onBack = { nav.popBackStack() },
                        onBoost = { nav.navigate(Routes.boosting(it)) })
                }
                composable(
                    Routes.BOOSTING,
                    arguments = listOf(navArgument("pkg") { type = NavType.StringType; nullable = true; defaultValue = null })
                ) { entry ->
                    val pkg = entry.arguments?.getString("pkg")
                    BoostingScreen(container, pkg,
                        onDone = { before, after ->
                            nav.navigate(Routes.ready(pkg, before, after)) {
                                popUpTo(Routes.BOOSTING) { inclusive = true }
                            }
                        },
                        onBack = { nav.popBackStack() })
                }
                composable(
                    Routes.READY,
                    arguments = listOf(
                        navArgument("pkg") { type = NavType.StringType; nullable = true; defaultValue = null },
                        navArgument("before") { type = NavType.IntType; defaultValue = 0 },
                        navArgument("after") { type = NavType.IntType; defaultValue = 0 }
                    )
                ) { entry ->
                    ReadyReportScreen(
                        container = container,
                        packageName = entry.arguments?.getString("pkg")?.ifBlank { null },
                        scoreBefore = entry.arguments?.getInt("before") ?: 0,
                        scoreAfter = entry.arguments?.getInt("after") ?: 0,
                        onHome = {
                            nav.navigate(Routes.HOME) {
                                popUpTo(Routes.HOME) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    )
                }
                composable(Routes.FOCUS) { FocusScreen(container) { nav.popBackStack() } }
                composable(Routes.HUD) { HudSettingsScreen(container) { nav.popBackStack() } }
                composable(Routes.CROSSHAIR) { CrosshairScreen(container) { nav.popBackStack() } }
                composable(Routes.SENSITIVITY) { SensitivityScreen(container) { nav.popBackStack() } }
                composable(Routes.PING) { PingScreen(container) { nav.popBackStack() } }
                composable(Routes.NAME) { StylishNameScreen(container) { nav.popBackStack() } }
                composable(Routes.AIM) { AimTrainerScreen(container) { nav.popBackStack() } }
                composable(Routes.STATS) { StatsScreen(container) { nav.popBackStack() } }
                composable(Routes.SCORE) { GamingScoreScreen(container) { nav.popBackStack() } }
                composable(Routes.PAYWALL) { PaywallScreen(container) { nav.popBackStack() } }
            }
        }
    }
}

@Composable
private fun TabItem(tab: Tab, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(CircleShape).clickable(onClick = onClick).padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(tab.icon, contentDescription = tab.label,
            tint = if (selected) PrimaryGreen else TextMuted, modifier = Modifier.size(23.dp))
        Text(tab.label, fontSize = 10.sp,
            color = if (selected) PrimaryGreen else TextMuted,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Normal)
    }
}
