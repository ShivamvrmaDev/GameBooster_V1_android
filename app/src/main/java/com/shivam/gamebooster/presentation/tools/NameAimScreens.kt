package com.shivam.gamebooster.presentation.tools

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shivam.gamebooster.R
import com.shivam.gamebooster.core.components.AppCard
import com.shivam.gamebooster.core.components.EmptyState
import com.shivam.gamebooster.core.components.GradientButton
import com.shivam.gamebooster.core.components.IconTile
import com.shivam.gamebooster.core.components.LoadingState
import com.shivam.gamebooster.core.components.LottieView
import com.shivam.gamebooster.core.components.ScreenScaffold
import com.shivam.gamebooster.core.components.SectionTitle
import com.shivam.gamebooster.core.components.StatChip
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
import com.shivam.gamebooster.domain.usecase.StylishName
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.random.Random

private fun nameAimToast(context: Context, message: String) {
    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
}

@Composable
private fun nameFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = PrimaryGreen,
    unfocusedBorderColor = Color(0xFF22303F),
    focusedLabelColor = PrimaryGreen,
    cursorColor = PrimaryGreen
)

// ---------------------------------------------------------------------------
// Stylish name
// ---------------------------------------------------------------------------

@Composable
fun StylishNameScreen(container: AppContainer, onBack: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val prefs by container.prefs.prefs.collectAsState(initial = null)
    val favourites = prefs?.favouriteNames

    var name by remember { mutableStateOf("") }
    var clanTag by remember { mutableStateOf("") }
    val styles = remember(name, clanTag) { StylishName.styles(name, clanTag) }

    fun copyName(styled: String) {
        clipboard.setText(AnnotatedString(styled))
        nameAimToast(context, "Name copied. Paste it in your game.")
    }

    fun toggleFavourite(styled: String) {
        scope.launch { container.prefs.toggleFavouriteName(styled) }
    }

    ScreenScaffold(title = "Stylish Name", onBack = onBack) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Text(
                "Type your name, pick a style, tap to copy it. Then paste it in your game.",
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(14.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(24) },
                label = { Text("Your name") },
                placeholder = { Text("For example: Shivam") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = nameFieldColors()
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = clanTag,
                onValueChange = { clanTag = it.take(8) },
                label = { Text("Clan tag (optional)") },
                placeholder = { Text("For example: OP") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = nameFieldColors()
            )

            SectionTitle("Add a symbol")
            Text(
                "Tap a symbol to add it to your name.",
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StylishName.symbols) { symbol ->
                    Box(
                        Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(CardAlt)
                            .border(1.dp, Color(0xFF22303F), RoundedCornerShape(13.dp))
                            .clickable {
                                if (name.length < 24) name += symbol
                                else nameAimToast(context, "Name is full. Delete a letter first.")
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(symbol, fontSize = 20.sp, color = Amber)
                    }
                }
            }

            SectionTitle("Your favourite names")
            when {
                favourites == null -> LoadingState("Loading favourites...")
                favourites.isEmpty() -> Text(
                    "No favourites yet. Tap the heart on any style below to save it here.",
                    style = MaterialTheme.typography.bodySmall
                )
                else -> favourites.forEach { favourite ->
                    NameRow(
                        label = "Favourite",
                        styled = favourite,
                        isFavourite = true,
                        onCopy = { copyName(favourite) },
                        onToggleFavourite = { toggleFavourite(favourite) }
                    )
                    Spacer(Modifier.height(10.dp))
                }
            }

            SectionTitle("Pick a style")
            if (name.isBlank()) {
                Text(
                    "Showing styles for \"Player\". Type your name above to see yours.",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(10.dp))
            }
            styles.forEach { (styleLabel, styled) ->
                NameRow(
                    label = styleLabel,
                    styled = styled,
                    isFavourite = favourites?.contains(styled) == true,
                    onCopy = { copyName(styled) },
                    onToggleFavourite = { toggleFavourite(styled) }
                )
                Spacer(Modifier.height(10.dp))
            }

            Text(
                "Some games do not allow every symbol or letter style. " +
                    "If the game rejects a name, try another style. Changing your name in a game may also cost a rename card.",
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun NameRow(
    label: String,
    styled: String,
    isFavourite: Boolean,
    onCopy: () -> Unit,
    onToggleFavourite: () -> Unit
) {
    AppCard(modifier = Modifier.fillMaxWidth(), onClick = onCopy) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, fontSize = 11.sp, color = TextMuted, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                Text(
                    styled,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextMain,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onToggleFavourite) {
                Icon(
                    AppIcons.Heart,
                    contentDescription = if (isFavourite) "Remove from favourites" else "Save to favourites",
                    tint = if (isFavourite) Danger else TextMuted
                )
            }
            IconButton(onClick = onCopy) {
                Icon(AppIcons.Copy, contentDescription = "Copy name", tint = PrimaryGreen)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Aim trainer
// ---------------------------------------------------------------------------

private enum class AimMode { REACTION, TARGETS }

@Composable
fun AimTrainerScreen(container: AppContainer, onBack: () -> Unit) {
    val prefs by container.prefs.prefs.collectAsState(initial = null)
    var mode by remember { mutableStateOf(AimMode.REACTION) }

    ScreenScaffold(title = "Aim Trainer", onBack = onBack) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Text(
                "Warm up before ranked. These tests measure your real taps on this phone.",
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ModeTab("Reaction test", mode == AimMode.REACTION, Modifier.weight(1f)) { mode = AimMode.REACTION }
                ModeTab("Tap targets", mode == AimMode.TARGETS, Modifier.weight(1f)) { mode = AimMode.TARGETS }
            }
            Spacer(Modifier.height(16.dp))

            when (mode) {
                AimMode.REACTION -> ReactionTest(
                    container = container,
                    bestMs = prefs?.bestReactionMs ?: 0
                )
                AimMode.TARGETS -> TapTargets(
                    container = container,
                    bestScore = prefs?.bestAimScore ?: 0
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ModeTab(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) PrimaryGreen else CardAlt)
            .border(1.dp, if (selected) PrimaryGreen else Color(0xFF22303F), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) Color(0xFF04140A) else TextMain,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 14.sp
        )
    }
}

// --- Reaction test ----------------------------------------------------------

private enum class ReactionPhase { IDLE, WAITING, READY, TOO_EARLY, DONE }

@Composable
private fun ReactionTest(container: AppContainer, bestMs: Int) {
    val scope = rememberCoroutineScope()
    var phase by remember { mutableStateOf(ReactionPhase.IDLE) }
    var readyAtNanos by remember { mutableLongStateOf(0L) }
    var resultMs by remember { mutableIntStateOf(0) }
    var attempts by remember { mutableIntStateOf(0) }

    // Wait a random time, then turn green. Changing phase cancels the delay,
    // so tapping too early (or leaving the screen) stops the timer cleanly.
    LaunchedEffect(phase) {
        if (phase == ReactionPhase.WAITING) {
            delay(Random.nextLong(1_200L, 3_500L))
            readyAtNanos = System.nanoTime()
            phase = ReactionPhase.READY
        }
    }

    fun onTap() {
        when (phase) {
            ReactionPhase.IDLE, ReactionPhase.DONE, ReactionPhase.TOO_EARLY ->
                phase = ReactionPhase.WAITING
            ReactionPhase.WAITING -> phase = ReactionPhase.TOO_EARLY
            ReactionPhase.READY -> {
                val ms = ((System.nanoTime() - readyAtNanos) / 1_000_000L).toInt()
                resultMs = ms
                attempts += 1
                phase = ReactionPhase.DONE
                if (ms > 0) scope.launch { container.prefs.setBestReaction(ms) }
            }
        }
    }

    val boxColor = when (phase) {
        ReactionPhase.WAITING -> Color(0xFF3A1414)
        ReactionPhase.READY -> PrimaryGreen
        ReactionPhase.TOO_EARLY -> Color(0xFF3A2A0E)
        else -> Card
    }
    val borderColor = when (phase) {
        ReactionPhase.WAITING -> Danger
        ReactionPhase.READY -> PrimaryGreen
        ReactionPhase.TOO_EARLY -> Amber
        ReactionPhase.DONE -> PrimaryGreen
        ReactionPhase.IDLE -> Color(0xFF22303F)
    }
    Box(
        Modifier
            .fillMaxWidth()
            .height(320.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(boxColor)
            .border(1.dp, borderColor, RoundedCornerShape(20.dp))
            .clickable { onTap() }
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            when (phase) {
                ReactionPhase.IDLE -> {
                    IconTile(AppIcons.Bolt, Amber, 56)
                    Spacer(Modifier.height(14.dp))
                    Text("Tap here to start", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Wait for green, then tap as fast as you can.",
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                }
                ReactionPhase.WAITING -> {
                    Text(
                        "Wait for green...",
                        fontFamily = Rajdhani,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 24.sp,
                        color = Danger,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text("Do not tap yet.", style = MaterialTheme.typography.bodySmall)
                }
                ReactionPhase.READY -> {
                    Text(
                        "TAP!",
                        fontFamily = Rajdhani,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 44.sp,
                        color = Color(0xFF04140A),
                        textAlign = TextAlign.Center
                    )
                }
                ReactionPhase.TOO_EARLY -> {
                    Text(
                        "Too early!",
                        fontFamily = Rajdhani,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 26.sp,
                        color = Amber,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Tap to try again. Wait until it turns green.",
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                }
                ReactionPhase.DONE -> {
                    Text(
                        "$resultMs ms",
                        fontFamily = Rajdhani,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 48.sp,
                        color = PrimaryGreen,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        when {
                            resultMs < 200 -> "Lightning fast!"
                            resultMs < 280 -> "Very fast. Great for close fights."
                            resultMs < 350 -> "Good. Keep practising."
                            else -> "Keep practising, you will get faster."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text("Tap to try again", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    Spacer(Modifier.height(14.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StatChip(
            AppIcons.Trophy, "YOUR BEST",
            if (bestMs > 0) "$bestMs ms" else "No score yet",
            Amber, Modifier.weight(1f)
        )
        StatChip(
            AppIcons.Timer, "LAST TRY",
            if (resultMs > 0) "$resultMs ms" else "--",
            AccentCyan, Modifier.weight(1f)
        )
        StatChip(AppIcons.Refresh, "TRIES", attempts.toString(), Purple, Modifier.weight(1f))
    }
    Spacer(Modifier.height(10.dp))
    Text(
        "Lower is better. Most players score 200-350 ms. Your screen and touch speed also affect the result.",
        style = MaterialTheme.typography.bodySmall
    )
}

// --- Tap targets ------------------------------------------------------------

private enum class TargetsPhase { IDLE, RUNNING, DONE }

@Composable
private fun TapTargets(container: AppContainer, bestScore: Int) {
    var phase by remember { mutableStateOf(TargetsPhase.IDLE) }
    var score by remember { mutableIntStateOf(0) }
    var misses by remember { mutableIntStateOf(0) }
    var secondsLeft by remember { mutableFloatStateOf(30f) }
    var targetX by remember { mutableFloatStateOf(0.5f) }
    var targetY by remember { mutableFloatStateOf(0.5f) }
    var targetKey by remember { mutableIntStateOf(0) }
    var isNewBest by remember { mutableStateOf(false) }
    val currentScore by rememberUpdatedState(score)
    val currentBest by rememberUpdatedState(bestScore)

    fun moveTarget() {
        targetX = 0.03f + Random.nextFloat() * 0.94f
        targetY = 0.03f + Random.nextFloat() * 0.94f
        targetKey += 1
    }

    fun start() {
        score = 0
        misses = 0
        secondsLeft = 30f
        isNewBest = false
        moveTarget()
        phase = TargetsPhase.RUNNING
    }

    // 30 second countdown. Leaving this mode or the screen cancels it.
    LaunchedEffect(phase) {
        if (phase == TargetsPhase.RUNNING) {
            val endNanos = System.nanoTime() + 30_000_000_000L
            while (true) {
                val remainingMs = (endNanos - System.nanoTime()) / 1_000_000L
                if (remainingMs <= 0L) break
                secondsLeft = remainingMs / 1000f
                delay(100L)
            }
            secondsLeft = 0f
            isNewBest = currentScore > 0 && currentScore > currentBest
            if (currentScore > 0) container.prefs.setBestAimScore(currentScore)
            phase = TargetsPhase.DONE
        }
    }

    val totalTaps = score + misses
    val accuracy = if (totalTaps > 0) (score * 100) / totalTaps else 100

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StatChip(AppIcons.Target, "SCORE", score.toString(), PrimaryGreen, Modifier.weight(1f))
        StatChip(AppIcons.Crosshair, "ACCURACY", "$accuracy%", AccentCyan, Modifier.weight(1f))
        StatChip(
            AppIcons.Timer, "TIME LEFT",
            "${ceil(secondsLeft.toDouble()).toInt()}s",
            if (phase == TargetsPhase.RUNNING && secondsLeft <= 5f) Danger else Amber,
            Modifier.weight(1f)
        )
    }
    Spacer(Modifier.height(10.dp))
    LinearProgressIndicator(
        progress = { (secondsLeft / 30f).coerceIn(0f, 1f) },
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp)),
        color = PrimaryGreen,
        trackColor = CardAlt
    )
    Spacer(Modifier.height(12.dp))

    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(380.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Card)
            .border(1.dp, Color(0xFF22303F), RoundedCornerShape(20.dp))
            .clickable(enabled = phase == TargetsPhase.RUNNING) { misses += 1 }
    ) {
        if (phase == TargetsPhase.RUNNING) {
            val targetSize = 68.dp
            Box(
                Modifier
                    .offset(
                        x = (maxWidth - targetSize) * targetX,
                        y = (maxHeight - targetSize) * targetY
                    )
                    .size(targetSize)
                    .clip(CircleShape)
                    .clickable {
                        score += 1
                        moveTarget()
                    },
                contentAlignment = Alignment.Center
            ) {
                // Canvas crosshair stays visible even before the Lottie loads.
                Canvas(Modifier.fillMaxSize()) {
                    val centre = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.minDimension / 2f - 4f
                    drawCircle(Danger, radius = radius, center = centre, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 5f))
                    drawCircle(PrimaryGreen, radius = radius * 0.55f, center = centre, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f))
                    drawCircle(Amber, radius = 6f, center = centre)
                    val tick = radius * 0.45f
                    drawLine(Danger, Offset(centre.x, centre.y - radius), Offset(centre.x, centre.y - radius + tick), strokeWidth = 5f, cap = StrokeCap.Round)
                    drawLine(Danger, Offset(centre.x, centre.y + radius), Offset(centre.x, centre.y + radius - tick), strokeWidth = 5f, cap = StrokeCap.Round)
                    drawLine(Danger, Offset(centre.x - radius, centre.y), Offset(centre.x - radius + tick, centre.y), strokeWidth = 5f, cap = StrokeCap.Round)
                    drawLine(Danger, Offset(centre.x + radius, centre.y), Offset(centre.x + radius - tick, centre.y), strokeWidth = 5f, cap = StrokeCap.Round)
                }
                key(targetKey) {
                    LottieView(R.raw.anim_target_pop, Modifier.size(targetSize), iterations = 1)
                }
            }
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (phase == TargetsPhase.IDLE) {
                    IconTile(AppIcons.Target, Danger, 60)
                    Spacer(Modifier.height(14.dp))
                    Text("Tap the targets", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Targets appear in random places. Tap as many as you can in 30 seconds. " +
                            "Tapping empty space counts as a miss.",
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                } else {
                    Text(
                        score.toString(),
                        fontFamily = Rajdhani,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 56.sp,
                        color = PrimaryGreen,
                        textAlign = TextAlign.Center
                    )
                    Text("targets hit", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        when {
                            isNewBest -> "New personal best!"
                            score >= 35 -> "Pro level speed!"
                            score >= 25 -> "Great aim. Ready for ranked."
                            score >= 15 -> "Good. Keep practising."
                            else -> "Keep practising, you will get faster."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Accuracy $accuracy% - $misses misses",
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }

    Spacer(Modifier.height(14.dp))
    if (phase != TargetsPhase.RUNNING) {
        GradientButton(
            text = if (phase == TargetsPhase.DONE) "Play again" else "Start 30 second test",
            icon = AppIcons.Play,
            modifier = Modifier.fillMaxWidth(),
            onClick = { start() }
        )
        Spacer(Modifier.height(12.dp))
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StatChip(
            AppIcons.Trophy, "YOUR BEST",
            if (bestScore > 0) "$bestScore targets" else "No score yet",
            Amber, Modifier.weight(1f)
        )
        StatChip(AppIcons.Check, "HITS", score.toString(), PrimaryGreen, Modifier.weight(1f))
        StatChip(AppIcons.Close, "MISSES", misses.toString(), Danger, Modifier.weight(1f))
    }
    Spacer(Modifier.height(10.dp))
    if (phase == TargetsPhase.IDLE && bestScore == 0) {
        EmptyState(
            title = "No score yet",
            subtitle = "Finish one 30 second test and your best score will be saved here.",
            lottieRaw = R.raw.anim_empty_state
        )
    } else {
        Text(
            "Tip: use the same fingers you play with. Fast and accurate beats only fast.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}
