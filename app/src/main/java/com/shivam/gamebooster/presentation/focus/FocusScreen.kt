package com.shivam.gamebooster.presentation.focus

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.shivam.gamebooster.core.util.FocusController
import com.shivam.gamebooster.core.util.Permissions
import com.shivam.gamebooster.domain.model.FocusSettings
import kotlinx.coroutines.launch

@Composable
fun FocusScreen(container: AppContainer, onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs by container.prefs.prefs.collectAsStateWithLifecycle(initialValue = null)
    val scope = rememberCoroutineScope()

    var settings by remember { mutableStateOf<FocusSettings?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var refreshTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(prefs) {
        if (settings == null && prefs != null) settings = prefs!!.focus
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val hasDndAccess = remember(refreshTick) { Permissions.hasDndAccess(context) }
    val canWriteSettings = remember(refreshTick) { Permissions.canWriteSettings(context) }

    fun update(newSettings: FocusSettings) {
        settings = newSettings
        scope.launch { container.prefs.setFocus(newSettings) }
    }

    ScreenScaffold(title = "Focus mode", onBack = onBack) {
        val current = settings
        if (current == null) {
            LoadingState("Loading focus settings...")
            return@ScreenScaffold
        }

        Column(
            Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                "These settings apply when you tap Boost. Anything that needs a permission you have not allowed is skipped with a clear reason — never faked.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted
            )

            AppCard(Modifier.fillMaxWidth()) {
                ToggleRow(
                    icon = AppIcons.BellOff,
                    title = "Do Not Disturb",
                    subtitle = "Silence notifications during a match (priority alerts only).",
                    checked = current.dnd,
                    onCheckedChange = { update(current.copy(dnd = it)) },
                    tint = PrimaryGreen
                )
                if (current.dnd && !hasDndAccess) {
                    PermissionWarning(
                        icon = AppIcons.BellOff,
                        text = "Needs Do Not Disturb access before Boost can turn this on.",
                        onGrant = {
                            runCatching { context.startActivity(Permissions.dndIntent()) }
                        }
                    )
                }
                ToggleRow(
                    icon = AppIcons.Shield,
                    title = "Block pop-up notifications",
                    subtitle = "Let only priority alerts through while gaming (works through Do Not Disturb).",
                    checked = current.blockNotifications,
                    onCheckedChange = { update(current.copy(blockNotifications = it)) },
                    tint = AccentCyan
                )
            }

            AppCard(Modifier.fillMaxWidth()) {
                ToggleRow(
                    icon = AppIcons.Sun,
                    title = "Brightness lock",
                    subtitle = "Hold brightness at your gaming level so the screen does not dim mid-fight.",
                    checked = current.brightnessLock,
                    onCheckedChange = { update(current.copy(brightnessLock = it)) },
                    tint = Amber
                )
                if (current.brightnessLock) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Brightness",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted,
                            modifier = Modifier.width(86.dp)
                        )
                        Slider(
                            value = current.brightnessPercent.toFloat(),
                            onValueChange = { value ->
                                settings = current.copy(brightnessPercent = value.toInt())
                            },
                            onValueChangeFinished = {
                                settings?.let { latest ->
                                    scope.launch { container.prefs.setFocus(latest) }
                                }
                            },
                            valueRange = 10f..100f,
                            steps = 17,
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = PrimaryGreen,
                                activeTrackColor = PrimaryGreen,
                                inactiveTrackColor = CardAlt
                            )
                        )
                        Text(
                            "${current.brightnessPercent}%",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(44.dp)
                        )
                    }
                    if (!canWriteSettings) {
                        PermissionWarning(
                            icon = AppIcons.Sun,
                            text = "Needs \"modify system settings\" access before Boost can set brightness.",
                            onGrant = {
                                runCatching { context.startActivity(Permissions.writeSettingsIntent(context)) }
                            }
                        )
                    }
                }
            }

            AppCard(Modifier.fillMaxWidth()) {
                ToggleRow(
                    icon = AppIcons.Eye,
                    title = "Keep screen awake",
                    subtitle = "Preference saved for boost sessions so the screen stays on while you play.",
                    checked = current.keepScreenAwake,
                    onCheckedChange = { update(current.copy(keepScreenAwake = it)) },
                    tint = Purple
                )
                ToggleRow(
                    icon = AppIcons.Refresh,
                    title = "Auto-restore after session",
                    subtitle = "Restore your previous Do Not Disturb and brightness when a session ends.",
                    checked = current.autoRestore,
                    onCheckedChange = { update(current.copy(autoRestore = it)) },
                    tint = AccentCyan
                )
            }

            SectionTitle("Try it now")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GradientButton(
                    text = "Apply now",
                    onClick = {
                        val messages = mutableListOf<String>()
                        if (current.dnd) {
                            messages += if (hasDndAccess && FocusController.applyDnd(context, true)) {
                                "Do Not Disturb is on"
                            } else {
                                "Do Not Disturb needs access — tap Allow above"
                            }
                        }
                        if (current.brightnessLock) {
                            messages += if (canWriteSettings &&
                                FocusController.applyBrightness(context, current.brightnessPercent)
                            ) {
                                "Brightness set to ${current.brightnessPercent}%"
                            } else {
                                "Brightness needs system-settings access — tap Allow above"
                            }
                        }
                        status = if (messages.isEmpty()) {
                            "Turn on Do Not Disturb or brightness lock first, then apply."
                        } else {
                            messages.joinToString(". ") + "."
                        }
                    },
                    modifier = Modifier.weight(1f),
                    icon = AppIcons.Bolt
                )
                OutlinedButton(
                    onClick = {
                        FocusController.restoreAll(context)
                        status = "Do Not Disturb and brightness restored to how they were."
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Restore", color = TextMain, fontWeight = FontWeight.Bold)
                }
            }
            if (status != null) {
                AppCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconTile(AppIcons.Check, PrimaryGreen, 40)
                        Spacer(Modifier.width(12.dp))
                        Text(status!!, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun PermissionWarning(icon: ImageVector, text: String, onGrant: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Amber.copy(alpha = 0.12f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconTile(icon, Amber, 34)
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = TextMain, modifier = Modifier.weight(1f))
        TextButton(onClick = onGrant) {
            Text("Allow", color = Amber, fontWeight = FontWeight.Bold)
        }
    }
}
