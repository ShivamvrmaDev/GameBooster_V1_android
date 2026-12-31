package com.shivam.gamebooster.data

import android.app.ActivityManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.view.WindowManager
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.shivam.gamebooster.domain.model.*
import com.shivam.gamebooster.domain.repository.*
import com.shivam.gamebooster.domain.usecase.PingStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

class AndroidDeviceRepository(private val context: Context) : DeviceRepository {
    override fun snapshot(): DeviceSnapshot {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mem = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val percent = if (level >= 0 && scale > 0) level * 100 / scale else -1
        val temp = (battery?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1) / 10f
        val status = battery?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        val stat = runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull()
        val freeGb = if (stat != null) stat.availableBytes / 1_073_741_824f else 0f
        val totalGb = if (stat != null) stat.totalBytes / 1_073_741_824f else 0f
        val refresh = runCatching {
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            @Suppress("DEPRECATION") wm.defaultDisplay.refreshRate
        }.getOrDefault(60f)
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork)
        val online = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        val type = when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile data"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Other"
        }
        return DeviceSnapshot(
            model = Build.MODEL ?: "", manufacturer = Build.MANUFACTURER ?: "",
            soc = if (Build.VERSION.SDK_INT >= 31) Build.SOC_MODEL ?: "" else Build.HARDWARE ?: "",
            androidVersion = Build.VERSION.RELEASE ?: "",
            totalRamMb = mem.totalMem / 1_048_576, usedRamMb = (mem.totalMem - mem.availMem) / 1_048_576,
            batteryPercent = percent, batteryTempC = temp, isCharging = charging,
            storageFreeGb = freeGb, storageTotalGb = totalGb,
            refreshRateHz = if (refresh > 0) refresh else 60f,
            networkType = type, isOnline = online
        )
    }
}

object KnownGames {
    val packages: Map<String, String> = linkedMapOf(
        "com.pubg.imobile" to "BGMI",
        "com.tencent.ig" to "PUBG Mobile",
        "com.dts.freefiremax" to "Free Fire MAX",
        "com.dts.freefireth" to "Free Fire",
        "com.activision.callofduty.shooter" to "Call of Duty: Mobile",
        "com.riotgames.league.wildrift" to "Wild Rift",
        "com.mobile.legends" to "Mobile Legends",
        "com.supercell.clashofclans" to "Clash of Clans",
        "com.supercell.clashroyale" to "Clash Royale",
        "com.supercell.brawlstars" to "Brawl Stars",
        "com.ea.gp.fifamobile" to "FC Mobile",
        "jp.konami.pesam" to "eFootball",
        "com.gameloft.android.ANMP.GloftA9HM" to "Asphalt Legends",
        "com.miHoYo.GenshinImpact" to "Genshin Impact",
        "com.roblox.client" to "Roblox",
        "com.innersloth.spacemafia" to "Among Us",
        "com.kiloo.subwaysurf" to "Subway Surfers",
        "com.miniclip.eightballpool" to "8 Ball Pool",
        "com.scarfall.scarfall2" to "ScarFall 2.0"
    )
}

class AndroidGamesRepository(private val context: Context) : GamesRepository {
    private val pm get() = context.packageManager
    override fun isInstalled(packageName: String): Boolean =
        runCatching { pm.getPackageInfo(packageName, 0); true }.getOrDefault(false)
    override fun appName(packageName: String): String = runCatching {
        pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
    }.getOrDefault(KnownGames.packages[packageName] ?: packageName)

    override fun detectedGames(): List<GameApp> {
        val found = LinkedHashMap<String, GameApp>()
        KnownGames.packages.forEach { (pkg, name) ->
            if (isInstalled(pkg)) found[pkg] = GameApp(pkg, appName(pkg).ifBlank { name }, isKnownGame = true)
        }
        launchableApps().filter { app ->
            runCatching { pm.getApplicationInfo(app.packageName, 0).category == ApplicationInfo.CATEGORY_GAME }
                .getOrDefault(false)
        }.forEach { if (!found.containsKey(it.packageName)) found[it.packageName] = it }
        return found.values.sortedWith(compareByDescending<GameApp> { it.isKnownGame }.thenBy { it.name.lowercase() })
    }

