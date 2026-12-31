package com.shivam.gamebooster.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.shivam.gamebooster.domain.model.*
import com.shivam.gamebooster.domain.repository.PrefsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "game_booster_prefs")

class DataStorePrefsRepository(private val context: Context) : PrefsRepository {
    private object K {
        val lang = stringPreferencesKey("lang"); val langChosen = booleanPreferencesKey("lang_chosen")
        val onboarded = booleanPreferencesKey("onboarded"); val setup = booleanPreferencesKey("setup_done")
        val finger = intPreferencesKey("finger"); val gyro = booleanPreferencesKey("gyro")
        val selected = stringSetPreferencesKey("selected_games"); val profiles = stringPreferencesKey("game_profiles")
        val focus = stringPreferencesKey("focus"); val hud = stringPreferencesKey("hud"); val cross = stringPreferencesKey("crosshair")
        val notif = booleanPreferencesKey("notifications"); val breakMin = intPreferencesKey("break_minutes")
        val favs = stringPreferencesKey("fav_names"); val bestReact = intPreferencesKey("best_reaction")
        val bestAim = intPreferencesKey("best_aim"); val lastPing = intPreferencesKey("last_ping")
        val sensi = stringPreferencesKey("sensitivity_profiles"); val pingHist = stringPreferencesKey("ping_history")
    }

    override val prefs: Flow<UserPrefs> = context.dataStore.data.map { p ->
        UserPrefs(
            languageCode = p[K.lang] ?: "en",
            languageChosen = p[K.langChosen] ?: false,
            onboardingDone = p[K.onboarded] ?: false,
            setupDone = p[K.setup] ?: false,
            fingerStyle = FingerStyle.entries.getOrElse(p[K.finger] ?: 2) { FingerStyle.FOUR },
            gyroOn = p[K.gyro] ?: true,
            selectedGamePackages = p[K.selected] ?: emptySet(),
            gameProfiles = decodeProfiles(p[K.profiles]),
            focus = decodeFocus(p[K.focus]),
            hud = decodeHud(p[K.hud]),
            crosshair = decodeCross(p[K.cross]),
            notificationsEnabled = p[K.notif] ?: true,
            breakReminderMinutes = p[K.breakMin] ?: 60,
            favouriteNames = p[K.favs]?.split("\n")?.filter { it.isNotBlank() } ?: emptyList(),
            bestReactionMs = p[K.bestReact] ?: 0,
            bestAimScore = p[K.bestAim] ?: 0,
            lastPingMs = p[K.lastPing] ?: -1
        )
    }

    private suspend fun edit(block: (MutablePreferences) -> Unit) { context.dataStore.edit { block(it) } }
    override suspend fun setLanguage(code: String) = edit { it[K.lang] = code; it[K.langChosen] = true }
    override suspend fun setOnboardingDone() = edit { it[K.onboarded] = true }
    override suspend fun setSetupDone() = edit { it[K.setup] = true; it[K.onboarded] = true }
    override suspend fun resetOnboarding() = edit { it[K.onboarded] = false; it[K.setup] = false; it[K.langChosen] = false }
    override suspend fun setPlayStyle(finger: FingerStyle, gyro: Boolean) = edit { it[K.finger] = finger.ordinal; it[K.gyro] = gyro }
    override suspend fun setSelectedGames(packages: Set<String>) = edit { it[K.selected] = packages }
    override suspend fun setGameProfile(packageName: String, profile: GameProfile) {
        context.dataStore.edit { p ->
            val map = decodeProfiles(p[K.profiles]).toMutableMap(); map[packageName] = profile
            p[K.profiles] = map.entries.joinToString(";") { "${it.key}=${it.value.name}" }
        }
    }
    override suspend fun setFocus(settings: FocusSettings) = edit { it[K.focus] = encodeFocus(settings) }
    override suspend fun setHud(settings: HudSettings) = edit { it[K.hud] = encodeHud(settings) }
    override suspend fun setCrosshair(settings: CrosshairSettings) = edit { it[K.cross] = encodeCross(settings) }
    override suspend fun setNotifications(enabled: Boolean) = edit { it[K.notif] = enabled }
    override suspend fun setBreakReminder(minutes: Int) = edit { it[K.breakMin] = minutes }
    override suspend fun toggleFavouriteName(name: String) {
        context.dataStore.edit { p ->
            val list = (p[K.favs]?.split("\n")?.filter { it.isNotBlank() } ?: emptyList()).toMutableList()
            if (list.contains(name)) list.remove(name) else list.add(0, name)
            p[K.favs] = list.take(30).joinToString("\n")
        }
    }
    override suspend fun setBestReaction(ms: Int) = edit { if ((it[K.bestReact] ?: 0) == 0 || ms < (it[K.bestReact] ?: 0)) it[K.bestReact] = ms }
    override suspend fun setBestAimScore(score: Int) = edit { if (score > (it[K.bestAim] ?: 0)) it[K.bestAim] = score }
    override suspend fun setLastPing(ms: Int) = edit { it[K.lastPing] = ms }

