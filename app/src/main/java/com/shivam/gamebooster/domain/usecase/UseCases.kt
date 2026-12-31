package com.shivam.gamebooster.domain.usecase

import com.shivam.gamebooster.domain.model.*
import kotlin.math.abs
import kotlin.math.roundToInt

object ReadyScoreCalculator {
    fun calculate(d: DeviceSnapshot, pingMs: Int): ReadyScoreResult {
        var score = 100
        val reasons = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        when {
            d.batteryPercent in 0..15 -> { score -= 25; warnings += "Battery is very low. Charge before ranked." }
            d.batteryPercent in 16..30 -> { score -= 12; warnings += "Battery is low for a long session." }
            d.batteryPercent >= 60 -> reasons += "Battery level is good."
        }
        if (d.isCharging) reasons += "Charging while playing can heat the phone."
        when {
            d.batteryTempC >= 45f -> { score -= 25; warnings += "Phone is overheating. Let it cool down." }
            d.batteryTempC >= 40f -> { score -= 12; warnings += "Phone is warm. FPS may drop." }
            d.batteryTempC in 0f..36f -> reasons += "Temperature is in a safe range."
        }
        when {
            d.ramUsedPercent >= 90 -> { score -= 15; warnings += "RAM in use is very high. Close heavy apps." }
            d.ramUsedPercent >= 78 -> { score -= 7; warnings += "RAM in use is high." }
            d.totalRamMb > 0 -> reasons += "RAM in use is under control."
        }
        when {
            d.storageFreeGb in 0f..1f -> { score -= 12; warnings += "Storage is almost full." }
            d.storageFreeGb in 1f..3f -> { score -= 5; warnings += "Free storage is low." }
            d.storageFreeGb > 8f -> reasons += "Plenty of free storage."
        }
        when {
            !d.isOnline -> { score -= 20; warnings += "No internet connection." }
            pingMs < 0 -> { score -= 4; warnings += "Ping not tested yet." }
            pingMs > 150 -> { score -= 18; warnings += "Ping is high. Try the other network." }
            pingMs > 90 -> { score -= 9; warnings += "Ping is average." }
            pingMs <= 50 -> reasons += "Ping looks great."
        }
        if (d.refreshRateHz >= 90f) reasons += "High refresh rate display detected."
        return ReadyScoreResult(score.coerceIn(5, 100), reasons, warnings)
    }
}

object GamingScoreCalculator {
    fun calculate(d: DeviceSnapshot, pingMs: Int): GamingScoreResult {
        val ramGb = d.totalRamMb / 1024f
        val ramScore = when { ramGb >= 12 -> 10f; ramGb >= 8 -> 8.5f; ramGb >= 6 -> 7f; ramGb >= 4 -> 5f; ramGb > 0 -> 3.5f; else -> 5f }
        val refreshScore = when { d.refreshRateHz >= 144 -> 10f; d.refreshRateHz >= 120 -> 9f; d.refreshRateHz >= 90 -> 7.5f; else -> 5f }
        val storageScore = when { d.storageFreeGb >= 40 -> 10f; d.storageFreeGb >= 20 -> 8f; d.storageFreeGb >= 8 -> 6.5f; d.storageFreeGb >= 3 -> 4.5f; else -> 3f }
        val pingScore = when { pingMs < 0 -> 5f; pingMs <= 35 -> 10f; pingMs <= 60 -> 8.5f; pingMs <= 90 -> 7f; pingMs <= 140 -> 5f; else -> 3f }
        val thermalScore = when { d.batteryTempC < 0 -> 6f; d.batteryTempC <= 35 -> 9f; d.batteryTempC <= 40 -> 7f; d.batteryTempC <= 44 -> 5f; else -> 3f }
        val breakdown = linkedMapOf(
            "RAM (${"%.0f".format(ramGb)} GB)" to ramScore,
            "Display (${d.refreshRateHz.roundToInt()} Hz)" to refreshScore,
            "Free storage" to storageScore,
            "Network ping" to pingScore,
            "Temperature" to thermalScore
        )
        val total = breakdown.values.average().toFloat()
        val verdict = when {
            total >= 8.5f -> "Flagship-level gaming phone"
            total >= 7f -> "Great for competitive gaming"
            total >= 5.5f -> "Good for smooth gaming"
            total >= 4f -> "Playable with balanced settings"
            else -> "Use battery-saver settings"
        }
        return GamingScoreResult((total * 10).roundToInt() / 10f, breakdown, verdict)
    }
}

