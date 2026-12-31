package com.shivam.gamebooster.presentation.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.shivam.gamebooster.R
import com.shivam.gamebooster.core.components.AppCard
import com.shivam.gamebooster.core.components.EmptyState
import com.shivam.gamebooster.core.components.IconTile
import com.shivam.gamebooster.core.components.LoadingState
import com.shivam.gamebooster.core.components.ScreenScaffold
import com.shivam.gamebooster.core.components.ScoreRing
import com.shivam.gamebooster.core.components.SectionTitle
import com.shivam.gamebooster.core.components.StatChip
import com.shivam.gamebooster.core.di.AppContainer
import com.shivam.gamebooster.core.icons.AppIcons
import com.shivam.gamebooster.core.theme.AccentCyan
import com.shivam.gamebooster.core.theme.Amber
import com.shivam.gamebooster.core.theme.CardAlt
import com.shivam.gamebooster.core.theme.Danger
import com.shivam.gamebooster.core.theme.Rajdhani
import com.shivam.gamebooster.core.theme.PrimaryGreen
import com.shivam.gamebooster.core.theme.Purple
import com.shivam.gamebooster.core.theme.TextMain
import com.shivam.gamebooster.core.theme.TextMuted
import com.shivam.gamebooster.data.KnownGames
import com.shivam.gamebooster.domain.model.DeviceSnapshot
import com.shivam.gamebooster.domain.model.GameApp
import com.shivam.gamebooster.domain.model.GameProfile
import com.shivam.gamebooster.domain.model.UserPrefs
import com.shivam.gamebooster.domain.usecase.ReadyScoreCalculator
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class HomeState(
    val snapshot: DeviceSnapshot? = null,
    val prefs: UserPrefs = UserPrefs(),
    val games: List<GameApp> = emptyList(),
    val gamesLoaded: Boolean = false
)

private class HomeViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(HomeState())
    val state: StateFlow<HomeState> = _state.asStateFlow()

    init {
        // Live device snapshot, refreshed about every 5 seconds.
        viewModelScope.launch {
            while (isActive) {
                val snapshot = withContext(Dispatchers.IO) { container.device.snapshot() }
                _state.update { it.copy(snapshot = snapshot) }
                delay(5000)
            }
        }
        // Games list follows the user's selected games; falls back to detected games.
        viewModelScope.launch {
            val detected = withContext(Dispatchers.IO) {
                runCatching { container.games.detectedGames() }.getOrDefault(emptyList())
            }
            container.prefs.prefs.collect { prefs ->
                val games = withContext(Dispatchers.IO) {
                    if (prefs.selectedGamePackages.isEmpty()) {
                        detected
                    } else {
                        prefs.selectedGamePackages.mapNotNull { pkg ->
                            detected.firstOrNull { it.packageName == pkg }
                                ?: if (container.games.isInstalled(pkg)) {
                                    GameApp(
                                        packageName = pkg,
                                        name = container.games.appName(pkg),
                                        isKnownGame = KnownGames.packages.containsKey(pkg)
                                    )
                                } else {
                                    null
                                }
                        }.sortedBy { it.name.lowercase() }
                    }
                }
                _state.update { it.copy(prefs = prefs, games = games, gamesLoaded = true) }
            }
        }
    }
}

private val dailyTips = listOf(
    "Charge above 40% before ranked — low battery can throttle performance.",
    "If your phone feels hot, rest it for 5 minutes. Heat is the biggest FPS killer.",
    "Play on 5 GHz Wi-Fi or strong mobile data, whichever gives lower ping in the ping test.",
    "Close heavy apps before a match so your game gets more RAM.",
    "Keep at least 3 GB storage free — a full phone slows down everything.",
    "Turn on Do Not Disturb before the final circle. One pop-up can cost the match.",
    "Lower shadows first if FPS drops; it usually helps more than lowering graphics.",
    "Wipe your screen and thumbs — sweat ruins aim more than sensitivity does.",
    "Take a 5-minute break every hour. Your aim and eyes will thank you.",
    "Test ping before ranked, not during. Switch network early if it is high."
)