    override val sensitivityProfiles: Flow<List<SensitivityProfile>> =
        context.dataStore.data.map { decodeSensi(it[K.sensi]) }
    override suspend fun saveSensitivityProfile(profile: SensitivityProfile): Boolean {
        var saved = false
        context.dataStore.edit { p ->
            val list = decodeSensi(p[K.sensi]).toMutableList()
            list.removeAll { it.id == profile.id }
            if (list.size < 3) { list.add(0, profile); saved = true }
            p[K.sensi] = encodeSensi(list)
        }
        return saved
    }
    override suspend fun deleteSensitivityProfile(id: String) {
        context.dataStore.edit { p -> p[K.sensi] = encodeSensi(decodeSensi(p[K.sensi]).filter { it.id != id }) }
    }
    override val pingHistory: Flow<List<PingResult>> = context.dataStore.data.map { decodePing(it[K.pingHist]) }
    override suspend fun addPingResult(result: PingResult) {
        context.dataStore.edit { p ->
            val list = (listOf(result) + decodePing(p[K.pingHist])).take(10)
            p[K.pingHist] = list.joinToString(";") { r ->
                listOf(r.avgMs, r.minMs, r.maxMs, r.jitterMs, r.packetLossPercent, r.networkType, r.timestamp).joinToString(",")
            }
            p[K.lastPing] = result.avgMs
        }
    }

    private fun decodeProfiles(s: String?): Map<String, GameProfile> =
        s?.split(";")?.mapNotNull { part ->
            val kv = part.split("="); if (kv.size == 2) kv[0] to runCatching { GameProfile.valueOf(kv[1]) }.getOrNull() else null
        }?.filter { it.second != null }?.associate { it.first to it.second!! } ?: emptyMap()
    private fun b(v: Boolean) = if (v) "1" else "0"
    private fun bs(s: String?) = s == "1"
    private fun encodeFocus(f: FocusSettings) = listOf(b(f.dnd), b(f.blockNotifications), b(f.brightnessLock), f.brightnessPercent, b(f.keepScreenAwake), b(f.autoRestore)).joinToString(",")
    private fun decodeFocus(s: String?): FocusSettings { val p = s?.split(",") ?: return FocusSettings()
        return if (p.size < 6) FocusSettings() else FocusSettings(bs(p[0]), bs(p[1]), bs(p[2]), p[3].toIntOrNull() ?: 80, bs(p[4]), bs(p[5])) }
    private fun encodeHud(h: HudSettings) = listOf(b(h.enabled), b(h.showBattery), b(h.showTemp), b(h.showRam), b(h.showRefresh), b(h.showPing), b(h.showTimer), h.positionX, h.positionY, h.sizePercent, h.opacityPercent).joinToString(",")
    private fun decodeHud(s: String?): HudSettings { val p = s?.split(",") ?: return HudSettings()
        return if (p.size < 11) HudSettings() else HudSettings(bs(p[0]), bs(p[1]), bs(p[2]), bs(p[3]), bs(p[4]), bs(p[5]), bs(p[6]),
            p[7].toIntOrNull() ?: 24, p[8].toIntOrNull() ?: 120, p[9].toIntOrNull() ?: 100, p[10].toIntOrNull() ?: 90) }
    private fun encodeCross(c: CrosshairSettings) = listOf(b(c.enabled), c.style.name, c.colorArgb, c.sizeDp, c.opacityPercent, b(c.centreDot), c.thicknessDp).joinToString(",")
    private fun decodeCross(s: String?): CrosshairSettings { val p = s?.split(",") ?: return CrosshairSettings()
        return if (p.size < 7) CrosshairSettings() else CrosshairSettings(bs(p[0]),
            runCatching { CrosshairStyle.valueOf(p[1]) }.getOrDefault(CrosshairStyle.CLASSIC),
            p[2].toLongOrNull() ?: 0xFF3DFF7A, p[3].toIntOrNull() ?: 44, p[4].toIntOrNull() ?: 90, bs(p[5]), p[6].toIntOrNull() ?: 2) }
    private fun encodeSensi(list: List<SensitivityProfile>) = list.joinToString(";") { p ->
        listOf(p.id, p.name.replace(";", " ").replace("|", " "), p.gameName.replace(";", " ").replace("|", " "),
            p.fingerStyle.ordinal, b(p.gyroOn), p.playStyle.ordinal, p.camera, p.ads, p.gyro, p.createdAt).joinToString("|")
    }
    private fun decodeSensi(s: String?): List<SensitivityProfile> = s?.split(";")?.mapNotNull { row ->
        val f = row.split("|"); if (f.size < 10) null else runCatching {
            SensitivityProfile(f[0], f[1], f[2], FingerStyle.entries[f[3].toInt()], bs(f[4]),
                PlayStyle.entries[f[5].toInt()], f[6].toInt(), f[7].toInt(), f[8].toInt(), f[9].toLong())
        }.getOrNull()
    } ?: emptyList()
    private fun decodePing(s: String?): List<PingResult> = s?.split(";")?.mapNotNull { row ->
        val f = row.split(","); if (f.size < 7) null else runCatching {
            PingResult(f[0].toInt(), f[1].toInt(), f[2].toInt(), f[3].toInt(), f[4].toInt(), emptyList(), f[5], f[6].toLong())
        }.getOrNull()
    } ?: emptyList()
}
