package com.shivam.gamebooster.presentation.overlay

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shivam.gamebooster.core.components.AppCard
import com.shivam.gamebooster.core.components.GradientButton
import com.shivam.gamebooster.core.components.IconTile
import com.shivam.gamebooster.core.components.LoadingState
import com.shivam.gamebooster.core.components.ScreenScaffold
import com.shivam.gamebooster.core.components.SectionTitle
import com.shivam.gamebooster.core.components.ToggleRow
import com.shivam.gamebooster.core.di.AppContainer
import com.shivam.gamebooster.core.icons.AppIcons
import com.shivam.gamebooster.core.theme.AccentCyan
import com.shivam.gamebooster.core.theme.Amber
import com.shivam.gamebooster.core.theme.CardAlt
import com.shivam.gamebooster.core.theme.PrimaryGreen
import com.shivam.gamebooster.core.theme.Purple
import com.shivam.gamebooster.core.theme.TextMain
import com.shivam.gamebooster.core.theme.TextMuted
import com.shivam.gamebooster.core.util.Permissions
import com.shivam.gamebooster.domain.model.CrosshairSettings
import com.shivam.gamebooster.domain.model.CrosshairStyle
import com.shivam.gamebooster.domain.model.HudSettings
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Polls (running, canOverlay) while the screen is visible. Overlay permission
 * is granted in system Settings and service state lives in a static flag, so
 * there is no flow to collect — a light poll keeps the UI truthful.
 */
@Composable
private fun rememberOverlayState(isRunning: () -> Boolean): Pair<Boolean, Boolean> {
    val context = LocalContext.current
    var state by remember { mutableStateOf(isRunning() to Permissions.canOverlay(context)) }
    LaunchedEffect(Unit) {
        while (true) {
            state = isRunning() to Permissions.canOverlay(context)
            delay(400)
        }
    }
    return state
}

@Composable
private fun OverlayPermissionCard(onOpenSettings: () -> Unit) {
    AppCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(AppIcons.Eye, Amber, 44)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Permission needed", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Android needs your OK to show this on top of your game. " +
                        "Turn on \"Allow display over other apps\" for this app.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        GradientButton(
            text = "Open permission settings",
            onClick = onOpenSettings,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text(valueText, color = PrimaryGreen, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = PrimaryGreen,
                activeTrackColor = PrimaryGreen,
                inactiveTrackColor = CardAlt
            )
        )
    }
}

private fun openOverlaySettings(context: android.content.Context): Boolean = try {
    context.startActivity(Permissions.overlayIntent(context))
    true
} catch (e: Exception) {
    false
}

// ---------------------------------------------------------------------------
// HUD settings
// ---------------------------------------------------------------------------

