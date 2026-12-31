package com.shivam.gamebooster.presentation.settings

import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shivam.gamebooster.core.components.AppCard
import com.shivam.gamebooster.core.components.IconTile
import com.shivam.gamebooster.core.components.ScreenScaffold
import com.shivam.gamebooster.core.components.SectionTitle
import com.shivam.gamebooster.core.components.ToggleRow
import com.shivam.gamebooster.core.di.AppContainer
import com.shivam.gamebooster.core.icons.AppIcons
import com.shivam.gamebooster.core.theme.AccentCyan
import com.shivam.gamebooster.core.theme.Amber
import com.shivam.gamebooster.core.theme.CardAlt
import com.shivam.gamebooster.core.theme.Danger
import com.shivam.gamebooster.core.theme.PrimaryGreen
import com.shivam.gamebooster.core.theme.Purple
import com.shivam.gamebooster.core.theme.TextMain
import com.shivam.gamebooster.core.theme.TextMuted
import com.shivam.gamebooster.core.util.Permissions
import com.shivam.gamebooster.domain.model.SupportedLanguages
import com.shivam.gamebooster.domain.model.UserPrefs
import kotlinx.coroutines.launch

private data class PermissionRowData(
    val icon: ImageVector,
    val tint: Color,
    val title: String,
    val subtitle: String,
    val granted: Boolean,
    val intent: Intent
)

@Composable
fun SettingsScreen(
    container: AppContainer,
    onLanguage: () -> Unit,
    onPaywall: () -> Unit,
    onPermissions: () -> Unit
) {
    val context = LocalContext.current
    val prefs by container.prefs.prefs.collectAsStateWithLifecycle(initialValue = UserPrefs())
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val snapshot = remember { container.device.snapshot() }

    // Re-check permission status every time the user comes back to this screen
    // (for example after changing something in Android Settings).
    var resumeTick by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumeTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionRows = remember(resumeTick) { permissionRows(context) }
    val currentLanguage = SupportedLanguages.firstOrNull { it.code == prefs.languageCode }
    val versionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "1.0"
    }
    val deviceName = listOf(snapshot.manufacturer, snapshot.model)
        .filter { it.isNotBlank() }.joinToString(" ").ifBlank { "Your phone" }

    Box(Modifier.fillMaxSize()) {
        ScreenScaffold(title = "Settings") {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Spacer(Modifier.height(4.dp))

                // Profile header
                AppCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconTile(AppIcons.User, PrimaryGreen, 56)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Player", style = MaterialTheme.typography.titleMedium)
                            Text(deviceName, style = MaterialTheme.typography.bodySmall)
                            Text(
                                if (prefs.isPro) "Pro member" else "Free plan",
                                color = if (prefs.isPro) Amber else TextMuted,
                                fontWeight = FontWeight.Bold, fontSize = 12.sp
                            )
                        }
                        if (prefs.isPro) IconTile(AppIcons.Crown, Amber, 40)
                    }
                }

                // Go Pro
                AppCard(Modifier.fillMaxWidth(), onClick = onPaywall) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconTile(AppIcons.Crown, Amber, 48)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (prefs.isPro) "You are Pro" else "Go Pro",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                if (prefs.isPro) "All Pro features are unlocked."
                                else "All HUD styles, unlimited profiles, no ads.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Text("›", fontSize = 24.sp, color = TextMuted, fontWeight = FontWeight.Bold)
                    }
                }

                SectionTitle("General")
                AppCard(Modifier.fillMaxWidth()) {
                    SettingsNavRow(
                        icon = AppIcons.Globe,
                        tint = AccentCyan,
                        title = "Language",
                        subtitle = currentLanguage?.let { "${it.nativeName} (${it.englishName})" }
                            ?: "English",
                        onClick = onLanguage
                    )
                    DividerLine()
                    ToggleRow(
                        icon = AppIcons.BellOff,
                        title = "Notifications",
                        subtitle = "Break reminders and helpful alerts",
                        checked = prefs.notificationsEnabled,
                        onCheckedChange = { enabled ->
                            scope.launch { container.prefs.setNotifications(enabled) }
                        },
                        tint = Purple
                    )
                    DividerLine()
                    Column(Modifier.padding(vertical = 8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconTile(AppIcons.Timer, Amber, 40)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Break reminder", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Remind me to rest while playing",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        BreakReminderChips(
                            selectedMinutes = prefs.breakReminderMinutes,
                            onSelect = { minutes ->
                                scope.launch { container.prefs.setBreakReminder(minutes) }
                            }
                        )
                    }
                }

                SectionTitle("Permissions")
                AppCard(Modifier.fillMaxWidth()) {
                    permissionRows.forEachIndexed { index, row ->
                        if (index > 0) DividerLine()
                        PermissionStatusRow(row) {
                            openSettings(context, row.intent)
                        }
                    }
                }
                AppCard(Modifier.fillMaxWidth(), onClick = onPermissions) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconTile(AppIcons.Shield, PrimaryGreen, 44)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Permission setup guide", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "See why each permission is needed, step by step",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Text("›", fontSize = 24.sp, color = TextMuted, fontWeight = FontWeight.Bold)
                    }
                }

                SectionTitle("App")
                AppCard(Modifier.fillMaxWidth()) {
                    SettingsNavRow(
                        icon = AppIcons.Refresh,
                        tint = AccentCyan,
                        title = "Reset onboarding",
                        subtitle = "Show the welcome and setup screens again",
                        onClick = {
                            scope.launch {
                                container.prefs.resetOnboarding()
                                snackbarHostState.showSnackbar(
                                    "Onboarding reset. It will show again when you reopen the app."
                                )
                            }
                        }
                    )
                    DividerLine()
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconTile(AppIcons.Bolt, PrimaryGreen, 40)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("About", style = MaterialTheme.typography.titleMedium)
                            Text("Game Booster · Version $versionName", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                AppCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconTile(AppIcons.Shield, PrimaryGreen, 40)
                        Spacer(Modifier.width(12.dp))
                        Text("Your privacy", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Your data stays on your phone. Sessions, settings and scores are " +
                            "saved only on this device. The app does not send your personal " +
                            "data to any server.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                }

                Spacer(Modifier.height(20.dp))
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = CardAlt,
                contentColor = TextMain,
                shape = RoundedCornerShape(14.dp)
            )
        }
    }
}

