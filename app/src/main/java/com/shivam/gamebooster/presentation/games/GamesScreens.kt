package com.shivam.gamebooster.presentation.games

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.shivam.gamebooster.R
import com.shivam.gamebooster.core.components.AppCard
import com.shivam.gamebooster.core.components.EmptyState
import com.shivam.gamebooster.core.components.ErrorState
import com.shivam.gamebooster.core.components.GradientButton
import com.shivam.gamebooster.core.components.IconTile
import com.shivam.gamebooster.core.components.LoadingState
import com.shivam.gamebooster.core.components.ScreenScaffold
import com.shivam.gamebooster.core.components.SectionTitle
import com.shivam.gamebooster.core.di.AppContainer
import com.shivam.gamebooster.core.icons.AppIcons
import com.shivam.gamebooster.core.theme.AccentCyan
import com.shivam.gamebooster.core.theme.Amber
import com.shivam.gamebooster.core.theme.Card
import com.shivam.gamebooster.core.theme.CardAlt
import com.shivam.gamebooster.core.theme.Danger
import com.shivam.gamebooster.core.theme.PrimaryGreen
import com.shivam.gamebooster.core.theme.Purple
import com.shivam.gamebooster.core.theme.TextMain
import com.shivam.gamebooster.core.theme.TextMuted
import com.shivam.gamebooster.core.util.Permissions
import com.shivam.gamebooster.data.UsageStatsHelper
import com.shivam.gamebooster.domain.model.DeviceSnapshot
import com.shivam.gamebooster.domain.model.GameApp
import com.shivam.gamebooster.domain.model.GameProfile
import com.shivam.gamebooster.domain.model.UserPrefs
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ---------------------------------------------------------------- Games list

private data class GamesState(
    val loading: Boolean = true,
    val detected: List<GameApp> = emptyList(),
    val launchable: List<GameApp> = emptyList(),
    val prefs: UserPrefs = UserPrefs(),
    val error: String? = null
)

private class GamesViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(GamesState())
    val state: StateFlow<GamesState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            container.prefs.prefs.collect { prefs ->
                _state.update { it.copy(prefs = prefs) }
            }
        }
        load()
    }

    fun load() {
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            try {
                val (detected, launchable) = withContext(Dispatchers.IO) {
                    container.games.detectedGames() to container.games.launchableApps()
                }
                _state.update { it.copy(loading = false, detected = detected, launchable = launchable) }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = "Could not load your installed apps.") }
            }
        }
    }

    fun addToSelected(packageName: String) {
        viewModelScope.launch {
            container.prefs.setSelectedGames(_state.value.prefs.selectedGamePackages + packageName)
        }
    }
}

