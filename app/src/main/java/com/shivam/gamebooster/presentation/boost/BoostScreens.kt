package com.shivam.gamebooster.presentation.boost

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.airbnb.lottie.compose.LottieConstants
import com.shivam.gamebooster.R
import com.shivam.gamebooster.core.components.AppCard
import com.shivam.gamebooster.core.components.ErrorState
import com.shivam.gamebooster.core.components.GradientButton
import com.shivam.gamebooster.core.components.IconTile
import com.shivam.gamebooster.core.components.LottieView
import com.shivam.gamebooster.core.components.ScreenScaffold
import com.shivam.gamebooster.core.components.SectionTitle
import com.shivam.gamebooster.core.di.AppContainer
import com.shivam.gamebooster.core.icons.AppIcons
import com.shivam.gamebooster.core.theme.AccentCyan
import com.shivam.gamebooster.core.theme.Amber
import com.shivam.gamebooster.core.theme.Danger
import com.shivam.gamebooster.core.theme.Rajdhani
import com.shivam.gamebooster.core.theme.PrimaryGreen
import com.shivam.gamebooster.core.theme.Purple
import com.shivam.gamebooster.core.theme.TextMain
import com.shivam.gamebooster.core.theme.TextMuted
import com.shivam.gamebooster.core.util.FocusController
import com.shivam.gamebooster.core.util.Permissions
import com.shivam.gamebooster.domain.model.BoostSession
import com.shivam.gamebooster.domain.usecase.ReadyScoreCalculator
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

// ---------------------------------------------------------------- Boosting

private enum class StepStatus { PENDING, RUNNING, DONE, SKIPPED }

private data class BoostStep(
    val id: String,
    val icon: ImageVector,
    val tint: Color,
    val title: String,
    val detail: String = "Waiting...",
    val status: StepStatus = StepStatus.PENDING
)

private data class BoostingState(
    val gameName: String = "",
    val steps: List<BoostStep> = emptyList(),
    val scoreBefore: Int? = null,
    val scoreAfter: Int? = null,
    val finished: Boolean = false,
    val error: String? = null
)

private fun initialSteps(): List<BoostStep> = listOf(
    BoostStep("battery", AppIcons.Battery, PrimaryGreen, "Check battery & temperature"),
    BoostStep("dnd", AppIcons.BellOff, AccentCyan, "Turn on Do Not Disturb"),
    BoostStep("brightness", AppIcons.Sun, Amber, "Set gaming brightness"),
    BoostStep("ping", AppIcons.Wifi, Purple, "Measure ping"),
    BoostStep("ram", AppIcons.Chip, AccentCyan, "Check RAM in use")
)

