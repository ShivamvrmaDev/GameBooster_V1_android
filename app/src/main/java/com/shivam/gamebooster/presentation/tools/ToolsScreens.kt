package com.shivam.gamebooster.presentation.tools

import android.content.Context
import android.content.Intent
import android.widget.Toast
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shivam.gamebooster.R
import com.shivam.gamebooster.core.components.AppCard
import com.shivam.gamebooster.core.components.EmptyState
import com.shivam.gamebooster.core.components.ErrorState
import com.shivam.gamebooster.core.components.GradientButton
import com.shivam.gamebooster.core.components.IconTile
import com.shivam.gamebooster.core.components.LoadingState
import com.shivam.gamebooster.core.components.LottieView
import com.shivam.gamebooster.core.components.ScreenScaffold
import com.shivam.gamebooster.core.components.SectionTitle
import com.shivam.gamebooster.core.components.StatChip
import com.shivam.gamebooster.core.components.ToggleRow
import com.shivam.gamebooster.core.di.AppContainer
import com.shivam.gamebooster.core.icons.AppIcons
import com.shivam.gamebooster.core.theme.AccentCyan
import com.shivam.gamebooster.core.theme.Amber
import com.shivam.gamebooster.core.theme.Card
import com.shivam.gamebooster.core.theme.CardAlt
import com.shivam.gamebooster.core.theme.Danger
import com.shivam.gamebooster.core.theme.Rajdhani
import com.shivam.gamebooster.core.theme.PrimaryGreen
import com.shivam.gamebooster.core.theme.Purple
import com.shivam.gamebooster.core.theme.TextMain
import com.shivam.gamebooster.core.theme.TextMuted
import com.shivam.gamebooster.domain.model.FingerStyle
import com.shivam.gamebooster.domain.model.PingResult
import com.shivam.gamebooster.domain.model.PlayStyle
import com.shivam.gamebooster.domain.model.SensitivityProfile
import com.shivam.gamebooster.domain.usecase.SensitivityGenerator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.launch

private fun toolsToast(context: Context, message: String) {
    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
}

private fun fingerLabel(style: FingerStyle): String = when (style) {
    FingerStyle.TWO -> "2 finger"
    FingerStyle.THREE -> "3 finger"
    FingerStyle.FOUR -> "4 finger"
    FingerStyle.CLAW -> "Claw"
}

private fun playLabel(style: PlayStyle): String = when (style) {
    PlayStyle.RUSH -> "Rush"
    PlayStyle.BALANCED -> "Balanced"
    PlayStyle.SNIPER -> "Sniper"
}

private fun profileText(p: SensitivityProfile): String = buildString {
    appendLine("My ${p.gameName} sensitivity")
    appendLine("Camera: ${p.camera}")
    appendLine("ADS: ${p.ads}")
    appendLine("Gyro: ${if (p.gyroOn) p.gyro.toString() else "Off"}")
    append("${fingerLabel(p.fingerStyle)} - ${playLabel(p.playStyle)} style")
}

@Composable
private fun ChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) PrimaryGreen else CardAlt)
            .border(1.dp, if (selected) PrimaryGreen else Color(0xFF22303F), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp)
    ) {
        Text(
            label,
            color = if (selected) Color(0xFF04140A) else TextMain,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) { content() }
}

// ---------------------------------------------------------------------------
// Tools hub
// ---------------------------------------------------------------------------

private data class ToolItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val onClick: () -> Unit
)

