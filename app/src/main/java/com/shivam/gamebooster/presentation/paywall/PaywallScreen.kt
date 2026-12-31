package com.shivam.gamebooster.presentation.paywall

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shivam.gamebooster.core.components.AppCard
import com.shivam.gamebooster.core.components.GradientButton
import com.shivam.gamebooster.core.components.IconTile
import com.shivam.gamebooster.core.components.ScreenScaffold
import com.shivam.gamebooster.core.components.SectionTitle
import com.shivam.gamebooster.core.di.AppContainer
import com.shivam.gamebooster.core.icons.AppIcons
import com.shivam.gamebooster.core.theme.Amber
import com.shivam.gamebooster.core.theme.CardAlt
import com.shivam.gamebooster.core.theme.Rajdhani
import com.shivam.gamebooster.core.theme.PrimaryGreen
import com.shivam.gamebooster.core.theme.TextMain
import com.shivam.gamebooster.core.theme.TextMuted
import kotlinx.coroutines.launch

private enum class Plan(val title: String, val price: String, val note: String) {
    YEARLY("Pro Yearly", "₹149/year", "Best for most players"),
    LIFETIME("Pro Lifetime", "₹299 once", "Pay once, keep Pro forever")
}

@Composable
fun PaywallScreen(container: AppContainer, onBack: () -> Unit) {
    val isPro by container.billing.isPro.collectAsStateWithLifecycle(initialValue = false)
    val scope = rememberCoroutineScope()
    var selectedPlan by remember { mutableStateOf(Plan.YEARLY) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    ScreenScaffold(title = "Go Pro", onBack = onBack) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(Modifier.height(4.dp))

            // Crown hero
            Column(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                IconTile(AppIcons.Crown, Amber, 76)
                Spacer(Modifier.height(14.dp))
                Text(
                    "Game Booster Pro",
                    fontFamily = Rajdhani, fontWeight = FontWeight.ExtraBold,
                    fontSize = 24.sp, color = TextMain, textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "More tools for serious players. The free app stays free.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted, textAlign = TextAlign.Center
                )
                if (isPro) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "You are already Pro. Thank you!",
                        color = PrimaryGreen, fontWeight = FontWeight.Bold, fontSize = 14.sp
                    )
                }
            }

            SectionTitle("Free vs Pro")
            AppCard(Modifier.fillMaxWidth()) {
                ComparisonHeader()
                ComparisonRow("Boost & Ready Score", "Yes", "Yes")
                ComparisonRow("HUD overlay", "Basic", "All styles")
                ComparisonRow("Sensitivity profiles", "Limited", "Unlimited")
                ComparisonRow("Ads", "With ads", "No ads")
                ComparisonRow("Priority tools", "—", "Yes", last = true)
            }
            Text(
                "Pro features are planned and will unlock when Pro launches. " +
                    "Nothing is charged today.",
                style = MaterialTheme.typography.bodySmall
            )

            SectionTitle("Choose a plan")
            Plan.entries.forEach { plan ->
                val selected = plan == selectedPlan
                Box(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (selected) CardAlt else Color(0xFF151C24))
                        .border(
                            if (selected) 2.dp else 1.dp,
                            if (selected) PrimaryGreen else Color(0xFF22303F),
                            RoundedCornerShape(18.dp)
                        )
                        .clickable { selectedPlan = plan }
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconTile(AppIcons.Crown, if (selected) Amber else TextMuted, 44)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(plan.title, style = MaterialTheme.typography.titleMedium)
                            Text(plan.note, style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            plan.price,
                            fontFamily = Rajdhani, fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = if (selected) PrimaryGreen else TextMain
                        )
                    }
                }
            }

            if (message != null) {
                AppCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconTile(AppIcons.BellOff, Amber, 40)
                        Spacer(Modifier.width(12.dp))
                        Text(message!!, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    }
                }
            }

            GradientButton(
                text = when {
                    isPro -> "You are Pro"
                    busy -> "Please wait..."
                    else -> "Get ${selectedPlan.title} · ${selectedPlan.price}"
                },
                onClick = {
                    busy = true
                    message = null
                    scope.launch {
                        val result = container.billing.purchasePro()
                        busy = false
                        message = result.fold(
                            onSuccess = { "Welcome to Pro! All Pro features are now unlocked." },
                            onFailure = { error ->
                                error.message?.takeIf { it.isNotBlank() }
                                    ?: "Pro purchases are coming soon."
                            }
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy && !isPro,
                icon = AppIcons.Crown
            )

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (busy) {
                    CircularProgressIndicator(color = PrimaryGreen, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                }
                TextButton(
                    onClick = {
                        busy = true
                        message = null
                        scope.launch {
                            val result = container.billing.restorePurchases()
                            busy = false
                            message = result.fold(
                                onSuccess = { restored ->
                                    if (restored) "Pro restored. Welcome back!"
                                    else "No Pro purchase found on this account yet."
                                },
                                onFailure = { error ->
                                    error.message?.takeIf { it.isNotBlank() }
                                        ?: "Could not restore purchases. Try again later."
                                }
                            )
                        }
                    },
                    enabled = !busy
                ) {
                    Text("Restore purchase", color = PrimaryGreen, fontWeight = FontWeight.Bold)
                }
            }

            Text(
                "Prices are in Indian Rupees (₹). When Pro launches, payment will be " +
                    "handled safely by Google Play. The yearly plan renews every year " +
                    "until you cancel it in Google Play. The lifetime plan is a one-time " +
                    "payment. You can keep using all free features without paying.",
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
            )

            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun ComparisonHeader() {
    Row(
        Modifier.fillMaxWidth().padding(bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("", Modifier.weight(1.4f))
        Text(
            "FREE", Modifier.weight(0.8f),
            fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = TextMuted,
            textAlign = TextAlign.Center
        )
        Text(
            "PRO", Modifier.weight(0.8f),
            fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Amber,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ComparisonRow(feature: String, free: String, pro: String, last: Boolean = false) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(feature, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1.4f))
        ComparisonCell(free, highlighted = false, modifier = Modifier.weight(0.8f))
        ComparisonCell(pro, highlighted = true, modifier = Modifier.weight(0.8f))
    }
    if (!last) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF22303F)))
    }
}

@Composable
private fun ComparisonCell(value: String, highlighted: Boolean, modifier: Modifier = Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        if (value == "Yes") {
            Icon(
                AppIcons.Check,
                contentDescription = "Yes",
                tint = if (highlighted) PrimaryGreen else TextMuted,
                modifier = Modifier.size(18.dp)
            )
        } else {
            Text(
                value,
                fontSize = 13.sp,
                fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Normal,
                color = if (highlighted) PrimaryGreen else TextMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}