@Composable
fun HomeScreen(
    container: AppContainer,
    onOpenGames: () -> Unit,
    onOpenGame: (String) -> Unit,
    onBoost: (String?) -> Unit,
    onOpenFocus: () -> Unit
) {
    val viewModel: HomeViewModel = viewModel(
        factory = viewModelFactory { initializer { HomeViewModel(container) } }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snapshot = state.snapshot
    val prefs = state.prefs
    val tip = remember {
        dailyTips[Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % dailyTips.size]
    }

    ScreenScaffold(title = "Game Booster") {
        Column(
            Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (snapshot == null) {
                LoadingState("Checking your phone...")
            } else {
                val ready = ReadyScoreCalculator.calculate(snapshot, prefs.lastPingMs)
                val overheating = snapshot.batteryTempC >= 42f
                val lowBattery = snapshot.batteryPercent in 0..20 && !snapshot.isCharging

                if (overheating || lowBattery) {
                    AppCard(
                        Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                if (overheating) Danger else Amber,
                                RoundedCornerShape(18.dp)
                            )
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconTile(
                                if (overheating) AppIcons.Flame else AppIcons.Battery,
                                if (overheating) Danger else Amber,
                                44
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (overheating) "Phone is overheating" else "Battery is low",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    if (overheating) {
                                        "Battery is at ${formatTemp(snapshot.batteryTempC)}. Let it cool down before ranked, or FPS may drop."
                                    } else {
                                        "Battery is at ${snapshot.batteryPercent}%. Charge a little before a long session."
                                    },
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }

                AppCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ScoreRing(score = ready.score, size = 138)
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Match readiness", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(6.dp))
                            val notes = (ready.warnings + ready.reasons).take(3)
                            if (notes.isEmpty()) {
                                Text(
                                    "Your phone looks ready to play.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            } else {
                                notes.forEach { note ->
                                    Row(Modifier.padding(vertical = 2.dp)) {
                                        Text(
                                            "• ",
                                            color = if (note in ready.warnings) Amber else PrimaryGreen,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                        Text(note, style = MaterialTheme.typography.bodySmall, color = TextMain)
                                    }
                                }
                            }
                        }
                    }
                }

                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier
                                .size(178.dp)
                                .shadow(
                                    elevation = 26.dp,
                                    shape = CircleShape,
                                    ambientColor = PrimaryGreen,
                                    spotColor = PrimaryGreen
                                )
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(PrimaryGreen, AccentCyan))
                                )
                                .border(2.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                .clickable { onBoost(state.games.firstOrNull()?.packageName) },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    AppIcons.Bolt,
                                    contentDescription = "Boost",
                                    tint = Color(0xFF04140A),
                                    modifier = Modifier.size(46.dp)
                                )
                                Text(
                                    "BOOST",
                                    fontFamily = Rajdhani,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 24.sp,
                                    color = Color(0xFF04140A)
                                )
                                Text(
                                    "Tap to prepare",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF04140A).copy(alpha = 0.75f)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            state.games.firstOrNull()?.let { "Prepares your phone for ${it.name}" }
                                ?: "Checks battery, temperature, ping and focus settings",
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatChip(
                        icon = AppIcons.Wifi,
                        label = "PING",
                        value = if (prefs.lastPingMs >= 0) "${prefs.lastPingMs} ms" else "Not tested",
                        tint = AccentCyan,
                        modifier = Modifier.weight(1f)
                    )
                    StatChip(
                        icon = AppIcons.Flame,
                        label = "TEMP",
                        value = if (snapshot.batteryTempC >= 0f) formatTemp(snapshot.batteryTempC) else "—",
                        tint = if (snapshot.batteryTempC >= 40f) Danger else Amber,
                        modifier = Modifier.weight(1f)
                    )
                    StatChip(
                        icon = AppIcons.Battery,
                        label = if (snapshot.isCharging) "CHARGING" else "BATTERY",
                        value = if (snapshot.batteryPercent >= 0) "${snapshot.batteryPercent}%" else "—",
                        tint = if (snapshot.batteryPercent in 0..20) Danger else PrimaryGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatChip(
                        icon = AppIcons.Chip,
                        label = "RAM IN USE",
                        value = "${snapshot.ramUsedPercent}%",
                        tint = Purple,
                        modifier = Modifier.weight(1f)
                    )
                    StatChip(
                        icon = AppIcons.Gauge,
                        label = "DISPLAY",
                        value = "${snapshot.refreshRateHz.roundToInt()} Hz",
                        tint = AccentCyan,
                        modifier = Modifier.weight(1f)
                    )
                    StatChip(
                        icon = AppIcons.Globe,
                        label = "NETWORK",
                        value = snapshot.networkType,
                        tint = if (snapshot.isOnline) PrimaryGreen else Danger,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionTitle("Your Games", Modifier.weight(1f))
                TextButton(onClick = onOpenGames) {
                    Text("See all", color = PrimaryGreen, fontWeight = FontWeight.Bold)
                }
            }

            when {
                !state.gamesLoaded -> LoadingState("Finding your games...")
                state.games.isEmpty() -> AppCard(Modifier.fillMaxWidth()) {
                    EmptyState(
                        title = "No games yet",
                        subtitle = "Add the games you play so you can boost and launch them in one tap.",
                        lottieRaw = R.raw.anim_empty_state,
                        actionText = "Find games",
                        onAction = onOpenGames
                    )
                }
                else -> LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(state.games, key = { it.packageName }) { game ->
                        val profile = prefs.gameProfiles[game.packageName] ?: game.profile
                        Column(
                            Modifier
                                .width(86.dp)
                                .clickable { onOpenGame(game.packageName) },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            GameEmblem(game, size = 74)
                            Spacer(Modifier.height(7.dp))
                            Text(
                                game.name,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextMain,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                profileLabel(profile),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = profileTint(profile),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(profileTint(profile).copy(alpha = 0.15f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                                maxLines = 1
                            )
                        }
                    }
                    item(key = "all_games") {
                        Column(
                            Modifier
                                .width(86.dp)
                                .clickable { onOpenGames() },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                Modifier
                                    .size(74.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(CardAlt)
                                    .border(1.dp, Color(0xFF22303F), RoundedCornerShape(22.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    AppIcons.Grid,
                                    contentDescription = "All games",
                                    tint = AccentCyan,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Spacer(Modifier.height(7.dp))
                            Text(
                                "All games",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextMain,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            AppCard(Modifier.fillMaxWidth(), onClick = onOpenFocus) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(AppIcons.BellOff, PrimaryGreen, 48)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Focus mode", style = MaterialTheme.typography.titleMedium)
                        Text(
                            buildString {
                                append(if (prefs.focus.dnd) "Do Not Disturb on" else "Do Not Disturb off")
                                append(" • ")
                                append(
                                    if (prefs.focus.brightnessLock) {
                                        "Brightness lock ${prefs.focus.brightnessPercent}%"
                                    } else {
                                        "Brightness lock off"
                                    }
                                )
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Icon(
                        AppIcons.Play,
                        contentDescription = "Open focus mode",
                        tint = TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AppCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(AppIcons.Star, Amber, 44)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Tip of the day", style = MaterialTheme.typography.titleMedium)
                        Text(tip, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}

private fun formatTemp(tempC: Float): String = String.format(Locale.US, "%.1f°C", tempC)

private fun profileLabel(profile: GameProfile): String = when (profile) {
    GameProfile.COMPETITIVE -> "Competitive"
    GameProfile.BALANCED -> "Balanced"
    GameProfile.BATTERY_SAVER -> "Battery saver"
}

private fun profileTint(profile: GameProfile): Color = when (profile) {
    GameProfile.COMPETITIVE -> PrimaryGreen
    GameProfile.BALANCED -> AccentCyan
    GameProfile.BATTERY_SAVER -> Amber
}

private val emblemPalettes = listOf(
    PrimaryGreen to AccentCyan,
    Purple to AccentCyan,
    Amber to Danger,
    AccentCyan to Purple,
    PrimaryGreen to Purple,
    Danger to Purple
)

@Composable
private fun GameEmblem(game: GameApp, size: Int) {
    val palette = emblemPalettes[(game.packageName.hashCode() and 0x7fffffff) % emblemPalettes.size]
    val name = game.name.lowercase()
    val motif = when {
        "free fire" in name || "pubg" in name || "bgmi" in name || "call of duty" in name ||
            "scarfall" in name -> AppIcons.Crosshair
        "clash" in name || "royale" in name -> AppIcons.Crown
        "asphalt" in name || "racing" in name -> AppIcons.Gauge
        "football" in name || "efootball" in name || "fc " in name -> AppIcons.Trophy
        "genshin" in name || "roblox" in name -> AppIcons.Star
        "pool" in name -> AppIcons.Target
        else -> AppIcons.Gamepad
    }
    Box(
        Modifier
            .size(size.dp)
            .clip(RoundedCornerShape((size * 0.30f).dp))
            .background(Brush.linearGradient(listOf(palette.first, palette.second))),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            motif,
            contentDescription = null,
            tint = Color(0xFF04140A),
            modifier = Modifier.size((size * 0.52f).dp)
        )
    }
}
