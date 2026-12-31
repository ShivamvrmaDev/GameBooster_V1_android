package com.shivam.gamebooster.presentation.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.airbnb.lottie.compose.LottieConstants
import com.shivam.gamebooster.R
import com.shivam.gamebooster.core.components.AppCard
import com.shivam.gamebooster.core.components.EmptyState
import com.shivam.gamebooster.core.components.ErrorState
import com.shivam.gamebooster.core.components.GradientButton
import com.shivam.gamebooster.core.components.IconTile
import com.shivam.gamebooster.core.components.LoadingState
import com.shivam.gamebooster.core.components.LottieView
import com.shivam.gamebooster.core.components.ScreenScaffold
import com.shivam.gamebooster.core.components.ToggleRow
import com.shivam.gamebooster.core.di.AppContainer
import com.shivam.gamebooster.core.icons.AppIcons
import com.shivam.gamebooster.core.theme.AccentCyan
import com.shivam.gamebooster.core.theme.Amber
import com.shivam.gamebooster.core.theme.Bg
import com.shivam.gamebooster.core.theme.CardAlt
import com.shivam.gamebooster.core.theme.Danger
import com.shivam.gamebooster.core.theme.PrimaryGreen
import com.shivam.gamebooster.core.theme.Purple
import com.shivam.gamebooster.core.theme.TextMain
import com.shivam.gamebooster.core.theme.TextMuted
import com.shivam.gamebooster.core.util.Permissions
import com.shivam.gamebooster.domain.model.FingerStyle
import com.shivam.gamebooster.domain.model.GameApp
import com.shivam.gamebooster.domain.model.SupportedLanguages
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ---------------------------------------------------------------- Splash

@Composable
fun SplashScreen(onDone: () -> Unit) {
    var done by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(1400)
        if (!done) {
            done = true
            onDone()
        }
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0E1620), Bg, Bg)))
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
            LottieView(
                R.raw.anim_splash_rocket,
                Modifier.size(230.dp),
                iterations = LottieConstants.IterateForever
            )
            Spacer(Modifier.height(18.dp))
            Text("GAME BOOSTER", style = MaterialTheme.typography.displayLarge, textAlign = TextAlign.Center)
            Spacer(Modifier.height(10.dp))
            Text(
                "Get your phone ready for ranked.",
                style = MaterialTheme.typography.bodyLarge,
                color = TextMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}

// ---------------------------------------------------------------- Language

