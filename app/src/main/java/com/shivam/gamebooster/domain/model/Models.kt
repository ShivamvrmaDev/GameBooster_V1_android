package com.shivam.gamebooster.domain.model

enum class GameProfile { COMPETITIVE, BALANCED, BATTERY_SAVER }
enum class FingerStyle { TWO, THREE, FOUR, CLAW }
enum class PlayStyle { RUSH, BALANCED, SNIPER }

data class AppLanguage(val code: String, val nativeName: String, val englishName: String)
val SupportedLanguages = listOf(
    AppLanguage("en", "English", "English"),
    AppLanguage("hi", "हिन्दी", "Hindi"),
    AppLanguage("ar", "العربية", "Arabic"),
    AppLanguage("es", "Español", "Spanish"),
    AppLanguage("pt", "Português", "Portuguese"),
    AppLanguage("id", "Bahasa Indonesia", "Indonesian"),
    AppLanguage("bn", "বাংলা", "Bengali"),
    AppLanguage("ur", "اردو", "Urdu")
)

data class DeviceSnapshot(
    val model: String = "",
    val manufacturer: String = "",
    val soc: String = "",
    val androidVersion: String = "",
    val totalRamMb: Long = 0,
    val usedRamMb: Long = 0,
    val batteryPercent: Int = -1,
    val batteryTempC: Float = -1f,
    val isCharging: Boolean = false,
    val storageFreeGb: Float = 0f,
    val storageTotalGb: Float = 0f,
    val refreshRateHz: Float = 60f,
    val networkType: String = "Unknown",
    val isOnline: Boolean = false
) {
    val ramUsedPercent: Int get() = if (totalRamMb > 0) ((usedRamMb * 100) / totalRamMb).toInt().coerceIn(0, 100) else 0
}

data class GameApp(
    val packageName: String,
    val name: String,
    val isKnownGame: Boolean = false,
    val isInstalled: Boolean = true,
    val profile: GameProfile = GameProfile.COMPETITIVE,
    val isSelected: Boolean = false
)

data class SensitivityProfile(
    val id: String,
    val name: String,
    val gameName: String,
    val fingerStyle: FingerStyle,
    val gyroOn: Boolean,
    val playStyle: PlayStyle,
    val camera: Int,
    val ads: Int,
    val gyro: Int,
    val createdAt: Long = 0L
)

data class PingResult(
    val avgMs: Int,
    val minMs: Int,
    val maxMs: Int,
    val jitterMs: Int,
    val packetLossPercent: Int,
    val samples: List<Int>,
    val networkType: String,
    val timestamp: Long
) {
    val verdict: String get() = when {
        packetLossPercent >= 50 || avgMs <= 0 -> "No connection"
        avgMs <= 40 && jitterMs <= 10 -> "Great for ranked"
        avgMs <= 80 && jitterMs <= 20 -> "Good for ranked"
        avgMs <= 130 -> "Playable, expect some lag"
        else -> "High ping, lag likely"
    }
}

data class BoostSession(
    val id: String,
    val gamePackage: String,
    val gameName: String,
    val startedAt: Long,
    val endedAt: Long = 0L,
    val scoreBefore: Int = 0,
    val scoreAfter: Int = 0,
    val batteryStart: Int = -1,
    val batteryEnd: Int = -1,
    val peakTempC: Float = -1f,
    val avgPingMs: Int = -1
) {
    val durationMinutes: Long get() = if (endedAt > startedAt) (endedAt - startedAt) / 60000 else 0
    val batteryUsed: Int get() = if (batteryStart >= 0 && batteryEnd >= 0) (batteryStart - batteryEnd).coerceAtLeast(0) else 0
}

data class FocusSettings(
    val dnd: Boolean = true,
    val blockNotifications: Boolean = true,
    val brightnessLock: Boolean = true,
    val brightnessPercent: Int = 80,
    val keepScreenAwake: Boolean = true,
    val autoRestore: Boolean = true
)

data class HudSettings(
    val enabled: Boolean = false,
    val showBattery: Boolean = true,
    val showTemp: Boolean = true,
    val showRam: Boolean = true,
    val showRefresh: Boolean = true,
    val showPing: Boolean = true,
    val showTimer: Boolean = true,
    val positionX: Int = 24,
    val positionY: Int = 120,
    val sizePercent: Int = 100,
    val opacityPercent: Int = 90
)

enum class CrosshairStyle { CLASSIC, DOT, CIRCLE, DIAMOND, SNIPER }
data class CrosshairSettings(
    val enabled: Boolean = false,
    val style: CrosshairStyle = CrosshairStyle.CLASSIC,
    val colorArgb: Long = 0xFF3DFF7A,
    val sizeDp: Int = 44,
    val opacityPercent: Int = 90,
    val centreDot: Boolean = true,
    val thicknessDp: Int = 2
)

data class UserPrefs(
    val languageCode: String = "en",
    val languageChosen: Boolean = false,
    val onboardingDone: Boolean = false,
    val setupDone: Boolean = false,
    val fingerStyle: FingerStyle = FingerStyle.FOUR,
    val gyroOn: Boolean = true,
    val selectedGamePackages: Set<String> = emptySet(),
    val gameProfiles: Map<String, GameProfile> = emptyMap(),
    val focus: FocusSettings = FocusSettings(),
    val hud: HudSettings = HudSettings(),
    val crosshair: CrosshairSettings = CrosshairSettings(),
    val notificationsEnabled: Boolean = true,
    val breakReminderMinutes: Int = 60,
    val favouriteNames: List<String> = emptyList(),
    val bestReactionMs: Int = 0,
    val bestAimScore: Int = 0,
    val lastPingMs: Int = -1,
    val isPro: Boolean = false
)

data class ReadyScoreResult(val score: Int, val reasons: List<String>, val warnings: List<String>)
data class GamingScoreResult(val scoreOutOf10: Float, val breakdown: Map<String, Float>, val verdict: String)