private fun permissionRows(context: Context): List<PermissionRowData> = listOf(
    PermissionRowData(
        icon = AppIcons.Eye,
        tint = AccentCyan,
        title = "Display over other apps",
        subtitle = "Needed for the HUD and crosshair",
        granted = Permissions.canOverlay(context),
        intent = Permissions.overlayIntent(context)
    ),
    PermissionRowData(
        icon = AppIcons.Chart,
        tint = Purple,
        title = "Usage access",
        subtitle = "Helps detect your games and play time",
        granted = Permissions.hasUsageAccess(context),
        intent = Permissions.usageIntent()
    ),
    PermissionRowData(
        icon = AppIcons.Moon,
        tint = Amber,
        title = "Do Not Disturb access",
        subtitle = "Blocks calls and alerts while gaming",
        granted = Permissions.hasDndAccess(context),
        intent = Permissions.dndIntent()
    ),
    PermissionRowData(
        icon = AppIcons.Sun,
        tint = PrimaryGreen,
        title = "Modify system settings",
        subtitle = "Lets Focus Mode lock your brightness",
        granted = Permissions.canWriteSettings(context),
        intent = Permissions.writeSettingsIntent(context)
    ),
    PermissionRowData(
        icon = AppIcons.BellOff,
        tint = Danger,
        title = "Notifications",
        subtitle = "Break reminders and session alerts",
        granted = Permissions.hasNotificationPermission(context),
        intent = Permissions.appSettingsIntent(context)
    )
)

private fun openSettings(context: Context, intent: Intent) {
    val opened = runCatching { context.startActivity(intent) }.isSuccess
    if (!opened) {
        runCatching { context.startActivity(Permissions.appSettingsIntent(context)) }
    }
}

@Composable
private fun DividerLine() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF22303F)))
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconTile(icon, tint, 40)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall)
        }
        Text("›", fontSize = 24.sp, color = TextMuted, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PermissionStatusRow(row: PermissionRowData, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconTile(row.icon, row.tint, 40)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(row.title, style = MaterialTheme.typography.titleMedium)
            Text(row.subtitle, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier.clip(RoundedCornerShape(20.dp))
                .background(
                    if (row.granted) PrimaryGreen.copy(alpha = 0.16f)
                    else Danger.copy(alpha = 0.16f)
                )
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Text(
                if (row.granted) "Granted" else "Not granted",
                color = if (row.granted) PrimaryGreen else Danger,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            )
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
