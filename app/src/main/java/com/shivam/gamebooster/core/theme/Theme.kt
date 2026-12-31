package com.shivam.gamebooster.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.unit.sp

val Bg = Color(0xFF0B0F14)
val Card = Color(0xFF151C24)
val CardAlt = Color(0xFF1B2530)
val PrimaryGreen = Color(0xFF3DFF7A)
val AccentCyan = Color(0xFF22D3EE)
val Amber = Color(0xFFFFB020)
val Danger = Color(0xFFFF4D4D)
val TextMain = Color(0xFFF2F6FA)
val TextMuted = Color(0xFF8A97A5)
val Purple = Color(0xFFA78BFA)

// Rajdhani: condensed gaming-style headings, loaded via Google Fonts
// downloadable fonts (falls back to system font offline / no Play Services).
// Narrower than Orbitron, so long titles fit small screens without overflow;
// also supports Devanagari for future Hindi localisation.
private val rajdhaniGoogleFont = GoogleFont("Rajdhani")
val Rajdhani = FontFamily(
    Font(googleFont = rajdhaniGoogleFont, weight = FontWeight.SemiBold),
    Font(googleFont = rajdhaniGoogleFont, weight = FontWeight.Bold),
    Font(googleFont = rajdhaniGoogleFont, weight = FontWeight.ExtraBold)
)

private val scheme = darkColorScheme(
    primary = PrimaryGreen, onPrimary = Color(0xFF04140A),
    secondary = AccentCyan, onSecondary = Color(0xFF04222B),
    background = Bg, onBackground = TextMain,
    surface = Card, onSurface = TextMain,
    surfaceVariant = CardAlt, onSurfaceVariant = TextMuted,
    error = Danger, outline = Color(0xFF2A3644)
)

private fun head(size: Int, weight: FontWeight = FontWeight.Bold) =
    TextStyle(fontFamily = Rajdhani, fontWeight = weight, fontSize = size.sp, color = TextMain)
private fun body(size: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontWeight = weight, fontSize = size.sp, color = TextMain)

val AppTypography = Typography(
    displayLarge = head(32, FontWeight.ExtraBold),
    headlineLarge = head(24, FontWeight.ExtraBold),
    headlineMedium = head(20),
    titleLarge = head(18),
    titleMedium = body(16, FontWeight.SemiBold),
    bodyLarge = body(15),
    bodyMedium = body(14),
    bodySmall = body(12).copy(color = TextMuted),
    labelLarge = body(14, FontWeight.Bold),
    labelMedium = body(12, FontWeight.SemiBold),
    labelSmall = body(11, FontWeight.SemiBold)
)

@Composable
fun GameBoosterTheme(content: @Composable () -> Unit) {
    // App is dark gaming themed by design, regardless of system setting.
    @Suppress("UNUSED_EXPRESSION") isSystemInDarkTheme()
    MaterialTheme(colorScheme = scheme, typography = AppTypography, content = content)
}
