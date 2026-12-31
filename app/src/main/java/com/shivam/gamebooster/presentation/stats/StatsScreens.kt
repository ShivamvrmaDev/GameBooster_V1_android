package com.shivam.gamebooster.presentation.stats

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shivam.gamebooster.R
import com.shivam.gamebooster.core.components.AppCard
import com.shivam.gamebooster.core.components.EmptyState
import com.shivam.gamebooster.core.components.GradientButton
import com.shivam.gamebooster.core.components.IconTile
import com.shivam.gamebooster.core.components.LoadingState
import com.shivam.gamebooster.core.components.ScreenScaffold
import com.shivam.gamebooster.core.components.ScoreRing
import com.shivam.gamebooster.core.components.SectionTitle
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
import com.shivam.gamebooster.domain.model.BoostSession
import com.shivam.gamebooster.domain.model.UserPrefs
import com.shivam.gamebooster.domain.usecase.GamingScoreCalculator
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private fun formatMinutes(totalMinutes: Long): String {
    if (totalMinutes <= 0) return "0m"
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
}

private fun formatDateTime(millis: Long): String =
    SimpleDateFormat("d MMM, h:mm a", Locale.getDefault()).format(Date(millis))

@Composable
fun StatsScreen(container: AppContainer, onBack: () -> Unit) {
    val sessions by container.sessions.sessions.collectAsStateWithLifecycle(initialValue = null)
    val prefs by container.prefs.prefs.collectAsStateWithLifecycle(initialValue = UserPrefs())
    val scope = rememberCoroutineScope()

    ScreenScaffold(title = "My Stats", onBack = onBack) {
        val all = sessions
        if (all == null) {
            LoadingState("Loading your sessions...")
            return@ScreenScaffold
        }
        val active = all.firstOrNull { it.endedAt == 0L }
        val finished = all.filter { it.endedAt > 0L }.sortedByDescending { it.startedAt }

        val totalMinutes = finished.sumOf { it.durationMinutes }
        val scored = finished.filter { it.scoreAfter > 0 }
        val avgGain = if (scored.isEmpty()) 0
            else scored.sumOf { it.scoreAfter - it.scoreBefore }.toFloat().div(scored.size).roundToInt()
        val totalBatteryUsed = finished.sumOf { it.batteryUsed }

        LazyColumn(
            Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Spacer(Modifier.height(4.dp)) }

            if (active != null) {
                item {
                    val elapsed = ((System.currentTimeMillis() - active.startedAt) / 60000L).coerceAtLeast(0)
                    AppCard(Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconTile(AppIcons.Bolt, PrimaryGreen, 44)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Playing now", style = MaterialTheme.typography.bodySmall)
                                Text(active.gameName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Started ${formatDateTime(active.startedAt)} · ${formatMinutes(elapsed)} so far",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        GradientButton(
                            text = "End session",
                            onClick = {
                                scope.launch {
                                    val snap = container.device.snapshot()
                                    container.sessions.finishSession(
                                        id = active.id,
                                        endedAt = System.currentTimeMillis(),
                                        batteryEnd = snap.batteryPercent,
                                        peakTempC = snap.batteryTempC
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            icon = AppIcons.Check
                        )
                    }
                }
            }

            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SummaryCard(AppIcons.Gamepad, "Sessions", finished.size.toString(), PrimaryGreen, Modifier.weight(1f))
                    SummaryCard(AppIcons.Timer, "Play time", formatMinutes(totalMinutes), AccentCyan, Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SummaryCard(
                        AppIcons.Chart, "Avg score gain",
                        if (avgGain >= 0) "+$avgGain" else "$avgGain",
                        Purple, Modifier.weight(1f)
                    )
                    SummaryCard(AppIcons.Battery, "Battery used", "$totalBatteryUsed%", Amber, Modifier.weight(1f))
                }
            }

            item {
                SectionTitle("Last 7 days")
                AppCard(Modifier.fillMaxWidth()) {
                    WeeklyChart(finished)
                }
            }

            item {
                SectionTitle("Break reminder")
                AppCard(Modifier.fillMaxWidth()) {
                    Text(
                        "Get a reminder to rest your eyes and hands while playing.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(12.dp))
                    BreakReminderChips(
                        selectedMinutes = prefs.breakReminderMinutes,
                        onSelect = { minutes -> scope.launch { container.prefs.setBreakReminder(minutes) } }
                    )
                }
            }

            item { SectionTitle("Past sessions") }

            if (finished.isEmpty()) {
                item {
                    EmptyState(
                        title = "No sessions yet",
                        subtitle = "Boost a game and play. Your session history will show here.",
                        lottieRaw = R.raw.anim_empty_state
                    )
                }
            } else {
                items(finished, key = { it.id }) { session ->
                    SessionRow(session)
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun SummaryCard(icon: ImageVector, label: String, value: String, tint: Color, modifier: Modifier = Modifier) {
    AppCard(modifier) {
        IconTile(icon, tint, 40)
        Spacer(Modifier.height(10.dp))
        Text(value, fontFamily = Rajdhani, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = TextMain)
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun WeeklyChart(finished: List<BoostSession>) {
    // Minutes played per day for the last 7 days, oldest first.
    val days = remember(finished) {
        val dayFormat = SimpleDateFormat("EEE", Locale.getDefault())
        (6 downTo 0).map { daysAgo ->
            val cal = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, -daysAgo)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val start = cal.timeInMillis
            val end = start + 24L * 60L * 60L * 1000L
            val minutes = finished
                .filter { it.startedAt in start until end }
                .sumOf { it.durationMinutes }
            dayFormat.format(Date(start)) to minutes
        }
    }
    val maxMinutes = (days.maxOfOrNull { it.second } ?: 0L).coerceAtLeast(1L)

    Column {
        Canvas(Modifier.fillMaxWidth().height(140.dp)) {
            val slotWidth = size.width / days.size
            val barWidth = slotWidth * 0.52f
            val topPadding = 8.dp.toPx()
            val usableHeight = size.height - topPadding
            days.forEachIndexed { index, (_, minutes) ->
                val fraction = minutes.toFloat() / maxMinutes.toFloat()
                val barHeight = (usableHeight * fraction).coerceAtLeast(if (minutes > 0) 6.dp.toPx() else 3.dp.toPx())
                val left = slotWidth * index + (slotWidth - barWidth) / 2f
                val top = size.height - barHeight
                drawRoundRect(
                    brush = if (minutes > 0) {
                        Brush.verticalGradient(listOf(PrimaryGreen, AccentCyan), startY = top, endY = size.height)
                    } else {
                        Brush.verticalGradient(listOf(CardAlt, CardAlt), startY = top, endY = size.height)
                    },
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth()) {
            days.forEach { (label, minutes) ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        if (minutes > 0) formatMinutes(minutes) else "0m",
                        fontSize = 10.sp, color = TextMuted, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(label, fontSize = 11.sp, color = TextMain, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun BreakReminderChips(selectedMinutes: Int, onSelect: (Int) -> Unit) {
    val options = listOf(30 to "30 min", 60 to "60 min", 90 to "90 min", 0 to "Off")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (minutes, label) ->
            val selected = minutes == selectedMinutes
            Box(
                Modifier.weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) PrimaryGreen else CardAlt)
                    .border(
                        1.dp,
                        if (selected) PrimaryGreen else Color(0xFF22303F),
                        RoundedCornerShape(12.dp)
                    )
                    .clickable { onSelect(minutes) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    color = if (selected) Color(0xFF04140A) else TextMain,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
private fun SessionRow(session: BoostSession) {
    AppCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(AppIcons.Gamepad, AccentCyan, 44)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(session.gameName, style = MaterialTheme.typography.titleMedium)
                Text(formatDateTime(session.startedAt), style = MaterialTheme.typography.bodySmall)
            }
            if (session.scoreAfter > 0) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        "${session.scoreBefore} → ${session.scoreAfter}",
                        fontFamily = Rajdhani, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                        color = if (session.scoreAfter >= session.scoreBefore) PrimaryGreen else Danger
                    )
                    Text("Ready Score", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SessionStat(AppIcons.Timer, formatMinutes(session.durationMinutes), Modifier.weight(1f))
            SessionStat(AppIcons.Battery, "-${session.batteryUsed}%", Modifier.weight(1f))
            SessionStat(
                AppIcons.Flame,
                if (session.peakTempC >= 0f) "%.0f°C".format(session.peakTempC) else "—",
                Modifier.weight(1f)
            )
            SessionStat(
                AppIcons.Wifi,
                if (session.avgPingMs >= 0) "${session.avgPingMs} ms" else "—",
                Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SessionStat(icon: ImageVector, value: String, modifier: Modifier = Modifier) {
    Row(
        modifier.clip(RoundedCornerShape(10.dp)).background(CardAlt)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        androidx.compose.material3.Icon(icon, contentDescription = null, tint = TextMuted, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(5.dp))
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextMain)
    }
}

@Composable
fun GamingScoreScreen(container: AppContainer, onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs by container.prefs.prefs.collectAsStateWithLifecycle(initialValue = UserPrefs())
    val scope = rememberCoroutineScope()
    val snapshot = remember { container.device.snapshot() }
    var pingOverride by remember { mutableStateOf<Int?>(null) }
    var testingPing by remember { mutableStateOf(false) }

    val pingMs = pingOverride ?: prefs.lastPingMs
    val result = GamingScoreCalculator.calculate(snapshot, pingMs)

    ScreenScaffold(title = "Gaming Score", onBack = onBack) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(Modifier.height(4.dp))

            AppCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    ScoreRing(
                        score = (result.scoreOutOf10 * 10).roundToInt(),
                        size = 168,
                        label = "Gaming Score"
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "${"%.1f".format(result.scoreOutOf10)} / 10",
                        fontFamily = Rajdhani, fontWeight = FontWeight.ExtraBold,
                        fontSize = 26.sp, color = PrimaryGreen
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(result.verdict, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                    Text(
                        "Based on your phone hardware and last ping test.",
                        style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center
                    )
                }
            }

            SectionTitle("Score breakdown")
            AppCard(Modifier.fillMaxWidth()) {
                result.breakdown.entries.forEachIndexed { index, (label, value) ->
                    if (index > 0) Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Text(
                            "%.1f".format(value),
                            fontFamily = Rajdhani, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                            color = when {
                                value >= 8f -> PrimaryGreen
                                value >= 6f -> AccentCyan
                                value >= 4.5f -> Amber
                                else -> Danger
                            }
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Box(
                        Modifier.fillMaxWidth().height(8.dp)
                            .clip(RoundedCornerShape(4.dp)).background(CardAlt)
                    ) {
                        Box(
                            Modifier.fillMaxWidth((value / 10f).coerceIn(0f, 1f)).height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Brush.horizontalGradient(listOf(PrimaryGreen, AccentCyan)))
                        )
                    }
                }
            }

            SectionTitle("Your phone")
            AppCard(Modifier.fillMaxWidth()) {
                val model = listOf(snapshot.manufacturer, snapshot.model)
                    .filter { it.isNotBlank() }.joinToString(" ").ifBlank { "Unknown phone" }
                SpecRow(AppIcons.User, "Model", model)
                SpecRow(AppIcons.Chip, "Processor", snapshot.soc.ifBlank { "Unknown" })
                SpecRow(
                    AppIcons.Gauge, "RAM",
                    if (snapshot.totalRamMb > 0) "%.1f GB".format(snapshot.totalRamMb / 1024f) else "Unknown"
                )
                SpecRow(AppIcons.Eye, "Display", "${snapshot.refreshRateHz.roundToInt()} Hz")
                SpecRow(
                    AppIcons.Storage, "Storage",
                    "%.0f GB free of %.0f GB".format(snapshot.storageFreeGb, snapshot.storageTotalGb)
                )
                SpecRow(AppIcons.Gear, "Android", snapshot.androidVersion.ifBlank { "Unknown" }, last = true)
            }

            AppCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(AppIcons.Wifi, AccentCyan, 40)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Network ping", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (pingMs >= 0) "Last test: $pingMs ms" else "Not tested yet. Test now for a better score.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (testingPing) {
                        CircularProgressIndicator(color = PrimaryGreen, modifier = Modifier.size(22.dp))
                    }
                }
                Spacer(Modifier.height(12.dp))
                GradientButton(
                    text = if (testingPing) "Testing..." else "Re-test ping",
                    onClick = {
                        testingPing = true
                        scope.launch {
                            val ping = runCatching { container.ping.measure(4) }.getOrNull()
                            if (ping != null && ping.avgMs > 0) {
                                pingOverride = ping.avgMs
                                container.prefs.setLastPing(ping.avgMs)
                            }
                            testingPing = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !testingPing,
                    icon = AppIcons.Refresh
                )
            }

            GradientButton(
                text = "Share my score",
                onClick = {
                    val shareText = "My phone's Gaming Score is ${"%.1f".format(result.scoreOutOf10)}/10 " +
                        "(${result.verdict}). Checked with Game Booster."
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    runCatching { context.startActivity(Intent.createChooser(intent, "Share score")) }
                },
                modifier = Modifier.fillMaxWidth(),
                icon = AppIcons.Share
            )

            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun SpecRow(icon: ImageVector, label: String, value: String, last: Boolean = false) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconTile(icon, PrimaryGreen, 36)
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextMuted, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
    if (!last) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF22303F)))
    }
}