    override fun launchableApps(): List<GameApp> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = runCatching { pm.queryIntentActivities(intent, 0) }.getOrDefault(emptyList())
        return resolved.mapNotNull { info ->
            val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
            if (pkg == context.packageName) null
            else GameApp(pkg, info.loadLabel(pm).toString(), isKnownGame = KnownGames.packages.containsKey(pkg))
        }.distinctBy { it.packageName }.sortedBy { it.name.lowercase() }
    }
}

class TcpPingRepository(private val device: DeviceRepository) : PingRepository {
    override suspend fun measure(samples: Int): PingResult = withContext(Dispatchers.IO) {
        val hosts = listOf("1.1.1.1", "8.8.8.8", "www.google.com")
        val results = mutableListOf<Int>()
        var attempts = 0
        for (i in 0 until samples) {
            val host = hosts[i % hosts.size]
            attempts++
            val start = System.nanoTime()
            val ok = runCatching {
                Socket().use { it.connect(InetSocketAddress(host, 443), 2500) }
                true
            }.getOrDefault(false)
            if (ok) results += ((System.nanoTime() - start) / 1_000_000).toInt().coerceAtLeast(1)
        }
        PingStats.fromSamples(results, attempts, device.snapshot().networkType, System.currentTimeMillis())
    }
}

class DataStoreSessionRepository(private val context: Context) : SessionRepository {
    private val key = stringPreferencesKey("boost_sessions")
    override val sessions: Flow<List<BoostSession>> = context.dataStore.data.map { decode(it[key]) }
    override suspend fun startSession(session: BoostSession) {
        context.dataStore.edit { p ->
            val list = (listOf(session) + decode(p[key]).filter { it.endedAt > 0 }).take(60)
            p[key] = encode(list)
        }
    }
    override suspend fun finishSession(id: String, endedAt: Long, batteryEnd: Int, peakTempC: Float) {
        context.dataStore.edit { p ->
            p[key] = encode(decode(p[key]).map {
                if (it.id == id) it.copy(endedAt = endedAt, batteryEnd = batteryEnd,
                    peakTempC = maxOf(it.peakTempC, peakTempC)) else it
            })
        }
    }
    override suspend fun activeSession(): BoostSession? = sessions.first().firstOrNull { it.endedAt == 0L }
    private fun encode(list: List<BoostSession>) = list.joinToString(";") { s ->
        listOf(s.id, s.gamePackage, s.gameName.replace(";", " ").replace("|", " "), s.startedAt, s.endedAt,
            s.scoreBefore, s.scoreAfter, s.batteryStart, s.batteryEnd, s.peakTempC, s.avgPingMs).joinToString("|")
    }
    private fun decode(s: String?): List<BoostSession> = s?.split(";")?.mapNotNull { row ->
        val f = row.split("|"); if (f.size < 11) null else runCatching {
            BoostSession(f[0], f[1], f[2], f[3].toLong(), f[4].toLong(), f[5].toInt(), f[6].toInt(),
                f[7].toInt(), f[8].toInt(), f[9].toFloat(), f[10].toInt())
        }.getOrNull()
    } ?: emptyList()
}

/** Billing is intentionally not wired yet (no Play product IDs). Never fakes success. */
class BillingStubRepository : BillingRepository {
    override val isPro: Flow<Boolean> = kotlinx.coroutines.flow.flowOf(false)
    override suspend fun purchasePro(): Result<Unit> =
        Result.failure(IllegalStateException("Pro purchases are coming soon."))
    override suspend fun restorePurchases(): Result<Boolean> = Result.success(false)
}

object UsageStatsHelper {
    fun playTimeTodayMs(context: Context, packageName: String): Long {
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return 0L
        val end = System.currentTimeMillis()
        val start = end - 24 * 60 * 60 * 1000L
        return runCatching {
            usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end)
                .filter { it.packageName == packageName }
                .sumOf { it.totalTimeInForeground }
        }.getOrDefault(0L)
    }
}