@Composable
fun GamesScreen(container: AppContainer, onOpenGame: (String) -> Unit) {
    val viewModel: GamesViewModel = viewModel(
        factory = viewModelFactory { initializer { GamesViewModel(container) } }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }

    val trimmed = query.trim().lowercase()
    fun matches(game: GameApp): Boolean =
        trimmed.isEmpty() || trimmed in game.name.lowercase() || trimmed in game.packageName.lowercase()

    val detected = state.detected.filter(::matches)
    val detectedPackages = state.detected.map { it.packageName }.toSet()
    val otherApps = state.launchable.filter { it.packageName !in detectedPackages && matches(it) }

    ScreenScaffold(title = "Games") {
        Column(
            Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search games and apps", color = TextMuted) },
                leadingIcon = {
                    Icon(AppIcons.Search, contentDescription = null, tint = TextMuted)
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(AppIcons.Close, contentDescription = "Clear search", tint = TextMuted)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PrimaryGreen,
                    unfocusedBorderColor = Color(0xFF22303F),
                    focusedContainerColor = Card,
                    unfocusedContainerColor = Card,
                    cursorColor = PrimaryGreen,
                    focusedTextColor = TextMain,
                    unfocusedTextColor = TextMain
                )
            )
            Spacer(Modifier.height(8.dp))

            when {
                state.loading -> LoadingState("Scanning installed games...")
                state.error != null -> ErrorState(state.error!!) { viewModel.load() }
                detected.isEmpty() && otherApps.isEmpty() -> EmptyState(
                    title = if (trimmed.isEmpty()) "No games found" else "Nothing matches \"$query\"",
                    subtitle = if (trimmed.isEmpty()) {
                        "Install a game and it will appear here automatically."
                    } else {
                        "Try a different name, or clear the search."
                    },
                    lottieRaw = R.raw.anim_empty_state,
                    actionText = if (trimmed.isEmpty()) null else "Clear search",
                    onAction = { query = "" }
                )
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (detected.isNotEmpty()) {
                        item(key = "header_detected") {
                            SectionTitle("Detected games (${detected.size})")
                        }
                        items(detected, key = { "detected_" + it.packageName }) { game ->
                            val profile = state.prefs.gameProfiles[game.packageName] ?: game.profile
                            val isSelected = game.packageName in state.prefs.selectedGamePackages
                            AppCard(
                                Modifier.fillMaxWidth(),
                                onClick = { onOpenGame(game.packageName) }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    GameEmblem(game, size = 54)
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            game.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            game.packageName,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(5.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Badge(profileLabel(profile), profileTint(profile))
                                            if (isSelected) Badge("In your games", PrimaryGreen)
                                        }
                                    }
                                    Icon(
                                        AppIcons.Play,
                                        contentDescription = "Open ${game.name}",
                                        tint = TextMuted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    } else if (trimmed.isEmpty()) {
                        item(key = "no_detected") {
                            AppCard(Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconTile(AppIcons.Gamepad, AccentCyan, 44)
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text("No known games detected", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "Add any installed app below and boost it like a game.",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (otherApps.isNotEmpty()) {
                        item(key = "header_apps") {
                            Column {
                                SectionTitle("Add from installed apps (${otherApps.size})")
                                Text(
                                    "Tap + to add an app to Your Games on Home.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Spacer(Modifier.height(2.dp))
                            }
                        }
                        items(otherApps, key = { "app_" + it.packageName }) { app ->
                            val isSelected = app.packageName in state.prefs.selectedGamePackages
                            AppCard(
                                Modifier.fillMaxWidth(),
                                onClick = { onOpenGame(app.packageName) }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    GameEmblem(app, size = 48)
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            app.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            app.packageName,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (isSelected) {
                                        Row(
                                            Modifier
                                                .clip(RoundedCornerShape(20.dp))
                                                .background(PrimaryGreen.copy(alpha = 0.16f))
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                AppIcons.Check,
                                                contentDescription = null,
                                                tint = PrimaryGreen,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                "Added",
                                                color = PrimaryGreen,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    } else {
                                        IconButton(
                                            onClick = { viewModel.addToSelected(app.packageName) },
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(PrimaryGreen.copy(alpha = 0.16f))
                                        ) {
                                            Icon(
                                                AppIcons.Plus,
                                                contentDescription = "Add ${app.name} to your games",
                                                tint = PrimaryGreen
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Badge(text: String, tint: Color) {
    Text(
        text,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        color = tint,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(tint.copy(alpha = 0.15f))
            .padding(horizontal = 7.dp, vertical = 2.dp),
        maxLines = 1
    )
}

// ---------------------------------------------------------------- Game detail

@Composable
fun GameDetailScreen(
    container: AppContainer,
    packageName: String,
    onBack: () -> Unit,
    onBoost: (String) -> Unit
) {
    val context = LocalContext.current
    val prefs by container.prefs.prefs.collectAsStateWithLifecycle(initialValue = null)
    val snapshot = remember { container.device.snapshot() }
    val gameName = remember(packageName) { container.games.appName(packageName) }
    val installed = remember(packageName) { container.games.isInstalled(packageName) }
    val scope = rememberCoroutineScope()

    var profileOverride by remember(packageName) { mutableStateOf<GameProfile?>(null) }
    val profile = profileOverride ?: prefs?.gameProfiles?.get(packageName) ?: GameProfile.COMPETITIVE

    var refreshTick by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val usageGranted = remember(refreshTick) { Permissions.hasUsageAccess(context) }
    var playTimeMs by remember(packageName) { mutableStateOf<Long?>(null) }
    LaunchedEffect(packageName, usageGranted, refreshTick) {
        playTimeMs = if (usageGranted) {
            withContext(Dispatchers.IO) { UsageStatsHelper.playTimeTodayMs(context, packageName) }
        } else {
            null
        }
    }

    var launchError by remember(packageName) { mutableStateOf<String?>(null) }

    fun launchGame() {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
        if (intent == null) {
            launchError = "Could not open $gameName. It may have been uninstalled."
            return
        }
        launchError = null
        runCatching {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure {
            launchError = "Could not open $gameName. It may have been uninstalled."
        }
    }

    ScreenScaffold(title = gameName, onBack = onBack) {
        Column(
            Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AppCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GameEmblem(GameApp(packageName, gameName), size = 72)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(gameName, style = MaterialTheme.typography.headlineMedium)
                        Text(
                            packageName,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Badge(
                                if (installed) "Installed" else "Not installed",
                                if (installed) PrimaryGreen else Danger
                            )
                            Badge(profileLabel(profile), profileTint(profile))
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(AppIcons.Timer, AccentCyan, 40)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Play time today", style = MaterialTheme.typography.titleMedium)
                        Text(
                            when {
                                !usageGranted -> "Allow usage access to see real play time."
                                playTimeMs == null -> "Checking..."
                                playTimeMs == 0L -> "No play time recorded in the last 24 hours."
                                else -> formatDuration(playTimeMs!!) + " in the last 24 hours"
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (!usageGranted) {
                        TextButton(onClick = {
                            runCatching { context.startActivity(Permissions.usageIntent()) }
                        }) {
                            Text("Allow", color = PrimaryGreen, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (!installed) {
                AppCard(
                    Modifier
                        .fillMaxWidth()
                        .border(1.dp, Danger, RoundedCornerShape(18.dp))
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconTile(AppIcons.Flame, Danger, 44)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Game not installed", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "This game does not look installed on your phone, so Boost and Launch are disabled.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            SectionTitle("Boost profile")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GameProfile.entries.forEach { item ->
                    FilterChip(
                        selected = item == profile,
                        onClick = {
                            profileOverride = item
                            scope.launch { container.prefs.setGameProfile(packageName, item) }
                        },
                        label = { Text(profileLabel(item)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimaryGreen,
                            selectedLabelColor = Color(0xFF04140A),
                            containerColor = CardAlt,
                            labelColor = TextMain
                        )
                    )
                }
            }
            Text(profileDescription(profile), style = MaterialTheme.typography.bodyMedium, color = TextMuted)

            SectionTitle("Best settings for your phone")
            AppCard(Modifier.fillMaxWidth()) {
                Text(
                    "Suggested starting point for ${snapshot.model.ifBlank { "your phone" }} " +
                        "(${ramLabel(snapshot)}, ${snapshot.refreshRateHz.roundToInt()} Hz). " +
                        "Setting names differ per game — if FPS drops, lower shadows first.",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(10.dp))
                settingsAdvice(snapshot, profile).forEach { (label, value) ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextMuted, modifier = Modifier.weight(1f))
                        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (launchError != null) {
                Text(launchError!!, color = Danger, style = MaterialTheme.typography.bodyMedium)
            }

            GradientButton(
                text = "Boost & launch",
                onClick = { onBoost(packageName) },
                modifier = Modifier.fillMaxWidth(),
                enabled = installed,
                icon = AppIcons.Bolt
            )
            OutlinedButton(
                onClick = { launchGame() },
                modifier = Modifier.fillMaxWidth(),
                enabled = installed,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(AppIcons.Play, contentDescription = null, tint = PrimaryGreen, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(8.dp))
                Text("Launch game", color = TextMain, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

private fun ramLabel(snapshot: DeviceSnapshot): String =
    if (snapshot.totalRamMb > 0) "${(snapshot.totalRamMb / 1024f).roundToInt()} GB RAM" else "RAM unknown"

private fun settingsAdvice(snapshot: DeviceSnapshot, profile: GameProfile): List<Pair<String, String>> {
    val ramGb = snapshot.totalRamMb / 1024f
    val refresh = snapshot.refreshRateHz.roundToInt()
    val fpsCap = when {
        refresh >= 120 -> "Highest FPS option (up to $refresh)"
        refresh >= 90 -> "90 FPS if offered"
        else -> "60 FPS"
    }
    val base = when {
        ramGb >= 12f -> listOf(
            "Graphics" to "Ultra / High",
            "Frame rate" to fpsCap,
            "Shadows" to "High",
            "Anti-aliasing" to "On",
            "Effects" to "High"
        )
        ramGb >= 8f -> listOf(
            "Graphics" to "High",
            "Frame rate" to fpsCap,
            "Shadows" to "Medium",
            "Anti-aliasing" to "On",
            "Effects" to "Medium"
        )
        ramGb >= 6f -> listOf(
            "Graphics" to "Medium / High",
            "Frame rate" to if (refresh >= 90) "90 FPS if offered, else 60" else "60 FPS",
            "Shadows" to "Low / Medium",
            "Anti-aliasing" to "Off or 2x",
            "Effects" to "Medium"
        )
        ramGb >= 4f -> listOf(
            "Graphics" to "Medium (Smooth)",
            "Frame rate" to "60 FPS",
            "Shadows" to "Low",
            "Anti-aliasing" to "Off",
            "Effects" to "Low"
        )
        else -> listOf(
            "Graphics" to "Low (Smooth)",
            "Frame rate" to "30–60 FPS, pick stable",
            "Shadows" to "Off / Low",
            "Anti-aliasing" to "Off",
            "Effects" to "Low"
        )
    }
    val profileTip = when (profile) {
        GameProfile.COMPETITIVE -> "Focus" to "DND on, brightness high"
        GameProfile.BALANCED -> "Focus" to "DND on, brightness medium"
        GameProfile.BATTERY_SAVER -> "Focus" to "Brightness low, cap FPS at 60"
    }
    return base + profileTip
}

private fun formatDuration(ms: Long): String {
    val totalMinutes = ms / 60000
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
        hours > 0 -> "${hours}h"
        minutes > 0 -> "${minutes}m"
        else -> "Under a minute"
    }
}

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

private fun profileDescription(profile: GameProfile): String = when (profile) {
    GameProfile.COMPETITIVE -> "Maximum readiness: DND, bright screen and the highest stable settings for ranked."
    GameProfile.BALANCED -> "Smooth play with less heat — good for long sessions and casual modes."
    GameProfile.BATTERY_SAVER -> "Lower brightness and frame rate targets so your battery lasts more matches."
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