object SensitivityGenerator {
    fun generate(
        gameName: String, finger: FingerStyle, gyroOn: Boolean, playStyle: PlayStyle,
        refreshRateHz: Float, totalRamMb: Long, id: String, createdAt: Long
    ): SensitivityProfile {
        var camera = 95; var ads = 80; var gyro = if (gyroOn) 220 else 0
        when (finger) {
            FingerStyle.TWO -> { camera -= 10; ads -= 8 }
            FingerStyle.THREE -> { }
            FingerStyle.FOUR -> { camera += 8; ads += 6 }
            FingerStyle.CLAW -> { camera += 14; ads += 10; gyro += 25 }
        }
        when (playStyle) {
            PlayStyle.RUSH -> { camera += 18; ads += 14 }
            PlayStyle.BALANCED -> { }
            PlayStyle.SNIPER -> { camera -= 16; ads -= 20; gyro -= 30 }
        }
        if (refreshRateHz >= 120f) { camera += 6; ads += 4 }
        if (totalRamMb in 1..4096) { camera -= 5; ads -= 4 }
        val g = gameName.lowercase()
        if (g.contains("free fire")) { camera = (camera * 1.6f).roundToInt().coerceAtMost(200); ads = (ads * 1.5f).roundToInt().coerceAtMost(200) }
        if (g.contains("call of duty") || g.contains("cod")) { camera = (camera * 0.75f).roundToInt(); ads = (ads * 0.8f).roundToInt() }
        return SensitivityProfile(
            id = id, name = "$gameName ${playStyle.name.lowercase().replaceFirstChar { it.uppercase() }}",
            gameName = gameName, fingerStyle = finger, gyroOn = gyroOn, playStyle = playStyle,
            camera = camera.coerceIn(10, 300), ads = ads.coerceIn(10, 300),
            gyro = if (gyroOn) gyro.coerceIn(50, 400) else 0, createdAt = createdAt
        )
    }

    /** Share code format: GB1-<base36 fields>-<checksum>. Importable in the app. */
    fun encode(p: SensitivityProfile): String {
        val raw = listOf(p.gameName.replace("|", " "), p.fingerStyle.ordinal, if (p.gyroOn) 1 else 0,
            p.playStyle.ordinal, p.camera, p.ads, p.gyro).joinToString("|")
        val body = raw.toByteArray(Charsets.UTF_8).joinToString("") { "%02X".format(it) }
        val check = (raw.sumOf { it.code } % 1296).toString(36).uppercase().padStart(2, '0')
        return "GB1-$body-$check"
    }

    fun decode(code: String, id: String, createdAt: Long): SensitivityProfile? = try {
        val parts = code.trim().uppercase().split("-")
        if (parts.size != 3 || parts[0] != "GB1") null else {
            val bytes = parts[1].chunked(2).map { it.toInt(16).toByte() }.toByteArray()
            val raw = String(bytes, Charsets.UTF_8)
            val check = (raw.sumOf { it.code } % 1296).toString(36).uppercase().padStart(2, '0')
            if (check != parts[2]) null else {
                val f = raw.split("|")
                SensitivityProfile(
                    id = id, name = "${f[0]} imported", gameName = f[0],
                    fingerStyle = FingerStyle.entries[f[1].toInt()], gyroOn = f[2] == "1",
                    playStyle = PlayStyle.entries[f[3].toInt()],
                    camera = f[4].toInt(), ads = f[5].toInt(), gyro = f[6].toInt(), createdAt = createdAt
                )
            }
        }
    } catch (e: Exception) { null }
}