@Composable
fun LanguageScreen(container: AppContainer, onContinue: () -> Unit) {
    val prefs by container.prefs.prefs.collectAsStateWithLifecycle(initialValue = null)
    var selected by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(prefs?.languageCode) {
        if (selected == null && prefs != null) selected = prefs!!.languageCode
    }
    val current = selected ?: "en"

    ScreenScaffold(title = "Choose language") {
        Column(
            Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(AppIcons.Globe, AccentCyan, 44)
                Spacer(Modifier.width(12.dp))
                Text(
                    "Pick the language you are comfortable with. You can change it later in Settings.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(16.dp))
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SupportedLanguages.forEach { language ->
                    val isSelected = language.code == current
                    AppCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isSelected) Modifier.border(1.dp, PrimaryGreen, RoundedCornerShape(18.dp))
                                else Modifier
                            ),
                        onClick = { selected = language.code }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(language.nativeName, style = MaterialTheme.typography.titleMedium)
                                if (language.englishName != language.nativeName) {
                                    Text(language.englishName, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            RadioButton(
                                selected = isSelected,
                                onClick = { selected = language.code },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = PrimaryGreen,
                                    unselectedColor = TextMuted
                                )
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
            Spacer(Modifier.height(14.dp))
            GradientButton(
                text = if (saving) "Saving..." else "Continue",
                onClick = {
                    if (!saving) {
                        saving = true
                        scope.launch {
                            container.prefs.setLanguage(current)
                            Locale.setDefault(Locale.forLanguageTag(current))
                            onContinue()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !saving,
                icon = AppIcons.Play
            )
            Spacer(Modifier.height(18.dp))
        }
    }
}

// ---------------------------------------------------------------- Onboarding pager

private data class OnboardingPage(
    val icon: ImageVector,
    val tint: Color,
    val title: String,
    val subtitle: String
)

private val onboardingPages = listOf(
    OnboardingPage(
        AppIcons.Bolt, PrimaryGreen,
        "One tap, match ready",
        "Boost checks your battery, temperature, ping and RAM in use, then turns on the focus settings you allowed. No fake numbers."
    ),
    OnboardingPage(
        AppIcons.BellOff, AccentCyan,
        "No calls in the final circle",
        "Do Not Disturb and a brightness lock keep pop-ups and dimming away while you play. Restore everything when the session ends."
    ),
    OnboardingPage(
        AppIcons.Crosshair, Purple,
        "Tools that make you better",
        "Sensitivity helper, ping test, crosshair overlay, HUD and reaction training — built for competitive mobile games."
    )
)

@Composable
fun OnboardingScreen(container: AppContainer, onDone: () -> Unit) {
    val pagerState = rememberPagerState(pageCount = { onboardingPages.size })
    val scope = rememberCoroutineScope()
    var finishing by remember { mutableStateOf(false) }

    fun finish() {
        if (finishing) return
        finishing = true
        scope.launch {
            container.prefs.setOnboardingDone()
            onDone()
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0E1620), Bg, Bg)))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = { finish() }, enabled = !finishing) {
                Text("Skip", color = TextMuted, fontWeight = FontWeight.Bold)
            }
        }
        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
            val item = onboardingPages[page]
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    Modifier
                        .size(150.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(item.tint.copy(alpha = 0.30f), item.tint.copy(alpha = 0.08f))
                            )
                        )
                        .border(1.dp, item.tint.copy(alpha = 0.45f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(item.icon, contentDescription = null, tint = item.tint, modifier = Modifier.size(72.dp))
                }
                Spacer(Modifier.height(34.dp))
                Text(item.title, style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
                Spacer(Modifier.height(14.dp))
                Text(
                    item.subtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            onboardingPages.indices.forEach { index ->
                val active = index == pagerState.currentPage
                Box(
                    Modifier
                        .padding(horizontal = 4.dp)
                        .size(width = if (active) 26.dp else 9.dp, height = 9.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (active) PrimaryGreen else CardAlt)
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        val isLast = pagerState.currentPage == onboardingPages.lastIndex
        GradientButton(
            text = if (isLast) "Get started" else "Next",
            onClick = {
                if (isLast) finish()
                else scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !finishing,
            icon = if (isLast) AppIcons.Rocket else AppIcons.Play
        )
        Spacer(Modifier.height(20.dp))
    }
}

// ---------------------------------------------------------------- Choose games

private data class ChooseGamesState(
    val loading: Boolean = true,
    val games: List<GameApp> = emptyList(),
    val selected: Set<String> = emptySet(),
    val error: String? = null
)

private class ChooseGamesViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(ChooseGamesState())
    val state: StateFlow<ChooseGamesState> = _state.asStateFlow()

    init { load() }

    fun load() {
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            try {
                val saved = container.prefs.prefs.first().selectedGamePackages
                val detected = withContext(Dispatchers.IO) { container.games.detectedGames() }
                _state.update {
                    it.copy(
                        loading = false,
                        games = detected,
                        selected = saved
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = "Could not scan your installed games.") }
            }
        }
    }

    fun toggle(packageName: String) {
        _state.update {
            val next = it.selected.toMutableSet()
            if (!next.add(packageName)) next.remove(packageName)
            it.copy(selected = next)
        }
    }

    fun save(onSaved: () -> Unit) {
        viewModelScope.launch {
            container.prefs.setSelectedGames(_state.value.selected)
            onSaved()
        }
    }
}

@Composable
fun ChooseGamesScreen(container: AppContainer, onContinue: () -> Unit) {
    val viewModel: ChooseGamesViewModel = viewModel(
        factory = viewModelFactory { initializer { ChooseGamesViewModel(container) } }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    var saving by remember { mutableStateOf(false) }

    fun continueFlow() {
        if (saving) return
        saving = true
        viewModel.save(onContinue)
    }

    ScreenScaffold(title = "Choose your games") {
        Column(
            Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Text(
                "We found these games on your phone. Pick the ones you play — they will show on Home for one-tap boost.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted
            )
            Spacer(Modifier.height(14.dp))
            Box(Modifier.weight(1f)) {
                when {
                    state.loading -> LoadingState("Scanning installed games...")
                    state.error != null -> ErrorState(state.error!!) { viewModel.load() }
                    state.games.isEmpty() -> EmptyState(
                        title = "No known games found",
                        subtitle = "Install a game, or add any app later from the Games tab. You can continue for now.",
                        lottieRaw = R.raw.anim_empty_state,
                        actionText = "Continue anyway",
                        onAction = { continueFlow() }
                    )
                    else -> Column(
                        Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        state.games.forEach { game ->
                            val checked = game.packageName in state.selected
                            AppCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (checked) Modifier.border(1.dp, PrimaryGreen, RoundedCornerShape(18.dp))
                                        else Modifier
                                    ),
                                onClick = { viewModel.toggle(game.packageName) }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    GameEmblem(game, size = 52)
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
                                    }
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { viewModel.toggle(game.packageName) },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = PrimaryGreen,
                                            checkmarkColor = Color(0xFF04140A),
                                            uncheckedColor = TextMuted
                                        )
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                }
            }
            if (state.games.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                GradientButton(
                    text = when {
                        saving -> "Saving..."
                        state.selected.isEmpty() -> "Continue without games"
                        else -> "Continue (${state.selected.size} selected)"
                    },
                    onClick = { continueFlow() },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !saving && !state.loading,
                    icon = AppIcons.Check
                )
            }
            Spacer(Modifier.height(18.dp))
        }
    }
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

// ---------------------------------------------------------------- Phone style

@Composable
fun PhoneStyleScreen(container: AppContainer, onContinue: () -> Unit) {
    val prefs by container.prefs.prefs.collectAsStateWithLifecycle(initialValue = null)
    val snapshot = remember { container.device.snapshot() }
    var finger by remember { mutableStateOf<FingerStyle?>(null) }
    var gyro by remember { mutableStateOf<Boolean?>(null) }
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(prefs) {
        if (finger == null && prefs != null) {
            finger = prefs!!.fingerStyle
            gyro = prefs!!.gyroOn
        }
    }
    val currentFinger = finger ?: FingerStyle.FOUR
    val currentGyro = gyro ?: true

    ScreenScaffold(title = "Your phone & style") {
        Column(
            Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AppCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconTile(AppIcons.Chip, AccentCyan, 48)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                listOf(snapshot.manufacturer, snapshot.model)
                                    .filter { it.isNotBlank() }.joinToString(" ")
                                    .ifBlank { "Your phone" },
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                listOf(
                                    snapshot.soc.takeIf { it.isNotBlank() },
                                    snapshot.androidVersion.takeIf { it.isNotBlank() }?.let { "Android $it" }
                                ).filterNotNull().joinToString(" • ").ifBlank { "Device details" },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SpecBox(
                            "RAM",
                            if (snapshot.totalRamMb > 0) "${(snapshot.totalRamMb / 1024f).roundToInt()} GB" else "—",
                            Modifier.weight(1f)
                        )
                        SpecBox("DISPLAY", "${snapshot.refreshRateHz.roundToInt()} Hz", Modifier.weight(1f))
                        SpecBox(
                            "FREE STORAGE",
                            "${snapshot.storageFreeGb.roundToInt()} GB",
                            Modifier.weight(1f)
                        )
                    }
                }

                Text("How many fingers do you play with?", style = MaterialTheme.typography.titleLarge)
                Text(
                    "This tunes sensitivity suggestions for your grip.",
                    style = MaterialTheme.typography.bodySmall
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FingerStyle.entries.forEach { style ->
                        FilterChip(
                            selected = style == currentFinger,
                            onClick = { finger = style },
                            label = { Text(fingerLabel(style)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PrimaryGreen,
                                selectedLabelColor = Color(0xFF04140A),
                                containerColor = CardAlt,
                                labelColor = TextMain
                            )
                        )
                    }
                }
                Text(fingerDescription(currentFinger), style = MaterialTheme.typography.bodyMedium, color = TextMuted)

                AppCard(Modifier.fillMaxWidth()) {
                    ToggleRow(
                        icon = AppIcons.Target,
                        title = "Gyroscope aim",
                        subtitle = "I tilt my phone to aim (gyro always on / full gyro).",
                        checked = currentGyro,
                        onCheckedChange = { gyro = it },
                        tint = Purple
                    )
                }
                Spacer(Modifier.height(2.dp))
            }
            Spacer(Modifier.height(14.dp))
            GradientButton(
                text = if (saving) "Saving..." else "Continue",
                onClick = {
                    if (!saving) {
                        saving = true
                        scope.launch {
                            container.prefs.setPlayStyle(currentFinger, currentGyro)
                            onContinue()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !saving,
                icon = AppIcons.Play
            )
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun SpecBox(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(CardAlt)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, fontSize = 9.sp, color = TextMuted, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(3.dp))
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = TextMain)
    }
}

private fun fingerLabel(style: FingerStyle): String = when (style) {
    FingerStyle.TWO -> "2 fingers"
    FingerStyle.THREE -> "3 fingers"
    FingerStyle.FOUR -> "4 fingers"
    FingerStyle.CLAW -> "Claw"
}

private fun fingerDescription(style: FingerStyle): String = when (style) {
    FingerStyle.TWO -> "Classic thumbs-only play. Slightly lower sensitivity keeps aim steady."
    FingerStyle.THREE -> "One index finger for fire or scope. Balanced sensitivity works best."
    FingerStyle.FOUR -> "Both index fingers on triggers. Higher camera speed helps fast turns."
    FingerStyle.CLAW -> "Full claw grip. Highest sensitivity for fast flicks and close fights."
}

// ---------------------------------------------------------------- Permissions

private data class PermissionRowData(
    val icon: ImageVector,
    val tint: Color,
    val title: String,
    val subtitle: String,
    val granted: Boolean,
    val onGrant: () -> Unit
)

@Composable
fun PermissionsScreen(container: AppContainer, onContinue: () -> Unit) {
    val context = LocalContext.current
    var refreshTick by remember { mutableIntStateOf(0) }
    var finishing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { refreshTick++ }

    fun finish() {
        if (finishing) return
        finishing = true
        scope.launch {
            container.prefs.setSetupDone()
            onContinue()
        }
    }

    val rows = remember(refreshTick) {
        listOf(
            PermissionRowData(
                AppIcons.Eye, Purple,
                "Display over other apps",
                "Needed for the crosshair and in-game HUD overlay.",
                Permissions.canOverlay(context)
            ) { runCatching { context.startActivity(Permissions.overlayIntent(context)) } },
            PermissionRowData(
                AppIcons.Chart, AccentCyan,
                "Usage access",
                "Lets us show real play time for each game. Optional.",
                Permissions.hasUsageAccess(context)
            ) { runCatching { context.startActivity(Permissions.usageIntent()) } },
            PermissionRowData(
                AppIcons.BellOff, PrimaryGreen,
                "Do Not Disturb access",
                "Lets Boost silence notifications during a match.",
                Permissions.hasDndAccess(context)
            ) { runCatching { context.startActivity(Permissions.dndIntent()) } },
            PermissionRowData(
                AppIcons.Sun, Amber,
                "Modify system settings",
                "Lets Boost lock brightness at your gaming level.",
                Permissions.canWriteSettings(context)
            ) { runCatching { context.startActivity(Permissions.writeSettingsIntent(context)) } },
            PermissionRowData(
                AppIcons.BellOff, Danger,
                "Notifications",
                "Break reminders and session summaries. Optional.",
                Permissions.hasNotificationPermission(context)
            ) {
                if (Build.VERSION.SDK_INT >= 33) {
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    runCatching { context.startActivity(Permissions.appSettingsIntent(context)) }
                }
            }
        )
    }
    val grantedCount = rows.count { it.granted }

    ScreenScaffold(title = "Permissions") {
        Column(
            Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Text(
                "Each permission unlocks one real feature. Nothing is required — skip anything you do not want, and Boost will simply skip that step.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "$grantedCount of ${rows.size} allowed",
                style = MaterialTheme.typography.labelLarge,
                color = PrimaryGreen
            )
            Spacer(Modifier.height(12.dp))
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rows.forEach { row ->
                    AppCard(Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconTile(row.icon, row.tint, 44)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(row.title, style = MaterialTheme.typography.titleMedium)
                                Text(row.subtitle, style = MaterialTheme.typography.bodySmall)
                            }
                            Spacer(Modifier.width(8.dp))
                            if (row.granted) {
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
                                        "Allowed",
                                        color = PrimaryGreen,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            } else {
                                Button(
                                    onClick = row.onGrant,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PrimaryGreen,
                                        contentColor = Color(0xFF04140A)
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Allow", fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { finish() }, enabled = !finishing) {
                    Text("Skip for now", color = TextMuted, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(10.dp))
                GradientButton(
                    text = if (finishing) "Saving..." else "Continue",
                    onClick = { finish() },
                    modifier = Modifier.weight(1f),
                    enabled = !finishing,
                    icon = AppIcons.Rocket
                )
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}
