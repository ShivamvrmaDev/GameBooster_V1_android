package com.shivam.gamebooster.core.di

import android.content.Context
import com.shivam.gamebooster.data.*
import com.shivam.gamebooster.domain.repository.*

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val prefs: PrefsRepository = DataStorePrefsRepository(appContext)
    val device: DeviceRepository = AndroidDeviceRepository(appContext)
    val games: GamesRepository = AndroidGamesRepository(appContext)
    val ping: PingRepository = TcpPingRepository(device)
    val sessions: SessionRepository = DataStoreSessionRepository(appContext)
    val billing: BillingRepository = BillingStubRepository()
}