@Composable
fun HudSettingsScreen(container: AppContainer, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val userPrefs by container.prefs.prefs.collectAsState(initial = null)
    var hud by remember { mutableStateOf<HudSettings?>(null) }
    var saveJob by remember { mutableStateOf<Job?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val (running, canOverlay) = rememberOverlayState { HudOverlayService.isRunning }
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Service runs either way; the notification just may be hidden. */ }

    LaunchedEffect(userPrefs) {
        userPrefs?.let { if (hud == null) hud = it.hud }
    }

    ScreenScaffold(title = "Game HUD", onBack = onBack) {
        val current = hud
        if (current == null) {
            LoadingState("Loading HUD settings...")
            return@ScreenScaffold
        }

        // Local state updates instantly (smooth sliders/preview); saving is
        // debounced slightly. The running service collects prefs live, so
        // changes apply on top of the game without a restart.
        fun update(newSettings: HudSettings, immediate: Boolean = false) {
            hud = newSettings
            saveJob?.cancel()
            saveJob = scope.launch {
                if (!immediate) delay(150)
                container.prefs.setHud(newSettings)
            }
        }

        fun startHud() {
            if (!canOverlay) {
                message = "Allow \"display over other apps\" first, then tap Start HUD."
                if (!openOverlaySettings(context)) {
                    message = "Could not open Settings. Open phone Settings > Apps > " +
                        "Special access > Display over other apps."
                }
                return
            }
            scope.launch {
                saveJob?.cancel()
                val toSave = current.copy(enabled = true)
                hud = toSave
                container.prefs.setHud(toSave)
                val started = HudOverlayService.start(context)
                message = if (started) {
                    "HUD is on. Open your game — it stays on top, and touches pass through it."
                } else {
                    "Android did not allow the HUD to start. Try again from this screen."
                }
                if (started && Build.VERSION.SDK_INT >= 33 &&
                    !Permissions.hasNotificationPermission(context)
                ) {
                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }

        fun stopHud() {
            HudOverlayService.stop(context)
            update(current.copy(enabled = false), immediate = true)
            message = "HUD is off."
        }

        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                "A small bar on top of your game with live phone info. " +
                    "It never blocks your touches.",
                style = MaterialTheme.typography.bodyMedium, color = TextMuted
            )

            if (!canOverlay) {
                OverlayPermissionCard {
                    if (!openOverlaySettings(context)) {
                        message = "Could not open Settings. Open phone Settings > Apps > " +
                            "Special access > Display over other apps."
                    }
                }
            }

            // Live preview (mock values, real toggles/size/opacity/position).
            AppCard(Modifier.fillMaxWidth()) {
                SectionTitle("Preview")
                Box(
                    Modifier.fillMaxWidth().height(150.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF13202E), Color(0xFF0B0F14), Color(0xFF1A1430))
                            )
                        )
                ) {
                    Box(
                        Modifier.align(Alignment.TopStart)
                            .padding(
                                start = (current.positionX / 3).coerceIn(0, 110).dp,
                                top = (current.positionY / 5).coerceIn(0, 86).dp
                            )
                            .alpha(current.opacityPercent.coerceIn(10, 100) / 100f)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xD90B0F14))
                            .border(1.dp, PrimaryGreen.copy(alpha = 0.4f), RoundedCornerShape(999.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            hudPreviewText(current),
                            color = Color(0xFFE8FFF0),
                            fontFamily = FontFamily.Monospace,
                            fontSize = (12f * current.sizePercent.coerceIn(50, 200) / 100f).sp,
                            maxLines = 1
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Preview with sample numbers. The real HUD shows your phone's live values.",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            GradientButton(
                text = if (running) "Stop HUD" else "Start HUD",
                onClick = { if (running) stopHud() else startHud() },
                modifier = Modifier.fillMaxWidth(),
                icon = if (running) AppIcons.Close else AppIcons.Play
            )
            Text(
                when {
                    running -> "HUD is on. You can also stop it from the notification."
                    canOverlay -> "HUD is off."
                    else -> "HUD is off. Permission is still needed."
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (running) PrimaryGreen else TextMuted
            )
            message?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = Amber)
            }

            AppCard(Modifier.fillMaxWidth()) {
                SectionTitle("Show in HUD")
                ToggleRow(
                    AppIcons.Battery, "Battery", "Battery percent left",
                    current.showBattery,
                    { update(current.copy(showBattery = it), immediate = true) }
                )
                ToggleRow(
                    AppIcons.Flame, "Temperature", "Battery temperature in °C",
                    current.showTemp,
                    { update(current.copy(showTemp = it), immediate = true) }, tint = Amber
                )
                ToggleRow(
                    AppIcons.Chip, "RAM in use", "How much RAM the phone is using",
                    current.showRam,
                    { update(current.copy(showRam = it), immediate = true) }, tint = AccentCyan
                )
                ToggleRow(
                    AppIcons.Gauge, "Refresh rate", "Screen refresh rate in Hz (not game FPS)",
                    current.showRefresh,
                    { update(current.copy(showRefresh = it), immediate = true) }, tint = Purple
                )
                ToggleRow(
                    AppIcons.Wifi, "Ping", "Quick connection check every few seconds",
                    current.showPing,
                    { update(current.copy(showPing = it), immediate = true) }, tint = AccentCyan
                )
                ToggleRow(
                    AppIcons.Timer, "Session timer", "Time since you started the HUD",
                    current.showTimer,
                    { update(current.copy(showTimer = it), immediate = true) }, tint = Amber
                )
            }

            AppCard(Modifier.fillMaxWidth()) {
                SectionTitle("Position and look")
                Text(
                    "The HUD cannot be dragged (so it never steals game touches). " +
                        "Move it with these sliders instead.",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(8.dp))
                SliderRow(
                    "Move right", "${current.positionX}",
                    current.positionX.toFloat(), 0f..320f
                ) { update(current.copy(positionX = it.roundToInt())) }
                SliderRow(
                    "Move down", "${current.positionY}",
                    current.positionY.toFloat(), 0f..640f
                ) { update(current.copy(positionY = it.roundToInt())) }
                SliderRow(
                    "Size", "${current.sizePercent}%",
                    current.sizePercent.toFloat(), 70f..150f
                ) { update(current.copy(sizePercent = it.roundToInt())) }
                SliderRow(
                    "Opacity", "${current.opacityPercent}%",
                    current.opacityPercent.toFloat(), 30f..100f
                ) { update(current.copy(opacityPercent = it.roundToInt())) }
            }

            AppCard(Modifier.fillMaxWidth()) {
                SectionTitle("Good to know")
                Text(
                    "• Refresh rate is your screen's rate, not the game's FPS.\n" +
                        "• Ping checks a public server, not your game server, so in-game ping can differ.\n" +
                        "• The HUD uses a little battery while it is on. Stop it after your session.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun hudPreviewText(s: HudSettings): String {
    val parts = mutableListOf<String>()
    if (s.showBattery) parts += "BAT 82%"
    if (s.showTemp) parts += "36°C"
    if (s.showRam) parts += "RAM 61%"
    if (s.showRefresh) parts += "120Hz"
    if (s.showPing) parts += "24ms"
    if (s.showTimer) parts += "12:34"
    return if (parts.isEmpty()) "HUD" else parts.joinToString("  ·  ")
}

// ---------------------------------------------------------------------------
// Crosshair settings
// ---------------------------------------------------------------------------

private val crosshairColours: List<Pair<String, Long>> = listOf(
    "Green" to 0xFF3DFF7AL,
    "Cyan" to 0xFF22D3EEL,
    "Amber" to 0xFFFFB020L,
    "Red" to 0xFFFF4D4DL,
    "White" to 0xFFFFFFFFL,
    "Purple" to 0xFFA78BFAL
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CrosshairScreen(container: AppContainer, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val userPrefs by container.prefs.prefs.collectAsState(initial = null)
    var crosshair by remember { mutableStateOf<CrosshairSettings?>(null) }
    var saveJob by remember { mutableStateOf<Job?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val (running, canOverlay) = rememberOverlayState { CrosshairOverlayService.isRunning }
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Service runs either way; the notification just may be hidden. */ }

    LaunchedEffect(userPrefs) {
        userPrefs?.let { if (crosshair == null) crosshair = it.crosshair }
    }

    ScreenScaffold(title = "Crosshair", onBack = onBack) {
        val current = crosshair
        if (current == null) {
            LoadingState("Loading crosshair settings...")
            return@ScreenScaffold
        }

        // The running service collects prefs live, so changes apply to the
        // on-screen crosshair at once — no restart, no flicker.
        fun update(newSettings: CrosshairSettings, immediate: Boolean = false) {
            crosshair = newSettings
            saveJob?.cancel()
            saveJob = scope.launch {
                if (!immediate) delay(150)
                container.prefs.setCrosshair(newSettings)
            }
        }

        fun startCrosshair() {
            if (!canOverlay) {
                message = "Allow \"display over other apps\" first, then tap Start crosshair."
                if (!openOverlaySettings(context)) {
                    message = "Could not open Settings. Open phone Settings > Apps > " +
                        "Special access > Display over other apps."
                }
                return
            }
            scope.launch {
                saveJob?.cancel()
                val toSave = current.copy(enabled = true)
                crosshair = toSave
                container.prefs.setCrosshair(toSave)
                val started = CrosshairOverlayService.start(context)
                message = if (started) {
                    "Crosshair is on. It stays in the centre of your screen."
                } else {
                    "Android did not allow the crosshair to start. Try again from this screen."
                }
                if (started && Build.VERSION.SDK_INT >= 33 &&
                    !Permissions.hasNotificationPermission(context)
                ) {
                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }

        fun stopCrosshair() {
            CrosshairOverlayService.stop(context)
            update(current.copy(enabled = false), immediate = true)
            message = "Crosshair is off."
        }

        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                "A marker in the centre of your screen to help you line up shots. " +
                    "It never blocks your touches.",
                style = MaterialTheme.typography.bodyMedium, color = TextMuted
            )

            if (!canOverlay) {
                OverlayPermissionCard {
                    if (!openOverlaySettings(context)) {
                        message = "Could not open Settings. Open phone Settings > Apps > " +
                            "Special access > Display over other apps."
                    }
                }
            }

            // Preview: same geometry as the overlay, drawn 2x bigger to see it.
            AppCard(Modifier.fillMaxWidth()) {
                SectionTitle("Preview")
                Box(
                    Modifier.fillMaxWidth().height(250.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF1B2A1E), Color(0xFF0B0F14), Color(0xFF241A33))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.size((current.sizeDp.coerceIn(12, 160) * 2).dp)) {
                        drawCrosshairPreview(current, (current.thicknessDp * 2).dp.toPx())
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Preview is drawn bigger than real size so you can see the style.",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            GradientButton(
                text = if (running) "Stop crosshair" else "Start crosshair",
                onClick = { if (running) stopCrosshair() else startCrosshair() },
                modifier = Modifier.fillMaxWidth(),
                icon = if (running) AppIcons.Close else AppIcons.Crosshair
            )
            Text(
                when {
                    running -> "Crosshair is on. You can also stop it from the notification."
                    canOverlay -> "Crosshair is off."
                    else -> "Crosshair is off. Permission is still needed."
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (running) PrimaryGreen else TextMuted
            )
            message?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = Amber)
            }

            AppCard(Modifier.fillMaxWidth()) {
                SectionTitle("Style")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CrosshairStyle.entries.forEach { style ->
                        val selected = current.style == style
                        Box(
                            Modifier.clip(RoundedCornerShape(999.dp))
                                .background(if (selected) PrimaryGreen else CardAlt)
                                .border(
                                    1.dp,
                                    if (selected) PrimaryGreen else Color(0xFF22303F),
                                    RoundedCornerShape(999.dp)
                                )
                                .clickable {
                                    update(current.copy(style = style), immediate = true)
                                }
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Text(
                                style.name.lowercase().replaceFirstChar { it.uppercase() },
                                color = if (selected) Color(0xFF04140A) else TextMain,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text("Colour", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    crosshairColours.forEach { (name, argb) ->
                        val selected = current.colorArgb == argb
                        Box(
                            Modifier.size(44.dp)
                                .semantics { contentDescription = "$name crosshair colour" }
                                .clip(CircleShape)
                                .background(Color(argb))
                                .border(
                                    if (selected) 3.dp else 1.dp,
                                    if (selected) TextMain else Color(0xFF22303F),
                                    CircleShape
                                )
                                .clickable {
                                    update(current.copy(colorArgb = argb), immediate = true)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    AppIcons.Check,
                                    contentDescription = null,
                                    tint = Color(0xFF04140A),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            AppCard(Modifier.fillMaxWidth()) {
                SectionTitle("Size and look")
                SliderRow(
                    "Size", "${current.sizeDp}",
                    current.sizeDp.toFloat(), 24f..96f
                ) { update(current.copy(sizeDp = it.roundToInt())) }
                SliderRow(
                    "Opacity", "${current.opacityPercent}%",
                    current.opacityPercent.toFloat(), 30f..100f
                ) { update(current.copy(opacityPercent = it.roundToInt())) }
                SliderRow(
                    "Line thickness", "${current.thicknessDp}",
                    current.thicknessDp.toFloat(), 1f..6f
                ) { update(current.copy(thicknessDp = it.roundToInt())) }
                ToggleRow(
                    AppIcons.Target, "Centre dot", "Small dot in the middle",
                    current.centreDot,
                    { update(current.copy(centreDot = it), immediate = true) },
                    tint = AccentCyan,
                    enabled = current.style != CrosshairStyle.DOT
                )
            }

            AppCard(Modifier.fillMaxWidth()) {
                SectionTitle("Good to know")
                Text(
                    "• This is only a visual marker. It does not change your aim, " +
                        "sensitivity or any game file.\n" +
                        "• Some games do not allow overlays. Check your game's rules before using it in ranked matches.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

/**
 * Compose twin of CrosshairView.onDraw in CrosshairOverlayService.kt — same
 * proportions, dark outline pass first, then the chosen colour.
 */
private fun DrawScope.drawCrosshairPreview(settings: CrosshairSettings, thicknessPx: Float) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val half = size.minDimension / 2f
    if (half <= 0f) return
    val alpha = settings.opacityPercent.coerceIn(10, 100) / 100f
    val outline = Color.Black.copy(alpha = 0.67f * alpha)
    val colour = Color(settings.colorArgb).copy(alpha = alpha)
    drawCrosshairShape(settings, cx, cy, half, thicknessPx + 4.dp.toPx(), outline)
    drawCrosshairShape(settings, cx, cy, half, thicknessPx, colour)
}

private fun DrawScope.drawCrosshairShape(
    settings: CrosshairSettings,
    cx: Float,
    cy: Float,
    half: Float,
    strokePx: Float,
    colour: Color
) {
    val stroke = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun fourLines(gap: Float, end: Float) {
        drawLine(colour, Offset(cx - end, cy), Offset(cx - gap, cy), strokePx, StrokeCap.Round)
        drawLine(colour, Offset(cx + gap, cy), Offset(cx + end, cy), strokePx, StrokeCap.Round)
        drawLine(colour, Offset(cx, cy - end), Offset(cx, cy - gap), strokePx, StrokeCap.Round)
        drawLine(colour, Offset(cx, cy + gap), Offset(cx, cy + end), strokePx, StrokeCap.Round)
    }
    fun centreDot() {
        drawCircle(colour, radius = maxOf(strokePx * 0.8f, 2f), center = Offset(cx, cy))
    }
    when (settings.style) {
        CrosshairStyle.CLASSIC -> {
            fourLines(gap = half * 0.28f, end = half * 0.92f)
            if (settings.centreDot) centreDot()
        }
        CrosshairStyle.DOT -> {
            drawCircle(colour, radius = maxOf(half * 0.22f, strokePx), center = Offset(cx, cy))
        }
        CrosshairStyle.CIRCLE -> {
            drawCircle(colour, radius = half * 0.72f, center = Offset(cx, cy), style = stroke)
            if (settings.centreDot) centreDot()
        }
        CrosshairStyle.DIAMOND -> {
            val r = half * 0.85f
            val path = Path().apply {
                moveTo(cx, cy - r)
                lineTo(cx + r, cy)
                lineTo(cx, cy + r)
                lineTo(cx - r, cy)
                close()
            }
            drawPath(path, colour, style = stroke)
            if (settings.centreDot) centreDot()
        }
        CrosshairStyle.SNIPER -> {
            fourLines(gap = half * 0.18f, end = half * 0.98f)
            drawCircle(colour, radius = half * 0.45f, center = Offset(cx, cy), style = stroke)
            if (settings.centreDot) centreDot()
        }
    }
}