private class BoostingViewModel(
    private val container: AppContainer,
    private val packageName: String?,
    private val appContext: Context
) : ViewModel() {
    private val _state = MutableStateFlow(BoostingState(steps = initialSteps()))
    val state: StateFlow<BoostingState> = _state.asStateFlow()
    private var job: Job? = null

    init { start() }

    fun start() {
        job?.cancel()
        _state.value = BoostingState(steps = initialSteps())
        job = viewModelScope.launch { runBoost() }
    }

    /** User backed out mid-boost: undo anything already applied. */
    fun cancelAndRestore() {
        job?.cancel()
        FocusController.restoreAll(appContext)
    }

    private fun updateStep(id: String, status: StepStatus, detail: String) {
        _state.update { current ->
            current.copy(
                steps = current.steps.map { step ->
                    if (step.id == id) step.copy(status = status, detail = detail) else step
                }
            )
        }
    }

    private suspend fun runBoost() {
        try {
            val prefs = container.prefs.prefs.first()
            val focus = prefs.focus
            val gameName = withContext(Dispatchers.IO) {
                packageName?.let { container.games.appName(it) } ?: "General boost"
            }
            val before = withContext(Dispatchers.IO) { container.device.snapshot() }
            val scoreBefore = ReadyScoreCalculator.calculate(before, prefs.lastPingMs).score
            _state.update { it.copy(gameName = gameName, scoreBefore = scoreBefore) }

            // 1. Battery & temperature check (real readings, warnings included).
            updateStep("battery", StepStatus.RUNNING, "Reading battery and temperature...")
            delay(500)
            val batteryDetail = buildString {
                if (before.batteryPercent >= 0) {
                    append("Battery ${before.batteryPercent}%")
                    if (before.isCharging) append(" (charging)")
                } else {
                    append("Battery level not reported")
                }
                if (before.batteryTempC >= 0f) append(" • ${formatTemp(before.batteryTempC)}")
                when {
                    before.batteryTempC >= 42f -> append(" — hot, consider cooling down")
                    before.batteryPercent in 0..20 && !before.isCharging ->
                        append(" — low for a long session")
                }
            }
            updateStep("battery", StepStatus.DONE, batteryDetail)

            // 2. Do Not Disturb — only with the user's setting and permission.
            updateStep("dnd", StepStatus.RUNNING, "Checking focus settings...")
            delay(450)
            when {
                !focus.dnd ->
                    updateStep("dnd", StepStatus.SKIPPED, "Skipped — Do Not Disturb is off in Focus settings.")
                !Permissions.hasDndAccess(appContext) ->
                    updateStep(
                        "dnd", StepStatus.SKIPPED,
                        "Skipped — needs Do Not Disturb access. Allow it in Focus settings."
                    )
                FocusController.applyDnd(appContext, true) ->
                    updateStep("dnd", StepStatus.DONE, "On — only priority notifications will come through.")
                else ->
                    updateStep("dnd", StepStatus.SKIPPED, "Skipped — could not change Do Not Disturb.")
            }

            // 3. Brightness lock — only with the user's setting and permission.
            updateStep("brightness", StepStatus.RUNNING, "Checking brightness setting...")
            delay(450)
            when {
                !focus.brightnessLock ->
                    updateStep("brightness", StepStatus.SKIPPED, "Skipped — brightness lock is off in Focus settings.")
                !Permissions.canWriteSettings(appContext) ->
                    updateStep(
                        "brightness", StepStatus.SKIPPED,
                        "Skipped — needs \"modify system settings\" access. Allow it in Focus settings."
                    )
                FocusController.applyBrightness(appContext, focus.brightnessPercent) ->
                    updateStep("brightness", StepStatus.DONE, "Brightness set to ${focus.brightnessPercent}%.")
                else ->
                    updateStep("brightness", StepStatus.SKIPPED, "Skipped — could not change brightness.")
            }

            // 4. Real ping measurement (timeout-safe).
            updateStep("ping", StepStatus.RUNNING, "Testing your connection...")
            var measuredPing = -1
            if (!before.isOnline) {
                updateStep("ping", StepStatus.SKIPPED, "Skipped — no internet connection.")
            } else {
                val result = try {
                    withTimeoutOrNull(12000) { container.ping.measure(samples = 4) }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    null
                }
                if (result != null && result.avgMs > 0) {
                    measuredPing = result.avgMs
                    container.prefs.setLastPing(result.avgMs)
                    container.prefs.addPingResult(result)
                    updateStep(
                        "ping", StepStatus.DONE,
                        "${result.avgMs} ms average • ${result.jitterMs} ms jitter • ${result.verdict}"
                    )
                } else {
                    updateStep("ping", StepStatus.SKIPPED, "Skipped — ping test failed. Check your connection.")
                }
            }

            // 5. RAM in use check (honest label — we do not claim to free RAM).
            updateStep("ram", StepStatus.RUNNING, "Reading memory...")
            delay(450)
            val after = withContext(Dispatchers.IO) { container.device.snapshot() }
            val ramDetail = if (after.totalRamMb > 0) {
                "${after.ramUsedPercent}% in use " +
                    "(${formatGb(after.usedRamMb)} of ${formatGb(after.totalRamMb)} GB)" +
                    if (after.ramUsedPercent >= 85) " — close heavy apps for smoother play" else ""
            } else {
                "RAM usage not reported by this phone."
            }
            updateStep("ram", StepStatus.DONE, ramDetail)

            // Score after, then record the session.
            val scoreAfter = ReadyScoreCalculator.calculate(after, measuredPing).score
            container.sessions.startSession(
                BoostSession(
                    id = UUID.randomUUID().toString(),
                    gamePackage = packageName ?: "",
                    gameName = gameName,
                    startedAt = System.currentTimeMillis(),
                    scoreBefore = scoreBefore,
                    scoreAfter = scoreAfter,
                    batteryStart = after.batteryPercent,
                    peakTempC = after.batteryTempC,
                    avgPingMs = measuredPing
                )
            )
            _state.update { it.copy(scoreAfter = scoreAfter, finished = true) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _state.update { it.copy(error = "Something went wrong while boosting. Your settings were not faked — please try again.") }
        }
    }
}

@Composable
fun BoostingScreen(
    container: AppContainer,
    packageName: String?,
    onDone: (Int, Int) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val viewModel: BoostingViewModel = viewModel(
        key = packageName ?: "general",
        factory = viewModelFactory {
            initializer { BoostingViewModel(container, packageName, context.applicationContext) }
        }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    var delivered by remember(packageName) { mutableStateOf(false) }

    fun back() {
        if (!state.finished) viewModel.cancelAndRestore()
        onBack()
    }
    BackHandler { back() }

    LaunchedEffect(state.finished) {
        if (state.finished && !delivered) {
            delivered = true
            delay(700)
            onDone(state.scoreBefore ?: 0, state.scoreAfter ?: 0)
        }
    }

    ScreenScaffold(title = "Boosting", onBack = { back() }) {
        Column(
            Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LottieView(
                R.raw.anim_boosting_pulse,
                Modifier.size(190.dp),
                iterations = LottieConstants.IterateForever
            )
            Text(
                when {
                    state.finished -> "Ready to play"
                    state.gameName.isNotBlank() -> "Preparing for ${state.gameName}"
                    else -> "Preparing your phone"
                },
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )
            if (state.scoreBefore != null) {
                Text(
                    buildString {
                        append("Ready Score before: ${state.scoreBefore}")
                        state.scoreAfter?.let { append("  →  after: $it") }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )
            }

            if (state.error != null) {
                ErrorState(state.error!!) { viewModel.start() }
            } else {
                state.steps.forEach { step ->
                    AppCard(Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StepStatusIcon(step)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(step.title, style = MaterialTheme.typography.titleMedium)
                                Text(step.detail, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                Text(
                    "We only change settings you allowed. Skipped steps say why — nothing is faked.",
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun StepStatusIcon(step: BoostStep) {
    when (step.status) {
        StepStatus.RUNNING -> Box(
            Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(step.tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(
                color = step.tint,
                strokeWidth = 3.dp,
                modifier = Modifier.size(22.dp)
            )
        }
        StepStatus.DONE -> Box(
            Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(PrimaryGreen.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(AppIcons.Check, contentDescription = "Done", tint = PrimaryGreen, modifier = Modifier.size(24.dp))
        }
        StepStatus.SKIPPED -> Box(
            Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(Amber.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(AppIcons.Close, contentDescription = "Skipped", tint = Amber, modifier = Modifier.size(22.dp))
        }
        StepStatus.PENDING -> IconTile(step.icon, TextMuted, 44)
    }
}

// ---------------------------------------------------------------- Ready report

@Composable
fun ReadyReportScreen(
    container: AppContainer,
    packageName: String?,
    scoreBefore: Int,
    scoreAfter: Int,
    onHome: () -> Unit
) {
    val context = LocalContext.current
    val prefs by container.prefs.prefs.collectAsStateWithLifecycle(initialValue = null)
    val snapshot = remember { container.device.snapshot() }
    val gameName = remember(packageName) {
        packageName?.let { container.games.appName(it) }
    }
    val scope = rememberCoroutineScope()

    var activeSession by remember { mutableStateOf<BoostSession?>(null) }
    var sessionChecked by remember { mutableStateOf(false) }
    var ending by remember { mutableStateOf(false) }
    var ended by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        activeSession = runCatching { container.sessions.activeSession() }.getOrNull()
        sessionChecked = true
    }

    fun launchGame() {
        if (packageName == null) {
            onHome()
            return
        }
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
        if (intent == null) {
            Toast.makeText(context, "Game not found on this phone.", Toast.LENGTH_SHORT).show()
            onHome()
            return
        }
        runCatching {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure {
            Toast.makeText(context, "Could not open the game.", Toast.LENGTH_SHORT).show()
            onHome()
        }
    }

    fun shareReport() {
        val text = buildString {
            append("My phone is match-ready")
            if (gameName != null) append(" for $gameName")
            append("! Ready Score $scoreBefore → $scoreAfter")
            val ping = prefs?.lastPingMs ?: -1
            if (ping >= 0) append(", ping $ping ms")
            append(". Boosted with Game Booster.")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Share your Ready Score"))
        }
    }

    fun endSession() {
        if (ending || ended) return
        ending = true
        scope.launch {
            val session = activeSession
            if (session != null) {
                val now = container.device.snapshot()
                runCatching {
                    container.sessions.finishSession(
                        id = session.id,
                        endedAt = System.currentTimeMillis(),
                        batteryEnd = now.batteryPercent,
                        peakTempC = now.batteryTempC
                    )
                }
            }
            FocusController.restoreAll(context)
            ended = true
            ending = false
            onHome()
        }
    }

    val focus = prefs?.focus
    val summaryRows: List<Triple<ImageVector, String, Pair<String, Boolean>>> = listOf(
        Triple(
            AppIcons.BellOff, "Do Not Disturb",
            when {
                focus == null -> "Checking..." to false
                !focus.dnd -> "Off in Focus settings" to false
                Permissions.hasDndAccess(context) -> "On — priority notifications only" to true
                else -> "Not applied — permission needed" to false
            }
        ),
        Triple(
            AppIcons.Sun, "Brightness lock",
            when {
                focus == null -> "Checking..." to false
                !focus.brightnessLock -> "Off in Focus settings" to false
                Permissions.canWriteSettings(context) -> "Set to ${focus.brightnessPercent}%" to true
                else -> "Not applied — permission needed" to false
            }
        ),
        Triple(
            AppIcons.Wifi, "Ping",
            if ((prefs?.lastPingMs ?: -1) >= 0) "${prefs!!.lastPingMs} ms (last test)" to true
            else "Not measured" to false
        ),
        Triple(
            AppIcons.Battery, "Battery & temperature",
            buildString {
                if (snapshot.batteryPercent >= 0) append("${snapshot.batteryPercent}%")
                if (snapshot.batteryTempC >= 0f) {
                    if (isNotEmpty()) append(" • ")
                    append(formatTemp(snapshot.batteryTempC))
                }
                if (isEmpty()) append("Not reported")
            } to (snapshot.batteryPercent !in 0..20 && snapshot.batteryTempC < 42f)
        ),
        Triple(
            AppIcons.Chip, "RAM in use",
            if (snapshot.totalRamMb > 0) {
                "${snapshot.ramUsedPercent}% (${formatGb(snapshot.usedRamMb)} of ${formatGb(snapshot.totalRamMb)} GB)"
            } else {
                "Not reported"
            } to (snapshot.ramUsedPercent < 85)
        )
    )

    ScreenScaffold(title = "Ready report") {
        Column(
            Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LottieView(
                R.raw.anim_boost_success,
                Modifier.size(180.dp),
                iterations = LottieConstants.IterateForever
            )
            Text(
                if (gameName != null) "Ready for $gameName" else "You are match-ready",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )

            AppCard(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            scoreBefore.toString(),
                            fontFamily = Rajdhani,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 36.sp,
                            color = TextMuted
                        )
                        Text("BEFORE", fontSize = 10.sp, color = TextMuted, fontWeight = FontWeight.Bold)
                    }
                    Text("→", fontSize = 26.sp, color = PrimaryGreen, fontWeight = FontWeight.ExtraBold)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            scoreAfter.toString(),
                            fontFamily = Rajdhani,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 44.sp,
                            color = PrimaryGreen
                        )
                        Text("READY SCORE", fontSize = 10.sp, color = TextMuted, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(8.dp))
                val delta = scoreAfter - scoreBefore
                Text(
                    when {
                        delta > 0 -> "+$delta Ready Score after boost checks."
                        delta == 0 -> "Score unchanged — your phone was already in good shape."
                        else -> "Score dipped during the checks (ping or temperature changed). See the summary below."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            SectionTitle("Setup summary", Modifier.fillMaxWidth())
            AppCard(Modifier.fillMaxWidth()) {
                summaryRows.forEach { (icon, title, valueAndOk) ->
                    val (value, ok) = valueAndOk
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconTile(icon, if (ok) PrimaryGreen else Amber, 38)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.titleMedium)
                            Text(value, style = MaterialTheme.typography.bodySmall)
                        }
                        Icon(
                            if (ok) AppIcons.Check else AppIcons.Close,
                            contentDescription = if (ok) "Applied" else "Not applied",
                            tint = if (ok) PrimaryGreen else Amber,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (sessionChecked && activeSession != null && !ended) {
                Text(
                    "Boost session is running. End it when you finish playing to restore your DND and brightness.",
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
            }

            GradientButton(
                text = if (packageName != null) "Launch game" else "Back to home",
                onClick = { launchGame() },
                modifier = Modifier.fillMaxWidth(),
                icon = AppIcons.Play
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { shareReport() },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(AppIcons.Share, contentDescription = null, tint = AccentCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("Share", color = TextMain, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { onHome() },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(AppIcons.Home, contentDescription = null, tint = PrimaryGreen, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("Home", color = TextMain, fontWeight = FontWeight.Bold)
                }
            }
            OutlinedButton(
                onClick = { endSession() },
                modifier = Modifier.fillMaxWidth(),
                enabled = !ending && !ended && sessionChecked,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(AppIcons.Close, contentDescription = null, tint = Danger, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(7.dp))
                Text(
                    when {
                        ended -> "Session ended"
                        ending -> "Ending session..."
                        activeSession == null && sessionChecked -> "Restore settings & go home"
                        else -> "End session & restore settings"
                    },
                    color = TextMain,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

private fun formatTemp(tempC: Float): String = String.format(Locale.US, "%.1f°C", tempC)

private fun formatGb(mb: Long): String = String.format(Locale.US, "%.1f", mb / 1024f)