object PingStats {
    fun fromSamples(samples: List<Int>, attempts: Int, networkType: String, timestamp: Long): PingResult {
        if (samples.isEmpty()) return PingResult(-1, -1, -1, 0, 100, emptyList(), networkType, timestamp)
        val avg = samples.average().roundToInt()
        val jitter = if (samples.size > 1)
            samples.zipWithNext { a, b -> abs(b - a) }.average().roundToInt() else 0
        val loss = if (attempts > 0) (((attempts - samples.size) * 100f) / attempts).roundToInt() else 0
        return PingResult(avg, samples.min(), samples.max(), jitter, loss.coerceIn(0, 100), samples, networkType, timestamp)
    }
}

object StylishName {
    private val maps: List<Pair<String, Map<Char, String>>> = listOf(
        "Bold" to buildMap { ('A'..'Z').forEachIndexed { i, c -> put(c, String(Character.toChars(0x1D400 + i))) }
            ('a'..'z').forEachIndexed { i, c -> put(c, String(Character.toChars(0x1D41A + i))) } },
        "Fancy" to buildMap { ('A'..'Z').forEachIndexed { i, c -> put(c, String(Character.toChars(0x1D49C + i))) }
            ('a'..'z').forEachIndexed { i, c -> put(c, String(Character.toChars(0x1D4B6 + i))) } },
        "Mono" to buildMap { ('A'..'Z').forEachIndexed { i, c -> put(c, String(Character.toChars(0x1D670 + i))) }
            ('a'..'z').forEachIndexed { i, c -> put(c, String(Character.toChars(0x1D68A + i))) } },
        "Small Caps" to mapOf('a' to "ᴀ",'b' to "ʙ",'c' to "ᴄ",'d' to "ᴅ",'e' to "ᴇ",'f' to "ꜰ",'g' to "ɢ",'h' to "ʜ",'i' to "ɪ",'j' to "ᴊ",'k' to "ᴋ",'l' to "ʟ",'m' to "ᴍ",'n' to "ɴ",'o' to "ᴏ",'p' to "ᴘ",'q' to "ǫ",'r' to "ʀ",'s' to "ꜱ",'t' to "ᴛ",'u' to "ᴜ",'v' to "ᴠ",'w' to "ᴡ",'x' to "x",'y' to "ʏ",'z' to "ᴢ"),
        "Circled" to buildMap { ('A'..'Z').forEachIndexed { i, c -> put(c, String(Character.toChars(0x24B6 + i))) }
            ('a'..'z').forEachIndexed { i, c -> put(c, String(Character.toChars(0x24D0 + i))) } },
        "Full Width" to buildMap { ('A'..'Z').forEachIndexed { i, c -> put(c, String(Character.toChars(0xFF21 + i))) }
            ('a'..'z').forEachIndexed { i, c -> put(c, String(Character.toChars(0xFF41 + i))) } }
    )
    val symbols = listOf("꧁", "꧂", "★", "⚡", "☠", "♛", "✿", "亗", "乂", "么", "༒", "☬", "✞", "♜", "⚔", "☯", "♞", "✪")
    fun styles(name: String, clanTag: String): List<Pair<String, String>> {
        val clean = name.trim().ifEmpty { "Player" }
        val prefix = if (clanTag.isBlank()) "" else "${clanTag.trim()}・"
        return maps.map { (style, map) ->
            style to prefix + clean.map { ch -> map[ch] ?: map[ch.lowercaseChar()] ?: ch.toString() }.joinToString("")
        } + listOf(
            "Decorated" to "꧁$prefix$clean꧂",
            "Pro" to "亗$prefix$clean亗",
            "Royal" to "♛ $prefix$clean ♛",
            "Sniper" to "☠$prefix$clean☠"
        )
    }
}
