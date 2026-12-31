package com.shivam.gamebooster.domain.repository

import com.shivam.gamebooster.domain.model.*
import kotlinx.coroutines.flow.Flow

interface PrefsRepository {
    val prefs: Flow<UserPrefs>
    suspend fun setLanguage(code: String)
    suspend fun setOnboardingDone()
    suspend fun setSetupDone()
    suspend fun resetOnboarding()
    suspend fun setPlayStyle(finger: FingerStyle, gyro: Boolean)
    suspend fun setSelectedGames(packages: Set<String>)
    suspend fun setGameProfile(packageName: String, profile: GameProfile)
    suspend fun setFocus(settings: FocusSettings)
    suspend fun setHud(settings: HudSettings)
    suspend fun setCrosshair(settings: CrosshairSettings)
    suspend fun setNotifications(enabled: Boolean)
    suspend fun setBreakReminder(minutes: Int)
    suspend fun toggleFavouriteName(name: String)
    suspend fun setBestReaction(ms: Int)
    suspend fun setBestAimScore(score: Int)
    suspend fun setLastPing(ms: Int)
    val sensitivityProfiles: Flow<List<SensitivityProfile>>
    suspend fun saveSensitivityProfile(profile: SensitivityProfile): Boolean
    suspend fun deleteSensitivityProfile(id: String)
    val pingHistory: Flow<List<PingResult>>
    suspend fun addPingResult(result: PingResult)
}

interface DeviceRepository {
    fun snapshot(): DeviceSnapshot
}

interface GamesRepository {
    fun detectedGames(): List<GameApp>
    fun launchableApps(): List<GameApp>
    fun isInstalled(packageName: String): Boolean
    fun appName(packageName: String): String
}

interface PingRepository {
    suspend fun measure(samples: Int = 8): PingResult
}

interface SessionRepository {
    val sessions: Flow<List<BoostSession>>
    suspend fun startSession(session: BoostSession)
    suspend fun finishSession(id: String, endedAt: Long, batteryEnd: Int, peakTempC: Float)
    suspend fun activeSession(): BoostSession?
}

interface BillingRepository {
    val isPro: Flow<Boolean>
    suspend fun purchasePro(): Result<Unit>
    suspend fun restorePurchases(): Result<Boolean>
}