@Composable
fun ToolsScreen(
    container: AppContainer,
    onSensitivity: () -> Unit,
    onPing: () -> Unit,
    onName: () -> Unit,
    onAim: () -> Unit,
    onHud: () -> Unit,
    onCrosshair: () -> Unit,
    onStats: () -> Unit,
    onScore: () -> Unit,
    onFocus: () -> Unit
) {
    // container is part of the fixed signature; the hub itself only navigates.
    @Suppress("UNUSED_EXPRESSION") container
    val tools = listOf(
        ToolItem("Sensitivity", "Settings for your game and fingers", AppIcons.Sliders, Purple, onSensitivity),
        ToolItem("Ping Test", "Check your real network ping", AppIcons.Wifi, AccentCyan, onPing),
        ToolItem("Stylish Name", "Cool names and symbols to copy", AppIcons.Crown, Amber, onName),
        ToolItem("Aim Trainer", "Reaction and tap practice", AppIcons.Target, Danger, onAim),
        ToolItem("HUD Overlay", "FPS info over your game", AppIcons.Eye, AccentCyan, onHud),
        ToolItem("Crosshair", "A centre dot over your game", AppIcons.Crosshair, PrimaryGreen, onCrosshair),
        ToolItem("Focus Mode", "No calls or alerts while playing", AppIcons.Moon, Purple, onFocus),
        ToolItem("Session Stats", "Your past gaming sessions", AppIcons.Chart, AccentCyan, onStats),
        ToolItem("Gaming Score", "How strong is your phone?", AppIcons.Trophy, Amber, onScore)
    )
    ScreenScaffold(title = "Tools") {
        Text(
            "Small tools that help you play better. Pick one to start.",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(12.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(
                tools,
                span = { index, _ -> if (index == tools.lastIndex) GridItemSpan(2) else GridItemSpan(1) }
            ) { _, tool ->
                AppCard(modifier = Modifier.fillMaxWidth(), onClick = tool.onClick) {
                    IconTile(tool.icon, tool.tint, 48)
                    Spacer(Modifier.height(12.dp))
                    Text(tool.title, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(tool.subtitle, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Sensitivity
// ---------------------------------------------------------------------------

@Composable
fun SensitivityScreen(container: AppContainer, onBack: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val prefs by container.prefs.prefs.collectAsState(initial = null)
    val saved by container.prefs.sensitivityProfiles.collectAsState(initial = null)
    val snapshot = remember { container.device.snapshot() }

    val games = listOf("BGMI", "Free Fire", "COD Mobile", "Other")
    var gameChoice by remember { mutableStateOf("BGMI") }
    var customGame by remember { mutableStateOf("") }
    var finger by remember { mutableStateOf(FingerStyle.FOUR) }
    var gyroOn by remember { mutableStateOf(true) }
    var playStyle by remember { mutableStateOf(PlayStyle.BALANCED) }
    var result by remember { mutableStateOf<SensitivityProfile?>(null) }
    var showImport by remember { mutableStateOf(false) }

    // Start from the play style saved during setup, once prefs load.
    var defaultsApplied by remember { mutableStateOf(false) }
    LaunchedEffect(prefs) {
        val p = prefs
        if (p != null && !defaultsApplied) {
            finger = p.fingerStyle
            gyroOn = p.gyroOn
            defaultsApplied = true
        }
    }

    fun copyText(text: String, message: String) {
        clipboard.setText(AnnotatedString(text))
        toolsToast(context, message)
    }

    ScreenScaffold(title = "Sensitivity", onBack = onBack) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Text(
                "Get a good starting sensitivity for your game, fingers and phone. " +
                    "Then adjust it a little in the game until it feels right.",
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(8.dp))

            SectionTitle("Your game")
            ChipRow {
                games.forEach { game ->
                    ChoiceChip(game, selected = gameChoice == game) { gameChoice = game }
                }
            }
            if (gameChoice == "Other") {
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = customGame,
                    onValueChange = { customGame = it.take(30) },
                    label = { Text("Game name") },
                    placeholder = { Text("For example: PUBG Mobile") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryGreen,
                        unfocusedBorderColor = Color(0xFF22303F),
                        focusedLabelColor = PrimaryGreen,
                        cursorColor = PrimaryGreen
                    )
                )
            }

            SectionTitle("How many fingers?")
            ChipRow {
                FingerStyle.entries.forEach { style ->
                    ChoiceChip(fingerLabel(style), selected = finger == style) { finger = style }
                }
            }

            SectionTitle("Your play style")
            ChipRow {
                PlayStyle.entries.forEach { style ->
                    ChoiceChip(playLabel(style), selected = playStyle == style) { playStyle = style }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                when (playStyle) {
                    PlayStyle.RUSH -> "Rush: fast camera for close fights."
                    PlayStyle.BALANCED -> "Balanced: good for most players."
                    PlayStyle.SNIPER -> "Sniper: slower, steady aim for long shots."
                },
                style = MaterialTheme.typography.bodySmall
            )

            Spacer(Modifier.height(8.dp))
            AppCard(Modifier.fillMaxWidth()) {
                ToggleRow(
                    icon = AppIcons.Crosshair,
                    title = "Gyro",
                    subtitle = "Move the phone to aim. Turn off if you do not use gyro.",
                    checked = gyroOn,
                    onCheckedChange = { gyroOn = it },
                    tint = AccentCyan
                )
            }
            Spacer(Modifier.height(16.dp))

            GradientButton(
                text = "Generate sensitivity",
                icon = AppIcons.Bolt,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val gameName = if (gameChoice == "Other") {
                        customGame.trim().ifEmpty { "Other game" }
                    } else gameChoice
                    result = SensitivityGenerator.generate(
                        gameName = gameName,
                        finger = finger,
                        gyroOn = gyroOn,
                        playStyle = playStyle,
                        refreshRateHz = snapshot.refreshRateHz,
                        totalRamMb = snapshot.totalRamMb,
                        id = UUID.randomUUID().toString(),
                        createdAt = System.currentTimeMillis()
                    )
                }
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Made for this phone: ${snapshot.refreshRateHz.toInt()} Hz screen" +
                    if (snapshot.totalRamMb > 0) ", ${snapshot.totalRamMb / 1024} GB RAM." else ".",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )

            result?.let { profile ->
                Spacer(Modifier.height(16.dp))
                AppCard(Modifier.fillMaxWidth()) {
                    Text(profile.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${fingerLabel(profile.fingerStyle)} - ${playLabel(profile.playStyle)}" +
                            if (profile.gyroOn) " - Gyro on" else " - Gyro off",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        BigValue("Camera", profile.camera.toString(), PrimaryGreen)
                        BigValue("ADS", profile.ads.toString(), AccentCyan)
                        BigValue(
                            "Gyro",
                            if (profile.gyroOn) profile.gyro.toString() else "Off",
                            Purple
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "This is only a starting point. It does not change any game files. " +
                            "Try it in training mode and change it by 5-10 until your aim feels smooth.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SmallAction("Copy", AppIcons.Copy, Modifier.weight(1f)) {
                            copyText(profileText(profile), "Sensitivity copied")
                        }
                        SmallAction("Save", AppIcons.Check, Modifier.weight(1f)) {
                            scope.launch {
                                val ok = container.prefs.saveSensitivityProfile(profile)
                                toolsToast(
                                    context,
                                    if (ok) "Profile saved"
                                    else "You can save up to 3 profiles. Delete one first."
                                )
                            }
                        }
                        SmallAction("Share code", AppIcons.Share, Modifier.weight(1f)) {
                            val code = SensitivityGenerator.encode(profile)
                            clipboard.setText(AnnotatedString(code))
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "My ${profile.gameName} sensitivity code: $code\n" +
                                        "Open the app, go to Tools > Sensitivity > Import code."
                                )
                            }
                            try {
                                context.startActivity(Intent.createChooser(send, "Share code"))
                                toolsToast(context, "Code also copied")
                            } catch (e: Exception) {
                                toolsToast(context, "Code copied: $code")
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            GradientButton(
                text = "Import code from a friend",
                icon = AppIcons.Plus,
                modifier = Modifier.fillMaxWidth(),
                onClick = { showImport = true }
            )

            SectionTitle("Saved profiles (up to 3)")
            val profiles = saved
            when {
                profiles == null -> LoadingState("Loading saved profiles...")
                profiles.isEmpty() -> Text(
                    "No saved profiles yet. Generate one above and tap Save.",
                    style = MaterialTheme.typography.bodySmall
                )
                else -> profiles.forEach { profile ->
                    AppCard(Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconTile(AppIcons.Sliders, Purple, 40)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(profile.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Camera ${profile.camera} - ADS ${profile.ads} - " +
                                        "Gyro ${if (profile.gyroOn) profile.gyro.toString() else "Off"}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    "${fingerLabel(profile.fingerStyle)} - ${playLabel(profile.playStyle)}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            IconButton(onClick = {
                                scope.launch {
                                    container.prefs.deleteSensitivityProfile(profile.id)
                                    toolsToast(context, "Profile deleted")
                                }
                            }) {
                                Icon(AppIcons.Close, contentDescription = "Delete profile", tint = Danger)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SmallAction("Apply", AppIcons.Check, Modifier.weight(1f)) {
                                result = profile
                                finger = profile.fingerStyle
                                gyroOn = profile.gyroOn
                                playStyle = profile.playStyle
                                if (profile.gameName in games) {
                                    gameChoice = profile.gameName
                                } else {
                                    gameChoice = "Other"
                                    customGame = profile.gameName
                                }
                                toolsToast(context, "Profile loaded above")
                            }
                            SmallAction("Copy", AppIcons.Copy, Modifier.weight(1f)) {
                                copyText(profileText(profile), "Sensitivity copied")
                            }
                            SmallAction("Copy code", AppIcons.Share, Modifier.weight(1f)) {
                                copyText(SensitivityGenerator.encode(profile), "Code copied")
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showImport) {
        var code by remember { mutableStateOf("") }
        var importError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showImport = false },
            containerColor = Card,
            title = { Text("Import code", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column {
                    Text(
                        "Paste a code shared from this app. It starts with GB1-",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it; importError = null },
                        label = { Text("Code") },
                        placeholder = { Text("GB1-...") },
                        singleLine = false,
                        modifier = Modifier.fillMaxWidth(),
                        isError = importError != null,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryGreen,
                            unfocusedBorderColor = Color(0xFF22303F),
                            focusedLabelColor = PrimaryGreen,
                            cursorColor = PrimaryGreen,
                            errorBorderColor = Danger
                        )
                    )
                    importError?.let { error ->
                        Spacer(Modifier.height(8.dp))
                        Text(error, color = Danger, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val decoded = SensitivityGenerator.decode(
                        code = code,
                        id = UUID.randomUUID().toString(),
                        createdAt = System.currentTimeMillis()
                    )
                    if (decoded == null) {
                        importError = "This code is not valid. Check it and try again."
                    } else {
                        result = decoded
                        showImport = false
                        toolsToast(context, "Profile imported. Tap Save to keep it.")
                    }
                }) { Text("Import") }
            },
            dismissButton = {
                TextButton(onClick = { showImport = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun BigValue(label: String, value: String, tint: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            value,
            fontFamily = Rajdhani,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 34.sp,
            color = tint
        )
        Text(label, fontSize = 11.sp, color = TextMuted, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SmallAction(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CardAlt)
            .border(1.dp, Color(0xFF22303F), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = PrimaryGreen, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextMain)
        }
    }
}

// ---------------------------------------------------------------------------
// Ping test
// ---------------------------------------------------------------------------

@Composable
fun PingScreen(container: AppContainer, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val history by container.prefs.pingHistory.collectAsState(initial = null)
    val snapshot = remember { container.device.snapshot() }

    var running by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<PingResult?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    // Show the most recent saved result until a new test runs.
    val shown = result ?: history?.firstOrNull()

    fun runTest() {
        if (running) return
        running = true
        error = null
        scope.launch {
            try {
                val measured = container.ping.measure(8)
                result = measured
                container.prefs.addPingResult(measured)
                if (measured.avgMs <= 0 || measured.packetLossPercent >= 100) {
                    error = "No connection found. Check your internet and try again."
                }
            } catch (e: Exception) {
                error = "Ping test failed. Check your internet and try again."
            } finally {
                running = false
            }
        }
    }

    ScreenScaffold(title = "Ping Test", onBack = onBack) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Text(
                "Ping is how fast your phone talks to the game server. Lower is better.",
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(16.dp))

            AppCard(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (running) {
                        LottieView(R.raw.anim_boosting_pulse, Modifier.size(150.dp), iterations = Int.MAX_VALUE)
                        Text("Testing your connection...", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                    } else {
                        val avg = shown?.avgMs ?: -1
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                if (avg > 0) avg.toString() else "--",
                                fontFamily = Rajdhani,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 64.sp,
                                color = when {
                                    avg <= 0 -> TextMuted
                                    avg <= 80 -> PrimaryGreen
                                    avg <= 130 -> Amber
                                    else -> Danger
                                }
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "ms",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = TextMuted,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )
                        }
                        Text(
                            shown?.verdict ?: "Tap Run test to check your ping",
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Network: ${shown?.networkType ?: snapshot.networkType}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))

            GradientButton(
                text = if (running) "Testing..." else "Run test",
                icon = AppIcons.Wifi,
                enabled = !running,
                modifier = Modifier.fillMaxWidth(),
                onClick = { runTest() }
            )

            error?.let { message ->
                if (!running) {
                    Spacer(Modifier.height(8.dp))
                    ErrorState(message = message, onRetry = { runTest() })
                }
            }

            if (shown != null && shown.avgMs > 0 && !running) {
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatChip(AppIcons.Gauge, "JITTER", "${shown.jitterMs} ms", AccentCyan, Modifier.weight(1f))
                    StatChip(AppIcons.Flame, "PACKET LOSS", "${shown.packetLossPercent}%", if (shown.packetLossPercent > 0) Amber else PrimaryGreen, Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatChip(AppIcons.Bolt, "BEST (MIN)", "${shown.minMs} ms", PrimaryGreen, Modifier.weight(1f))
                    StatChip(AppIcons.Timer, "WORST (MAX)", "${shown.maxMs} ms", Danger, Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Jitter means ping going up and down. High jitter or packet loss causes lag, " +
                        "even if average ping looks fine.",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(Modifier.height(16.dp))
            AppCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(AppIcons.Wifi, AccentCyan, 40)
                    Spacer(Modifier.width(12.dp))
                    Text("Wi-Fi or mobile data?", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "Neither is always better. Test both and use the one with lower ping and less jitter.\n\n" +
                        "Wi-Fi is often faster, but weak signal or many people on it can cause spikes. " +
                        "Sit closer to the router for ranked.\n\n" +
                        "Mobile data can be steadier, but ping may be higher in crowded areas. " +
                        "If ping jumps a lot, try the other network before your match.",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            SectionTitle("Past tests")
            val past = history
            when {
                past == null -> LoadingState("Loading past tests...")
                past.isEmpty() -> EmptyState(
                    title = "No tests yet",
                    subtitle = "Run your first ping test and it will be saved here.",
                    lottieRaw = R.raw.anim_empty_state
                )
                else -> past.forEach { entry ->
                    AppCard(Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconTile(
                                AppIcons.Wifi,
                                when {
                                    entry.avgMs <= 0 -> Danger
                                    entry.avgMs <= 80 -> PrimaryGreen
                                    entry.avgMs <= 130 -> Amber
                                    else -> Danger
                                },
                                40
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (entry.avgMs > 0) "${entry.avgMs} ms - ${entry.verdict}" else "No connection",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    "${entry.networkType} - Jitter ${entry.jitterMs} ms - Loss ${entry.packetLossPercent}%",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Text(
                                SimpleDateFormat("dd MMM\nhh:mm a", Locale.getDefault())
                                    .format(Date(entry.timestamp)),
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.End
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
